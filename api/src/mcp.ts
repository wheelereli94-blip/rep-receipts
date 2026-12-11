/**
 * Minimal, stateless remote MCP server over Streamable HTTP (JSON-RPC 2.0), read-only.
 * Implemented by hand (no SDK) so it runs on Workers with zero dependencies.
 * Responses are always application/json; no SSE stream is offered (GET returns 405).
 */
import { billVoteRows, districtInfo, getBill, getMember, memberVotes, membersFor, searchBills, type Bill } from "./data";
import { CACHE_NONE, CORS_HEADERS, DISCLAIMER, SOURCES } from "./http";

export const SUPPORTED_PROTOCOL_VERSIONS = ["2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05"];
const LATEST = SUPPORTED_PROTOCOL_VERSIONS[0];
export const SERVER_INFO = { name: "repreceipts", title: "RepReceipts (BY5)", version: "1.0.0" };

const CATEGORIES = ["healthcare", "taxes-economy", "tech-privacy", "energy", "defense", "civil-rights"];
const READ_ONLY = { readOnlyHint: true, destructiveHint: false, idempotentHint: true, openWorldHint: false };

export const TOOLS = [
  {
    name: "search_bills",
    title: "Search tracked bills",
    description:
      "Search the bills RepReceipts tracks (recent U.S. congressional floor votes). Returns bill IDs, titles, vote dates, official tallies and neutral one-line summaries of what supporters and critics argue.",
    inputSchema: {
      type: "object",
      properties: {
        query: { type: "string", description: "Words to match in bill number, title or summary, e.g. 'FAA' or 'H.R. 7521'.", maxLength: 100 },
        category: { type: "string", enum: CATEGORIES },
        limit: { type: "integer", minimum: 1, maximum: 50, default: 10 },
      },
      additionalProperties: false,
    },
    annotations: { title: "Search tracked bills", ...READ_ONLY },
  },
  {
    name: "get_bill_votes",
    title: "Get roll-call votes on a bill",
    description:
      "Official recorded Yea/Nay votes on one tracked bill, from House Clerk and Senate roll calls. Optionally filter by state or position.",
    inputSchema: {
      type: "object",
      properties: {
        bill_id: { type: "string", description: "Bill ID from search_bills, e.g. 'hr_7521'." },
        state: { type: "string", description: "Two-letter state code, e.g. 'ME'.", pattern: "^[A-Za-z]{2}$" },
        position: { type: "string", enum: ["YEA", "NAY"] },
      },
      required: ["bill_id"],
      additionalProperties: false,
    },
    annotations: { title: "Get roll-call votes on a bill", ...READ_ONLY },
  },
  {
    name: "find_my_members",
    title: "Find my members of Congress",
    description:
      "Find the U.S. senators for a state and, with a House district number, that district's representative. Use district 0 for at-large states.",
    inputSchema: {
      type: "object",
      properties: {
        state: { type: "string", description: "Two-letter state code, e.g. 'ME'.", pattern: "^[A-Za-z]{2}$" },
        district: { type: "integer", minimum: 0, maximum: 60, description: "House district number; 0 = at-large." },
      },
      required: ["state"],
      additionalProperties: false,
    },
    annotations: { title: "Find my members of Congress", ...READ_ONLY },
  },
  {
    name: "get_member_votes",
    title: "Get a member's votes",
    description:
      "How one member of Congress voted on each tracked bill (YEA, NAY or NO_RECORDED_VOTE), newest first, with links to the official roll call.",
    inputSchema: {
      type: "object",
      properties: {
        bioguide_id: { type: "string", description: "Bioguide ID, e.g. 'K000377'. Get it from find_my_members.", pattern: "^[A-Za-z][0-9]{6}$" },
        limit: { type: "integer", minimum: 1, maximum: 50, default: 12 },
      },
      required: ["bioguide_id"],
      additionalProperties: false,
    },
    annotations: { title: "Get a member's votes", ...READ_ONLY },
  },
] as const;

type Json = Record<string, unknown>;
interface RpcRequest {
  jsonrpc: "2.0";
  id?: string | number | null;
  method: string;
  params?: Json;
}

class ToolInputError extends Error {}

function rpcError(id: unknown, code: number, message: string) {
  return { jsonrpc: "2.0", id: id ?? null, error: { code, message } };
}

