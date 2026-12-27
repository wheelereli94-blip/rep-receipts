// RepReceipts web core logic. Pure functions only (no DOM, no network, no storage) so the
// same code runs in the browser and in `node --test`.
// Ported from the Android app: ZipDistrictResolver, UsStatesCatalog, AlignmentCalculator,
// ScorecardGenerator (summary text), MemberNameFormatter and ChallengeCodeCodec.

export const MIN_VOTES_FOR_REVEAL = 3;
export const RECOMMENDED_VOTES_FOR_ACCURACY = 8;

// ---------------------------------------------------------------- member names

const NAME_SUFFIXES = new Set(["jr", "sr", "ii", "iii", "iv", "v", "vi", "vii", "phd", "md", "esq"]);
const SURNAME_PARTICLES = new Set(["van", "von", "de", "del", "della", "la", "le", "st", "san", "santa", "da", "di", "du"]);
const KNOWN_COMPOUND_SURNAMES = new Set([
  "cortez masto", "blunt rochester", "wasserman schultz", "watson coleman", "leger fernandez",
  "gluesenkamp perez", "mcclain delaney", "mcdonald rivet", "moore capito", "mcmorris rodgers",
  "jackson lee", "de la cruz", "van hollen", "van drew", "van duyne", "van orden", "van epps",
  "hernández rivera", "hernandez rivera", "graham nordone",
]);

/** Surname without suffixes (Jr., III...), keeping compound surnames like "Van Hollen". */
export function extractLastName(fullName) {
  const raw = String(fullName ?? "").trim().split(/\s+/).map((t) => t.replace(/^[,;]+|[,;]+$/g, "")).filter(Boolean);
  if (raw.length === 0) return "";
  if (raw.length === 1) return raw[0].replace(/[,.]+$/, "");
  const tokens = [...raw];
  while (tokens.length > 1) {
    const tail = tokens[tokens.length - 1].toLowerCase().replace(/[.,]/g, "");
    if (NAME_SUFFIXES.has(tail)) tokens.pop();
    else break;
  }
  const cleaned = tokens.map((t) => t.replace(/,+$/, ""));
  if (cleaned.length >= 3) {
    const lastThree = cleaned.slice(-3).join(" ");
    if (KNOWN_COMPOUND_SURNAMES.has(lastThree.toLowerCase())) return lastThree;
  }
  if (cleaned.length >= 2) {
    const lastTwo = cleaned.slice(-2).join(" ");
    if (KNOWN_COMPOUND_SURNAMES.has(lastTwo.toLowerCase())) return lastTwo;
    const penultimate = cleaned[cleaned.length - 2].toLowerCase().replace(/\./g, "");
    if (SURNAME_PARTICLES.has(penultimate)) return lastTwo;
  }
  return cleaned[cleaned.length - 1];
}

export function displayLastName(member) {
  const explicit = member?.lastName?.trim();
  return explicit || extractLastName(member?.name);
}

export function extractInitials(fullName, explicitLastName = null) {
  const isLetter = (c) => /\p{L}/u.test(c);
  const firstToken = String(fullName ?? "").trim().split(/\s+/).find((t) => [...t].some(isLetter));
  const firstChar = firstToken ? [...firstToken].find(isLetter) : undefined;
  const last = explicitLastName?.trim() || extractLastName(fullName);
  const lastChar = [...last].find(isLetter);
  if (firstChar && lastChar) return (firstChar + lastChar).toUpperCase();
  if (firstChar) return [...firstToken].filter(isLetter).slice(0, 2).join("").toUpperCase();
  return "US";
}

export function shortTitleName(member) {
  return `${member.chamber === "senate" ? "Sen." : "Rep."} ${displayLastName(member)}`;
}

export function chamberLabel(member) {
  return member.chamber === "senate" ? "U.S. Senator" : "U.S. Representative";
}

export function districtTag(stateCode, district) {
  if (district === null || district === undefined || district === 0) return `${stateCode}-AL`;
  return `${stateCode}-${String(district).padStart(2, "0")}`;
}

