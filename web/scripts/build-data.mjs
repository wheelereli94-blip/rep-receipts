#!/usr/bin/env node
// Builds web/data/data.json for the RepReceipts web app from public data the Android app
// already ships in this repo:
//   - app/src/main/resources/roll_call_votes.json            (House Clerk + Senate roll calls, Yea/Nay by bioguide ID)
//   - app/src/main/java/com/example/data/FallbackBillsDataset.kt       (tracked bills, in the app's own order)
//   - app/src/main/java/com/example/data/FallbackLegislatorsDataset.kt (bundled member roster)
//   - app/src/main/java/com/example/data/UsStatesCatalog.kt            (states, ZIP prefixes, district counts)
//   - app/src/main/java/com/example/data/ZipDistrictResolver.kt        (verified ZIP -> district table)
//
// Optional: --roster <path to legislators-current.json> (the public-domain @unitedstates
// congress-legislators file) to replace the bundled House list with every current member.
//
// No user data of any kind is read or written. Phone numbers are intentionally dropped.
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const webDir = resolve(here, "..");
const repoDir = resolve(webDir, "..");
const appData = resolve(repoDir, "app/src/main/java/com/example/data");
const read = (p) => readFileSync(p, "utf8");

const votesRaw = JSON.parse(read(resolve(repoDir, "app/src/main/resources/roll_call_votes.json")));
const billsKt = read(resolve(appData, "FallbackBillsDataset.kt"));
const legislatorsKt = read(resolve(appData, "FallbackLegislatorsDataset.kt"));
const statesKt = read(resolve(appData, "UsStatesCatalog.kt"));
const zipKt = read(resolve(appData, "ZipDistrictResolver.kt"));

const MONTHS = { Jan: "01", Feb: "02", Mar: "03", Apr: "04", May: "05", Jun: "06", Jul: "07", Aug: "08", Sep: "09", Oct: "10", Nov: "11", Dec: "12" };
function isoDate(s) {
  const m = /^([A-Z][a-z]{2}) (\d{1,2}), (\d{4})$/.exec((s ?? "").trim());
  if (!m) throw new Error(`Unparseable vote date: ${s}`);
  return `${m[3]}-${MONTHS[m[1]]}-${m[2].padStart(2, "0")}`;
}

const CATEGORY = {
  HEALTHCARE: "Healthcare",
  TAXES_ECONOMY: "Taxes & Economy",
  TECH_PRIVACY: "Tech & Privacy",
  ENERGY: "Energy",
  DEFENSE: "Defense",
  CIVIL_RIGHTS: "Civil Rights",
};

function field(block, name) {
  const str = new RegExp(`\\b${name}\\s*=\\s*"([^"]*)"`).exec(block);
  if (str) return str[1];
  if (new RegExp(`\\b${name}\\s*=\\s*null`).test(block)) return null;
  return undefined;
}

function congressGovUrl(billNumber, congress) {
  const m = /^(H\.R\.|S\.)\s*(\d+)$/.exec((billNumber ?? "").trim());
  if (!m || !congress) return null;
  const type = m[1] === "H.R." ? "house-bill" : "senate-bill";
  return `https://www.congress.gov/bill/${congress}th-congress/${type}/${m[2]}`;
}

// Bills, kept in the Android app's curated order (most recognizable first).
const bills = [];
for (const chunk of billsKt.split("BillRecord(").slice(1)) {
  const block = chunk.split("recordedVotes")[0];
  const id = field(block, "id");
  if (!id) continue;
  const categoryKey = /category\s*=\s*BillCategory\.([A-Z_]+)/.exec(block)?.[1];
  const congressSession = field(block, "congressSession");
  const congress = Number(/^(\d+)(st|nd|rd|th) Congress/.exec(congressSession ?? "")?.[1]) || null;
  const billNumber = field(block, "billNumber");
  bills.push({
    id,
    billNumber,
    title: field(block, "shortTitle"),
    category: CATEGORY[categoryKey] ?? "Other",
    voteDate: isoDate(field(block, "voteDate")),
    congressSession,
    summary: field(block, "summary"),
    supporters: field(block, "argumentFor"),
    critics: field(block, "argumentAgainst"),
    outcome: field(block, "sponsorNote"),
    officialTally: field(block, "rollCallSummary"),
    houseRollCallUrl: field(block, "houseRollCallUrl") ?? null,
    senateRollCallUrl: field(block, "senateRollCallUrl") ?? null,
    congressGovUrl: congressGovUrl(billNumber, congress),
  });
}
if (bills.length === 0) throw new Error("No bills parsed from FallbackBillsDataset.kt");