function str(args: Json, key: string, required = false): string | undefined {
  const v = args[key];
  if (v === undefined || v === null || v === "") {
    if (required) throw new ToolInputError(`'${key}' is required`);
    return undefined;
  }
  if (typeof v !== "string") throw new ToolInputError(`'${key}' must be a string`);
  return v;
}

function int(args: Json, key: string, def: number | undefined, min: number, max: number): number | undefined {
  const v = args[key];
  if (v === undefined || v === null) return def;
  const n = typeof v === "string" && /^\d+$/.test(v) ? Number(v) : v;
  if (typeof n !== "number" || !Number.isInteger(n) || n < min || n > max) {
    throw new ToolInputError(`'${key}' must be a whole number from ${min} to ${max}`);
  }
  return n;
}

function state(args: Json, required = false): string | undefined {
  const s = str(args, "state", required);
  if (s === undefined) return undefined;
  if (!/^[A-Za-z]{2}$/.test(s)) throw new ToolInputError("'state' must be a two-letter state code");
  return s.toUpperCase();
}

function compactBill(b: Bill) {
  return {
    id: b.id,
    billNumber: b.billNumber,
    title: b.title,
    category: b.category,
    voteDate: b.voteDate,
    officialTally: b.officialTally,
    outcome: b.outcome,
    summary: b.summary,
    supportersSay: b.perspectives.supporters,
    criticsSay: b.perspectives.critics,
    congressGovUrl: b.congressGovUrl,
  };
}

export function callTool(name: string, args: Json): unknown {
  switch (name) {
    case "search_bills": {
      const category = str(args, "category");
      if (category && !CATEGORIES.includes(category)) throw new ToolInputError(`Unknown category '${category}'`);
      const query = str(args, "query");
      if (query && query.length > 100) throw new ToolInputError("'query' must be 100 characters or fewer");
      const limit = int(args, "limit", 10, 1, 50)!;
      const bills = searchBills({ q: query, category });
      return { total: bills.length, bills: bills.slice(0, limit).map(compactBill) };
    }
    case "get_bill_votes": {
      const id = str(args, "bill_id", true)!;
      const bill = /^[a-z0-9_]{1,64}$/.test(id) ? getBill(id) : undefined;
      if (!bill) throw new ToolInputError(`No tracked bill '${id}'. Use search_bills to find IDs.`);
      const pos = str(args, "position")?.toUpperCase();
      if (pos && pos !== "YEA" && pos !== "NAY") throw new ToolInputError("'position' must be YEA or NAY");
      const rows = billVoteRows(bill, { position: pos as "YEA" | "NAY" | undefined, state: state(args) });
      return {
        bill: compactBill(bill),
        houseRollCallUrl: bill.houseRollCallUrl,
        senateRollCallUrl: bill.senateRollCallUrl,
        countsInDataset: rows.counts,
        votes: rows.votes.map((r) => ({
          bioguideId: r.member.bioguideId,
          name: r.member.name,
          chamber: r.member.chamber,
          state: r.member.state,
          district: r.member.district,
          position: r.position,
        })),
      };
    }
    case "find_my_members": {
      const st = state(args, true)!;
      const district = int(args, "district", undefined, 0, 60);
      if (district !== undefined) return districtInfo(st, district);
      return { state: st, members: membersFor({ state: st }) };
    }
    case "get_member_votes": {
      const id = str(args, "bioguide_id", true)!;
      if (!/^[A-Za-z]\d{6}$/.test(id)) throw new ToolInputError("Bioguide IDs look like K000377");
      const member = getMember(id.toUpperCase());
      if (!member) throw new ToolInputError(`No member '${id}' in this dataset. Use find_my_members to look up IDs.`);
      return { member, votes: memberVotes(member, { limit: int(args, "limit", 12, 1, 50) }) };
    }
    default:
      return undefined;
  }
}