export function memberBadge(member) {
  if (member.chamber === "senate") return `${member.state} · U.S. Senate`;
  return `${districtTag(member.state, member.district)} · U.S. House`;
}

// ---------------------------------------------------------------- ZIP lookup

export function cleanZip(input) {
  const s = String(input ?? "").trim().slice(0, 5);
  return /^\d{5}$/.test(s) ? s : null;
}

export function findStateByZip(data, zip) {
  const z = cleanZip(zip);
  if (!z) return null;
  const prefix = Number(z.slice(0, 3));
  return data.states.find((st) => st.zipPrefixes.some(([lo, hi]) => prefix >= lo && prefix <= hi)) ?? null;
}

export function findState(data, code) {
  return data.states.find((s) => s.code === String(code ?? "").toUpperCase()) ?? null;
}

function match(state, districts, city = null) {
  const multi = districts.length > 1;
  return { ok: true, state, primaryDistrict: districts[0], candidates: districts, isMultiDistrictZip: multi, needsConfirmation: multi, city };
}

// Maine has two districts with a clean county boundary (mirrors ZipDistrictResolver.resolveMaineZip).
function resolveMaineZip(state, zip) {
  const n = Number(zip);
  const inRange = (lo, hi) => n >= lo && n <= hi;
  if (inRange(3900, 4199) || inRange(4530, 4579) || inRange(4841, 4865)) return match(state, [1]);
  if (inRange(4330, 4364)) return match(state, [1, 2]);
  if (inRange(4210, 4294) || inRange(4401, 4497) || inRange(4605, 4694) || inRange(4730, 4787) || inRange(4901, 4992)) {
    return match(state, [2]);
  }
  return match(state, [1, 2]);
}

/**
 * Resolves a ZIP to a state and House district using only bundled data, never guessing:
 * verified ZIP table first, then at-large states, then Maine's county rules. Anything else
 * in a multi-district state returns every district so the user picks theirs.
 */
export function resolveZip(data, input) {
  const zip = cleanZip(input);
  if (!zip) return { ok: false, reason: "invalid" };
  const state = findStateByZip(data, zip);
  const known = data.zips[zip];
  if (known) {
    const st = findState(data, known.state) ?? state;
    if (st) return match(st, known.districts, known.city);
  }
  if (!state) return { ok: false, reason: "unsupported" };
  if (state.districts <= 1) return match(state, [0]);
  if (state.code === "ME") return resolveMaineZip(state, zip);
  const all = Array.from({ length: state.districts }, (_, i) => i + 1);
  return { ok: true, state, primaryDistrict: 1, candidates: all, isMultiDistrictZip: true, needsConfirmation: true, city: null };
}

export function houseMemberFor(data, stateCode, district) {
  return data.members.find((m) => m.chamber === "house" && m.state === stateCode && m.district === district) ?? null;
}

export function delegationFor(data, stateCode, district) {
  const senators = data.members.filter((m) => m.chamber === "senate" && m.state === stateCode);
  const house = houseMemberFor(data, stateCode, district);
  return { senators, house, members: house ? [...senators, house] : [...senators] };
}

// ---------------------------------------------------------------- scoring

export function positionFor(data, billId, memberId) {
  const p = data.votes[billId]?.[memberId];
  return p === "Y" ? "YEA" : p === "N" ? "NAY" : "NO_RECORDED_VOTE";
}

export function substantiveVoteCount(votes, billIds = null) {
  const allowed = billIds ? new Set(billIds) : null;
  return Object.entries(votes ?? {}).filter(([id, v]) => (!allowed || allowed.has(id)) && (v.choice === "YEA" || v.choice === "NAY")).length;
}

