import raw from "./generated/data.json";

export type Chamber = "house" | "senate";
export type Position = "YEA" | "NAY" | "NO_RECORDED_VOTE";

export interface Bill {
  id: string;
  billNumber: string;
  title: string;
  category: string;
  congress: number | null;
  voteDate: string;
  congressSession: string;
  chambers: Chamber[];
  summary: string;
  perspectives: { supporters: string; critics: string };
  outcome: string;
  officialTally: string;
  houseRollCallUrl: string | null;
  senateRollCallUrl: string | null;
  congressGovUrl: string | null;
}

export interface RosterMember {
  bioguideId: string;
  name: string;
  chamber: Chamber;
  state: string;
  district: number | null;
  party: string | null;
  officialUrl: string | null;
  photoUrl: string | null;
}

export interface Member extends Omit<RosterMember, "name" | "chamber" | "state"> {
  name: string | null;
  chamber: Chamber | null;
  state: string | null;
  bioguideUrl: string;
  inRoster: boolean;
}

interface Dataset {
  bills: Bill[];
  members: RosterMember[];
  votes: Record<string, Record<string, "YEA" | "NAY">>;
}

const dataset = raw as unknown as Dataset;

export const BILLS: readonly Bill[] = dataset.bills;
const billById = new Map(BILLS.map((b) => [b.id, b]));
const rosterById = new Map(dataset.members.map((m) => [m.bioguideId, m]));
const votedIds = new Set<string>();
for (const byMember of Object.values(dataset.votes)) for (const id of Object.keys(byMember)) votedIds.add(id);

export const ROSTER: readonly RosterMember[] = dataset.members;

export function getBill(id: string): Bill | undefined {
  return billById.get(id);
}

export function billVotes(id: string): Record<string, "YEA" | "NAY"> {
  return dataset.votes[id] ?? {};
}

export function bioguideUrl(id: string): string {
  return `https://bioguide.congress.gov/search/bio/${id}`;
}

export function toMember(r: RosterMember): Member {
  return { ...r, bioguideUrl: bioguideUrl(r.bioguideId), inRoster: true };
}

/** A member from the roster, or a minimal record when the ID only appears in roll-call data. */
export function getMember(id: string): Member | undefined {
  const r = rosterById.get(id);
  if (r) return toMember(r);
  if (!votedIds.has(id)) return undefined;
  return {
    bioguideId: id,
    name: null,
    chamber: null,
    state: null,
    district: null,
    party: null,
    officialUrl: null,
    photoUrl: `https://unitedstates.github.io/images/congress/225x275/${id}.jpg`,
    bioguideUrl: bioguideUrl(id),
    inRoster: false,
  };
}

export function positionFor(billId: string, bioguideId: string): Position {
  return dataset.votes[billId]?.[bioguideId] ?? "NO_RECORDED_VOTE";
}

export function membersFor(opts: { state?: string; district?: number; chamber?: Chamber }): Member[] {
  const { state, district, chamber } = opts;
  return ROSTER.filter((m) => {
    if (state && m.state !== state) return false;
    if (chamber && m.chamber !== chamber) return false;
    if (district !== undefined && m.chamber === "house" && m.district !== district) return false;
    return true;
  })
    .map(toMember)
    .sort((a, b) =>
      a.chamber === b.chamber
        ? (a.state ?? "").localeCompare(b.state ?? "") || (a.district ?? 0) - (b.district ?? 0) || a.bioguideId.localeCompare(b.bioguideId)
        : a.chamber === "senate"
          ? -1
          : 1
    );
}

export function searchBills(opts: { q?: string; category?: string; congress?: number; chamber?: Chamber }): Bill[] {
  const q = opts.q?.trim().toLowerCase();
  return BILLS.filter((b) => {
    if (opts.category && b.category !== opts.category) return false;
    if (opts.congress && b.congress !== opts.congress) return false;
    if (opts.chamber && !b.chambers.includes(opts.chamber)) return false;
    if (q) {
      const hay = `${b.id} ${b.billNumber} ${b.billNumber.replace(/\./g, "")} ${b.title} ${b.summary} ${b.category}`.toLowerCase();
      if (!q.split(/\s+/).every((word) => hay.includes(word))) return false;
    }
    return true;
  });
}

export function rollCallUrlFor(bill: Bill, member: Member): string | null {
  if (member.chamber === "senate") return bill.senateRollCallUrl;
  if (member.chamber === "house") return bill.houseRollCallUrl;
  return bill.houseRollCallUrl ?? bill.senateRollCallUrl;
}

export function memberVotes(member: Member, opts: { limit?: number; recordedOnly?: boolean } = {}) {
  const rows = BILLS.map((bill) => ({
    bill: {
      id: bill.id,
      billNumber: bill.billNumber,
      title: bill.title,
      category: bill.category,
      voteDate: bill.voteDate,
      officialTally: bill.officialTally,
    },
    position: positionFor(bill.id, member.bioguideId),
    rollCallUrl: rollCallUrlFor(bill, member),
  })).filter((row) => !opts.recordedOnly || row.position !== "NO_RECORDED_VOTE");
  return rows.slice(0, opts.limit ?? rows.length);
}

export function billVoteRows(bill: Bill, opts: { position?: "YEA" | "NAY"; state?: string } = {}) {
  const byMember = billVotes(bill.id);
  let yea = 0;
  let nay = 0;
  const rows: { member: Member; position: Position }[] = [];
  for (const [id, position] of Object.entries(byMember)) {
    if (position === "YEA") yea++;
    else nay++;
    if (opts.position && position !== opts.position) continue;
    const member = getMember(id)!;
    if (opts.state && member.state !== opts.state) continue;
    rows.push({ member, position });
  }
  rows.sort((a, b) => a.member.bioguideId.localeCompare(b.member.bioguideId));
  return { counts: { yea, nay }, votes: rows };
}

export function districtInfo(state: string, district: number) {
  const representative = ROSTER.find((m) => m.chamber === "house" && m.state === state && m.district === district);
  const senators = ROSTER.filter((m) => m.chamber === "senate" && m.state === state).map(toMember);
  return {
    state,
    district,
    label: `${state}-${district === 0 ? "AL" : String(district).padStart(2, "0")}`,
    representative: representative ? toMember(representative) : null,
    senators,
    note: representative
      ? null
      : "This district's representative is not in the bundled roster. Their votes are still available by bioguide ID at /v1/members/{bioguideId}/votes.",
  };
}