// Members (no party, no phone: the web app is strictly nonpartisan and needs neither).
const members = new Map();
const callRe = /\b(sen|rep)\("([A-Z]\d{6})",\s*"([^"]+)",\s*Party\.([A-Z]+),\s*"([A-Z]{2})",\s*(?:(\d+),\s*)?"[^"]*",\s*"([^"]+)"\)/g;
for (const m of legislatorsKt.matchAll(callRe)) {
  const [, kind, id, name, , state, district, slug] = m;
  const senate = kind === "sen";
  members.set(id, {
    id,
    name,
    lastName: null,
    chamber: senate ? "senate" : "house",
    state,
    district: senate ? null : Number(district),
    url: senate ? `https://www.${slug}.senate.gov` : `https://${slug}.house.gov`,
  });
}

const rosterFlag = process.argv.indexOf("--roster");
if (rosterFlag !== -1) {
  const roster = JSON.parse(read(resolve(process.argv[rosterFlag + 1])));
  for (const person of roster) {
    const id = person?.id?.bioguide;
    const term = person?.terms?.[person.terms.length - 1];
    if (!id || !term || !["sen", "rep"].includes(term.type)) continue;
    const senate = term.type === "sen";
    members.set(id, {
      id,
      name: person.name?.official_full ?? [person.name?.first, person.name?.last].filter(Boolean).join(" "),
      lastName: person.name?.last ?? null,
      chamber: senate ? "senate" : "house",
      state: term.state,
      district: senate ? null : Number(term.district ?? 0),
      url: term.url ?? null,
    });
  }
}

// States: StateMeta("AL", "Alabama", "01", 7, listOf(350..369))
const states = [];
const stateRe = /StateMeta\("([A-Z]{2})",\s*"([^"]+)",\s*"(\d{2})",\s*(\d+),\s*listOf\(([^)]*)\)\)/g;
for (const m of statesKt.matchAll(stateRe)) {
  const ranges = [...m[5].matchAll(/(\d+)\.\.(\d+)/g)].map((r) => [Number(r[1]), Number(r[2])]);
  states.push({ code: m[1], name: m[2], fips: m[3], districts: Number(m[4]), zipPrefixes: ranges });
}
if (states.length !== 50) throw new Error(`Expected 50 states, parsed ${states.length}`);

// Verified ZIP table: "04073" to KnownZipEntry("ME", listOf(1), "Sanford")
const zips = {};
const zipRe = /"(\d{5})"\s+to\s+KnownZipEntry\("([A-Z]{2})",\s*listOf\(([\d,\s]+)\)(?:,\s*"([^"]*)")?\)/g;
for (const m of zipKt.matchAll(zipRe)) {
  zips[m[1]] = { state: m[2], districts: m[3].split(",").map((d) => Number(d.trim())), city: m[4] ?? null };
}
if (Object.keys(zips).length === 0) throw new Error("No ZIP entries parsed from ZipDistrictResolver.kt");

// Recorded votes for members in the roster only, as compact "Y"/"N".
const votes = {};
for (const bill of bills) {
  const out = {};
  for (const [id, pos] of Object.entries(votesRaw[bill.id] ?? {})) {
    if (!members.has(id)) continue;
    if (pos === "Y" || pos === "N") out[id] = pos;
  }
  votes[bill.id] = out;
}

const dataset = {
  source: "RepReceipts bundled public roll-call dataset (clerk.house.gov, senate.gov, congress.gov)",
  roster: rosterFlag !== -1 ? "full" : "bundled",
  bills,
  members: [...members.values()].sort((a, b) => a.id.localeCompare(b.id)),
  states,
  zips,
  votes,
};

const outDir = resolve(webDir, "data");
mkdirSync(outDir, { recursive: true });
writeFileSync(resolve(outDir, "data.json"), JSON.stringify(dataset) + "\n");
const voteCount = Object.values(votes).reduce((n, v) => n + Object.keys(v).length, 0);
console.log(`Built ${bills.length} bills, ${dataset.members.length} members, ${states.length} states, ${Object.keys(zips).length} ZIPs, ${voteCount} recorded votes.`);