/** Mirrors AlignmentCalculator.calculateForRep: high priority votes count double. */
export function calculateForRep(data, member, bills, votes) {
  const comparisons = [];
  let weightedMatched = 0;
  let weightedTotal = 0;
  let matched = 0;
  let mismatched = 0;
  let noRecord = 0;
  for (const bill of bills) {
    const v = votes[bill.id];
    if (!v || v.choice === "SKIP") continue;
    const repPos = positionFor(data, bill.id, member.id);
    if (repPos === "NO_RECORDED_VOTE") {
      noRecord++;
      continue;
    }
    const isMatch = v.choice === repPos;
    const weight = v.priority ? 2 : 1;
    weightedTotal += weight;
    if (isMatch) {
      weightedMatched += weight;
      matched++;
    } else {
      mismatched++;
    }
    comparisons.push({ bill, userChoice: v.choice, isHighPriority: !!v.priority, repPosition: repPos, isMatch });
  }
  const percent = weightedTotal > 0 ? Math.round((weightedMatched / weightedTotal) * 100) : null;
  const mismatches = comparisons.filter((c) => !c.isMatch);
  const biggestMismatch = mismatches.find((c) => c.isHighPriority) ?? mismatches[0] ?? null;
  return { member, percent, matched, mismatched, noRecord, weightedMatched, weightedTotal, comparisons, biggestMismatch };
}

export function calculateAll(data, members, bills, votes) {
  return members.map((m) => calculateForRep(data, m, bills, votes));
}

export function overallMatchPercent(results) {
  const scored = results.map((r) => r.percent).filter((p) => p !== null);
  if (scored.length === 0) return null;
  return Math.round(scored.reduce((a, b) => a + b, 0) / scored.length);
}

/** High-priority splits first, then the member with the lowest match. */
export function biggestOverallMismatch(results) {
  const all = results.flatMap((r) => r.comparisons.filter((c) => !c.isMatch).map((c) => ({ member: r.member, comparison: c, percent: r.percent ?? 100 })));
  all.sort((a, b) => (b.comparison.isHighPriority ? 1 : 0) - (a.comparison.isHighPriority ? 1 : 0) || a.percent - b.percent);
  return all[0] ?? null;
}

// ---------------------------------------------------------------- challenge codes
// Compatible with the Android ChallengeCodeCodec: one stable letter per bill ID. The code
// carries ONLY the bill list, never anyone's votes or district.

export const CODE_PREFIX = "RR-";
export const DEEP_LINK_SCHEME = "repreceipts";
export const DEEP_LINK_HOST = "challenge";

// A to L belonged to the first 12 bills. Keep in step with ChallengeCodeCodec.kt.
export const BILL_TOKENS = Object.freeze({
  s_1353_119: "M",
  s_4668_119: "N",
  hr_11270_119: "O",
  hr_2347_119: "P",
  hr_5334_119: "Q",
  hr_6500_119: "R",
  hr_6644_119: "S",
  s_2_119: "T",
  hr_7148_119: "U",
  hr_6938_119: "V",
  s_1071_119: "W",
  hr_5371_119: "X",
});
const TOKEN_TO_BILL = Object.freeze(Object.fromEntries(Object.entries(BILL_TOKENS).map(([id, t]) => [t, id])));

const distinct = (arr) => [...new Set(arr)];

/** `defaultBillIds` is the dataset's bill order; its first five are used when nothing encodes. */
export function encodeCode(billIds, defaultBillIds = []) {
  let tokens = distinct(billIds ?? []).map((id) => BILL_TOKENS[id]).filter(Boolean);
  if (tokens.length === 0) tokens = defaultBillIds.slice(0, 5).map((id) => BILL_TOKENS[id]).filter(Boolean);
  return CODE_PREFIX + tokens.join("");
}

export function buildDeepLink(billIds, defaultBillIds = []) {
  return `${DEEP_LINK_SCHEME}://${DEEP_LINK_HOST}?bills=${encodeCode(billIds, defaultBillIds).slice(CODE_PREFIX.length)}`;
}

/** A web link the Android decoder also reads, because it carries `bills=`. */
export function buildWebLink(baseUrl, billIds, defaultBillIds = []) {
  const url = new URL(baseUrl);
  url.search = "";
  url.hash = "";
  url.searchParams.set("bills", encodeCode(billIds, defaultBillIds).slice(CODE_PREFIX.length));
  return url.toString();
}

