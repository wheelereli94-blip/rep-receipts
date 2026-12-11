import { handleApi } from "./api";
import { BILLS, ROSTER } from "./data";
import { OPENAPI_YAML } from "./generated/openapi";
import { CACHE_NONE, CORS_HEADERS, DISCLAIMER, SOURCES, error, json, text } from "./http";
import { handleMcp, TOOLS } from "./mcp";
import { RateLimiter } from "./ratelimit";

export const FREE_TIER_LIMIT = 60;
/** Per-isolate, in-memory, best effort. See ratelimit.ts. */
export const limiter = new RateLimiter(FREE_TIER_LIMIT, 60_000);

const LLMS_TXT = `# RepReceipts Public API

> Free, read-only, nonpartisan API and MCP server for U.S. congressional roll-call votes on the bills the RepReceipts app tracks. Made by BY5 (https://by5.app). Public government data only; no user data. Not affiliated with any government.

## Endpoints
- GET /v1/bills — tracked bills (q, category, congress, chamber, limit, offset)
- GET /v1/bills/{id} — one bill
- GET /v1/bills/{id}/votes — recorded Yea/Nay votes (position, state)
- GET /v1/members?state=ME&district=1 — members of Congress
- GET /v1/members/{bioguideId} — one member
- GET /v1/members/{bioguideId}/votes — a member's votes on tracked bills
- GET /v1/districts/{state}-{district} — a district and its members
- POST /mcp — remote MCP server (Streamable HTTP). Tools: ${TOOLS.map((t) => t.name).join(", ")}
- GET /openapi.yaml — OpenAPI 3.1 description
- GET /embed.js — embeddable member vote card

## Notes
- Sources: clerk.house.gov, senate.gov, congress.gov
- NO_RECORDED_VOTE means no Yea/Nay on record; votes are never guessed.
- Free tier: no key, 60 requests per minute per IP.
`;

function index(origin: string): Response {
  return json(
    {
      name: "RepReceipts Public API",
      description: "Free, read-only, nonpartisan data on U.S. congressional roll-call votes for the bills RepReceipts tracks.",
      by: "BY5",
      app: "https://by5.app/?utm_source=repreceipts&utm_medium=api&utm_campaign=api_index",
      counts: { bills: BILLS.length, rosterMembers: ROSTER.length },
      endpoints: {
        bills: `${origin}/v1/bills`,
        bill: `${origin}/v1/bills/{id}`,
        billVotes: `${origin}/v1/bills/{id}/votes`,
        members: `${origin}/v1/members?state={ST}&district={N}`,
        member: `${origin}/v1/members/{bioguideId}`,
        memberVotes: `${origin}/v1/members/{bioguideId}/votes`,
        district: `${origin}/v1/districts/{ST}-{N}`,
        mcp: `${origin}/mcp`,
        openapi: `${origin}/openapi.yaml`,
        embed: `${origin}/embed.js`,
      },
      freeTier: { auth: "none", rateLimit: `${FREE_TIER_LIMIT} requests/minute/IP (best effort)`, apiKeys: "planned" },
      sources: SOURCES,
      disclaimer: DISCLAIMER,
    },
    { cache: "public, max-age=3600" }
  );
}

function withRateHeaders(res: Response, r: { limit: number; remaining: number; resetSeconds: number }): Response {
  const out = new Response(res.body, res);
  out.headers.set("X-RateLimit-Limit", String(r.limit));
  out.headers.set("X-RateLimit-Remaining", String(r.remaining));
  out.headers.set("X-RateLimit-Reset", String(r.resetSeconds));
  return out;
}

export async function handle(request: Request): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname;

  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: { ...CORS_HEADERS, "Cache-Control": "public, max-age=86400" } });
  }

  if (path === "/health") return json({ ok: true }, { cache: CACHE_NONE });

  const isApi = path === "/v1" || path.startsWith("/v1/");
  const isMcp = path === "/mcp" || path === "/mcp/";

  if (!isApi && !isMcp) {
    if (request.method !== "GET" && request.method !== "HEAD") return error(405, "method_not_allowed", "Only GET is supported here", { Allow: "GET, HEAD, OPTIONS" });
    if (path === "/" || path === "") return index(url.origin);
    if (path === "/openapi.yaml") return text(OPENAPI_YAML, "application/yaml; charset=utf-8");
    if (path === "/llms.txt") return text(LLMS_TXT, "text/plain; charset=utf-8");
    if (path === "/robots.txt") return text("User-agent: *\nAllow: /\n", "text/plain; charset=utf-8");
    return error(404, "not_found", "No such route. See /openapi.yaml");
  }

  const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const rate = limiter.check(ip);
  if (!rate.allowed) {
    return error(429, "rate_limited", `Free tier allows ${FREE_TIER_LIMIT} requests per minute per IP. Try again in ${rate.resetSeconds}s.`, {
      "Retry-After": String(rate.resetSeconds),
      "X-RateLimit-Limit": String(rate.limit),
      "X-RateLimit-Remaining": "0",
      "X-RateLimit-Reset": String(rate.resetSeconds),
    });
  }

  let res: Response;
  if (isMcp) {
    res = await handleMcp(request);
  } else if (request.method !== "GET" && request.method !== "HEAD") {
    res = error(405, "method_not_allowed", "This API is read-only; use GET", { Allow: "GET, HEAD, OPTIONS" });
  } else {
    res = handleApi(url) ?? error(404, "not_found", "No such route. See /openapi.yaml");
    if (request.method === "HEAD") res = new Response(null, res);
  }
  return withRateHeaders(res, rate);
}

export default {
  async fetch(request: Request): Promise<Response> {
    try {
      return await handle(request);
    } catch {
      return error(500, "internal_error", "Something went wrong");
    }
  },
};
