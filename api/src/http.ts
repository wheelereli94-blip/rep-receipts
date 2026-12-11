export const SOURCES = [
  { name: "Office of the Clerk, U.S. House of Representatives", url: "https://clerk.house.gov" },
  { name: "United States Senate", url: "https://www.senate.gov" },
  { name: "Congress.gov (Library of Congress)", url: "https://www.congress.gov" },
] as const;

export const DISCLAIMER =
  "Public roll-call records compiled by RepReceipts (BY5, https://by5.app). Not affiliated with, endorsed by, or speaking for any government body.";

export const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type, Accept, Mcp-Session-Id, MCP-Protocol-Version, Last-Event-ID",
  "Access-Control-Expose-Headers": "X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset, Retry-After, Mcp-Session-Id",
  "Access-Control-Max-Age": "86400",
};

export const CACHE_DATA = "public, max-age=3600, s-maxage=86400";
export const CACHE_NONE = "no-store";

export function json(body: unknown, init: { status?: number; cache?: string; headers?: Record<string, string> } = {}): Response {
  return new Response(JSON.stringify(body, null, 2), {
    status: init.status ?? 200,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": init.cache ?? CACHE_DATA,
      "X-Content-Type-Options": "nosniff",
      ...CORS_HEADERS,
      ...(init.headers ?? {}),
    },
  });
}

export function ok(data: unknown, extra: Record<string, unknown> = {}): Response {
  return json({ data, ...extra, sources: SOURCES, disclaimer: DISCLAIMER });
}

export function error(status: number, code: string, message: string, headers?: Record<string, string>): Response {
  return json(
    { error: { code, message }, sources: SOURCES, disclaimer: DISCLAIMER },
    { status, cache: status === 404 ? "public, max-age=300" : CACHE_NONE, headers }
  );
}

export function text(body: string, contentType: string, cache = CACHE_DATA): Response {
  return new Response(body, {
    headers: { "Content-Type": contentType, "Cache-Control": cache, "X-Content-Type-Options": "nosniff", ...CORS_HEADERS },
  });
}