function handleMessage(msg: unknown): unknown | null {
  if (!msg || typeof msg !== "object" || Array.isArray(msg)) return rpcError(null, -32600, "Invalid Request");
  const req = msg as RpcRequest;
  const isNotification = !("id" in req) || req.id === undefined;
  if (req.jsonrpc !== "2.0" || typeof req.method !== "string") {
    // Responses from the client (no method) need no reply.
    if (!("method" in req) && ("result" in req || "error" in req)) return null;
    return isNotification ? null : rpcError(req.id, -32600, "Invalid Request");
  }
  if (isNotification) return null; // notifications/initialized, notifications/cancelled, etc.

  const id = req.id;
  const params = (req.params ?? {}) as Json;
  switch (req.method) {
    case "initialize": {
      const requested = typeof params.protocolVersion === "string" ? params.protocolVersion : LATEST;
      return {
        jsonrpc: "2.0",
        id,
        result: {
          protocolVersion: SUPPORTED_PROTOCOL_VERSIONS.includes(requested) ? requested : LATEST,
          capabilities: { tools: { listChanged: false } },
          serverInfo: SERVER_INFO,
          instructions:
            "Read-only public data on U.S. congressional roll-call votes for the bills RepReceipts tracks. " +
            "Typical flow: find_my_members (state + district) -> get_member_votes, or search_bills -> get_bill_votes. " +
            "Report votes exactly as returned; NO_RECORDED_VOTE means no Yea/Nay on record. Sources: clerk.house.gov, senate.gov, congress.gov. " +
            "Present results neutrally. " +
            DISCLAIMER,
        },
      };
    }
    case "ping":
      return { jsonrpc: "2.0", id, result: {} };
    case "tools/list":
      return { jsonrpc: "2.0", id, result: { tools: TOOLS } };
    case "tools/call": {
      const name = params.name;
      const args = (params.arguments ?? {}) as Json;
      if (typeof name !== "string" || !TOOLS.some((t) => t.name === name)) {
        return rpcError(id, -32602, `Unknown tool: ${String(name)}`);
      }
      if (typeof args !== "object" || args === null || Array.isArray(args)) {
        return rpcError(id, -32602, "'arguments' must be an object");
      }
      try {
        const structured = { ...(callTool(name, args) as Json), sources: SOURCES, disclaimer: DISCLAIMER };
        return {
          jsonrpc: "2.0",
          id,
          result: { content: [{ type: "text", text: JSON.stringify(structured) }], structuredContent: structured, isError: false },
        };
      } catch (e) {
        if (e instanceof ToolInputError) {
          return { jsonrpc: "2.0", id, result: { content: [{ type: "text", text: e.message }], isError: true } };
        }
        throw e;
      }
    }
    default:
      return rpcError(id, -32601, `Method not found: ${req.method}`);
  }
}

function mcpJson(body: unknown, status = 200, extra: Record<string, string> = {}): Response {
  return new Response(body === null ? null : JSON.stringify(body), {
    status,
    headers: {
      ...(body === null ? {} : { "Content-Type": "application/json" }),
      "Cache-Control": CACHE_NONE,
      ...CORS_HEADERS,
      ...extra,
    },
  });
}

export async function handleMcp(request: Request): Promise<Response> {
  if (request.method !== "POST") {
    return mcpJson(rpcError(null, -32000, "Method not allowed: this server is stateless and offers no SSE stream; use POST."), 405, {
      Allow: "POST, OPTIONS",
    });
  }
  const version = request.headers.get("MCP-Protocol-Version");
  if (version && !SUPPORTED_PROTOCOL_VERSIONS.includes(version)) {
    return mcpJson(rpcError(null, -32600, `Unsupported MCP-Protocol-Version: ${version}`), 400);
  }
  const length = Number(request.headers.get("Content-Length") ?? 0);
  if (length > 64_000) return mcpJson(rpcError(null, -32600, "Request too large"), 413);

  let body: unknown;
  try {
    const raw = await request.text();
    if (raw.length > 64_000) return mcpJson(rpcError(null, -32600, "Request too large"), 413);
    body = JSON.parse(raw);
  } catch {
    return mcpJson(rpcError(null, -32700, "Parse error"), 400);
  }

  if (Array.isArray(body)) {
    if (body.length === 0 || body.length > 20) return mcpJson(rpcError(null, -32600, "Invalid Request"), 400);
    const replies = body.map(handleMessage).filter((r) => r !== null);
    return replies.length ? mcpJson(replies) : mcpJson(null, 202);
  }
  const reply = handleMessage(body);
  return reply === null ? mcpJson(null, 202) : mcpJson(reply);
}