/** Reads a deep link, a web link, a bare code ("RR-ABCDE" or "ABCDE") or a pasted message. */
export function decodeBillIds(rawInput) {
  if (rawInput === null || rawInput === undefined) return [];
  const trimmed = String(rawInput).trim();
  if (!trimmed) return [];
  let payload = "";
  if (/bills=/i.test(trimmed)) payload = /bills=([A-Za-z]{1,20})/i.exec(trimmed)?.[1] ?? "";
  else if (/RR-/i.test(trimmed)) payload = /RR-([A-Za-z]{1,20})/i.exec(trimmed)?.[1] ?? "";
  else if (/^[A-Za-z]{1,20}$/.test(trimmed)) payload = trimmed;
  payload = payload.toUpperCase();
  if (!payload) return [];
  return distinct([...payload].map((t) => TOKEN_TO_BILL[t]).filter(Boolean));
}

export function buildChallengeShareText(billIds, allBills, webUrl) {
  const allIds = allBills.map((b) => b.id);
  let valid = (billIds ?? []).filter((id) => allIds.includes(id));
  if (valid.length === 0) valid = allIds.slice(0, 5);
  const lines = [
    `Take the same ${valid.length}-bill blind ballot on RepReceipts — no party labels, then compare your results on your own device.`,
    "",
    `Challenge code: ${encodeCode(valid, allIds)}`,
  ];
  if (webUrl) lines.push(`Open on the web: ${buildWebLink(webUrl, valid, allIds)}`);
  lines.push(`Open in the Android app: ${buildDeepLink(valid, allIds)}`);
  lines.push("", "Vote blind. Check the receipts. (Only the bill list is shared — votes stay private on each device.)");
  return lines.join("\n");
}

// ---------------------------------------------------------------- share summary

export function buildTextSummary({ tag, votedCount, results, spotlight, appUrl }) {
  const overall = overallMatchPercent(results);
  const lines = [
    overall !== null ? `My reps matched my blind ballot ${overall}%. What's yours?` : "I just checked my reps on RepReceipts. How often do yours match you?",
    "",
    `RepReceipts · ${tag} (${votedCount} bills):`,
  ];
  for (const r of results) {
    lines.push(
      r.percent !== null
        ? `• ${r.member.name} (${chamberLabel(r.member)}): ${r.percent}% (${r.matched} match / ${r.mismatched} split)`
        : `• ${r.member.name} (${chamberLabel(r.member)}): No recorded vote`
    );
  }
  if (spotlight) {
    const c = spotlight.comparison;
    lines.push("", `Biggest split: ${c.bill.billNumber} (${c.bill.title}) — I voted ${c.userChoice}, ${shortTitleName(spotlight.member)} voted ${c.repPosition}.`);
  }
  lines.push("", "Vote blind. Check the receipts. Free, no login, votes stay on your device.");
  if (appUrl) lines.push(appUrl);
  return lines.join("\n");
}

// ---------------------------------------------------------------- text layout (share card)

/** Greedy word wrap. `measure(text)` returns a width in the same units as maxWidth. */
export function wrapText(text, maxWidth, measure, maxLines = Infinity) {
  const words = String(text ?? "").split(/\s+/).filter(Boolean);
  const lines = [];
  let line = "";
  for (const word of words) {
    const candidate = line ? `${line} ${word}` : word;
    if (measure(candidate) <= maxWidth || !line) {
      line = candidate;
    } else {
      lines.push(line);
      line = word;
    }
  }
  if (line) lines.push(line);
  if (lines.length <= maxLines) return lines;
  const kept = lines.slice(0, maxLines);
  let last = kept[maxLines - 1];
  while (last.length > 1 && measure(`${last}…`) > maxWidth) last = last.slice(0, -1).trimEnd();
  kept[maxLines - 1] = `${last}…`;
  return kept;
}
