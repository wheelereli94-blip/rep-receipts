import {
  billVoteRows,
  districtInfo,
  getBill,
  getMember,
  memberVotes,
  membersFor,
  searchBills,
  type Chamber,
} from "./data";
import { error, ok } from "./http";

const CATEGORIES = new Set(["healthcare", "taxes-economy", "tech-privacy", "energy", "defense", "civil-rights"]);
const BILL_ID = /^[a-z0-9_]{1,64}$/;
const BIOGUIDE = /^[A-Za-z]\d{6}$/;
const STATE = /^[A-Za-z]{2}$/;

class BadParam extends Error {}

function intParam(params: URLSearchParams, name: string, def: number, min: number, max: number): number {
  const raw = params.get(name);
  if (raw === null || raw === "") return def;
  if (!/^\d+$/.test(raw)) throw new BadParam(`'${name}' must be a whole number`);
  const n = Number(raw);
  if (n < min || n > max) throw new BadParam(`'${name}' must be between ${min} and ${max}`);
  return n;
}

function chamberParam(params: URLSearchParams): Chamber | undefined {
  const c = params.get("chamber");
  if (!c) return undefined;
  if (c !== "house" && c !== "senate") throw new BadParam("'chamber' must be 'house' or 'senate'");
  return c;
}

function stateParam(raw: string | null): string | undefined {
  if (!raw) return undefined;
  if (!STATE.test(raw)) throw new BadParam("'state' must be a two-letter state code");
  return raw.toUpperCase();
}

export function parseDistrict(raw: string | null): number | undefined {
  if (raw === null || raw === "") return undefined;
  if (/^al$/i.test(raw)) return 0;
  if (!/^\d{1,2}$/.test(raw)) throw new BadParam("'district' must be a number (0 or AL for at-large)");
  return Number(raw);
}

function paginate<T>(items: T[], params: URLSearchParams) {
  const limit = intParam(params, "limit", 50, 1, 100);
  const offset = intParam(params, "offset", 0, 0, 100_000);
  return { page: items.slice(offset, offset + limit), pagination: { total: items.length, limit, offset } };
}

/** Handles /v1/* GET routes. Returns null when no route matches. */
export function handleApi(url: URL): Response | null {
  try {
    return route(url);
  } catch (e) {
    if (e instanceof BadParam) return error(400, "bad_request", e.message);
    throw e;
  }
}

function route(url: URL): Response | null {
  const p = url.searchParams;
  const parts = url.pathname.replace(/\/+$/, "").split("/").slice(2).map(decodeURIComponent); // after /v1

  if (parts[0] === "bills") {
    if (parts.length === 1) {
      const category = p.get("category") ?? undefined;
      if (category && !CATEGORIES.has(category)) throw new BadParam(`Unknown category '${category}'`);
      const q = p.get("q") ?? undefined;
      if (q && q.length > 100) throw new BadParam("'q' must be 100 characters or fewer");
      const congressRaw = p.get("congress");
      const congress = congressRaw ? intParam(p, "congress", 0, 1, 200) : undefined;
      const bills = searchBills({ q, category, congress, chamber: chamberParam(p) });
      const { page, pagination } = paginate(bills, p);
      return ok(page, { pagination });
    }
    const id = parts[1];
    if (!BILL_ID.test(id)) return error(404, "not_found", "No tracked bill with that ID");
    const bill = getBill(id);
    if (!bill) return error(404, "not_found", "No tracked bill with that ID");
    if (parts.length === 2) return ok(bill);
    if (parts.length === 3 && parts[2] === "votes") {
      const pos = p.get("position")?.toUpperCase();
      if (pos && pos !== "YEA" && pos !== "NAY") throw new BadParam("'position' must be YEA or NAY");
      const rows = billVoteRows(bill, { position: pos as "YEA" | "NAY" | undefined, state: stateParam(p.get("state")) });
      return ok({ bill, ...rows });
    }
    return null;
  }

  if (parts[0] === "members") {
    if (parts.length === 1) {
      const state = stateParam(p.get("state"));
      const district = parseDistrict(p.get("district"));
      if (district !== undefined && !state) throw new BadParam("'district' needs 'state'");
      const members = membersFor({ state, district, chamber: chamberParam(p) });
      const { page, pagination } = paginate(members, p);
      return ok(page, { pagination });
    }
    const id = parts[1];
    if (!BIOGUIDE.test(id)) throw new BadParam("Bioguide IDs look like K000377");
    const member = getMember(id.toUpperCase());
    if (!member) return error(404, "not_found", "No member with that bioguide ID in this dataset");
    if (parts.length === 2) return ok(member);
    if (parts.length === 3 && parts[2] === "votes") {
      const limit = intParam(p, "limit", 50, 1, 50);
      const recordedOnly = p.get("recordedOnly") === "true";
      return ok({ member, votes: memberVotes(member, { limit, recordedOnly }) });
    }
    return null;
  }

  if (parts[0] === "districts" && parts.length === 2) {
    const m = /^([A-Za-z]{2})-(\d{1,2}|AL)$/i.exec(parts[1]);
    if (!m) throw new BadParam("District must look like ME-01, ME-1 or VT-AL");
    return ok(districtInfo(m[1].toUpperCase(), parseDistrict(m[2])!));
  }

  return null;
}
