#!/usr/bin/env node
// Builds the static dataset the Worker serves, from public government data that the
// RepReceipts Android app already ships:
//   - app/src/main/resources/roll_call_votes.json  (House Clerk + Senate roll-call Yea/Nay by bioguide ID)
//   - app/src/main/java/com/example/data/FallbackBillsDataset.kt  (tracked bill metadata)
//   - app/src/main/java/com/example/data/FallbackLegislatorsDataset.kt  (bundled member roster)
// Optional: --roster <path to legislators-current.json> (public-domain @unitedstates
// congress-legislators file) to enrich the roster with every current member.
//
// No user data of any kind is read or written here. Phone numbers are intentionally dropped.
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const apiDir = resolve(here, "..");
const repoDir = resolve(apiDir, "..");
const appData = resolve(repoDir, "app/src/main/java/com/example/data");

const votesRaw = JSON.parse(readFileSync(resolve(repoDir, "app/src/main/resources/roll_call_votes.json"), "utf8"));
const billsKt = readFileSync(resolve(appData, "FallbackBillsDataset.kt"), "utf8");
const legislatorsKt = readFileSync(resolve(appData, "FallbackLegislatorsDataset.kt"), "utf8");

const MONTHS = { Jan: "01", Feb: "02", Mar: "03", Apr: "04", May: "05", Jun: "06", Jul: "07", Aug: "08", Sep: "09", Oct: "10", Nov: "11", Dec: "12" };
function isoDate(s) {
  const m = /^([A-Z][a-z]{2}) (\d{1,2}), (\d{4})$/.exec(s.trim());
  if (!m) throw new Error(`Unparseable vote date: ${s}`);
  return `${m[3]}-${MONTHS[m[1]]}-${m[2].padStart(2, "0")}`;
}

const CATEGORY = {
  HEALTHCARE: "healthcare",
  TAXES_ECONOMY: "taxes-economy",
  TECH_PRIVACY: "tech-privacy",
  ENERGY: "energy",
  DEFENSE: "defense",
  CIVIL_RIGHTS: "civil-rights",
};

function field(block, name) {
  const str = new RegExp(`\\b${name}\\s*=\\s*"([^"]*)"`).exec(block);
  if (str) return str[1];
  if (new RegExp(`\\b${name}\\s*=\\s*null`).test(block)) return null;
  return undefined;
}

function congressGovUrl(billNumber, congress) {
  const m = /^(H\.R\.|S\.)\s*(\d+)$/.exec(billNumber.trim());
  if (!m || !congress) return null;
  const type = m[1] === "H.R." ? "house-bill" : "senate-bill";
  return `https://www.congress.gov/bill/${congress}th-congress/${type}/${m[2]}`;
}

const bills = [];
for (const chunk of billsKt.split("BillRecord(").slice(1)) {
  const block = chunk.split("recordedVotes")[0];
  const id = field(block, "id");
  if (!id) continue;
  const categoryKey = /category\s*=\s*BillCategory\.([A-Z_]+)/.exec(block)?.[1];
  const congressSession = field(block, "congressSession");
  const congress = Number(/^(\d+)(st|nd|rd|th) Congress/.exec(congressSession ?? "")?.[1]) || null;
  const billNumber = field(block, "billNumber");
  const houseRollCallUrl = field(block, "houseRollCallUrl") ?? null;
  const senateRollCallUrl = field(block, "senateRollCallUrl") ?? null;
  const chambers = [houseRollCallUrl && "house", senateRollCallUrl && "senate"].filter(Boolean);
  bills.push({
    id,
    billNumber,
    title: field(block, "shortTitle"),
    category: CATEGORY[categoryKey] ?? "other",
    congress,
    voteDate: isoDate(field(block, "voteDate")),
    congressSession,
    chambers,
    summary: field(block, "summary"),
    perspectives: {
      supporters: field(block, "argumentFor"),
      critics: field(block, "argumentAgainst"),
    },
    outcome: field(block, "sponsorNote"),
    officialTally: field(block, "rollCallSummary"),
    houseRollCallUrl,
    senateRollCallUrl,
    congressGovUrl: congressGovUrl(billNumber, congress),
  });
}
bills.sort((a, b) => (a.voteDate < b.voteDate ? 1 : a.voteDate > b.voteDate ? -1 : 0));

const PARTY = { DEMOCRAT: "Democrat", REPUBLICAN: "Republican", INDEPENDENT: "Independent" };
const members = new Map();
const callRe = /\b(sen|rep)\("([A-Z]\d{6})",\s*"([^"]+)",\s*Party\.([A-Z]+),\s*"([A-Z]{2})",\s*(?:(\d+),\s*)?"[^"]*",\s*"([^"]+)"\)/g;
for (const m of legislatorsKt.matchAll(callRe)) {
  const [, kind, bioguideId, name, party, state, district, slug] = m;
  const senate = kind === "sen";
  members.set(bioguideId, {
    bioguideId,
    name,
    chamber: senate ? "senate" : "house",
    state,
    district: senate ? null : Number(district),
    party: PARTY[party] ?? party,
    officialUrl: senate ? `https://www.${slug}.senate.gov` : `https://${slug}.house.gov`,
    photoUrl: `https://unitedstates.github.io/images/congress/225x275/${bioguideId}.jpg`,
  });
}

// Optional enrichment from a local copy of legislators-current.json (public domain).
const rosterFlag = process.argv.indexOf("--roster");
if (rosterFlag !== -1) {
  const rosterPath = process.argv[rosterFlag + 1];
  const roster = JSON.parse(readFileSync(resolve(rosterPath), "utf8"));
  for (const person of roster) {
    const bioguideId = person?.id?.bioguide;
    const term = person?.terms?.[person.terms.length - 1];
    if (!bioguideId || !term) continue;
    const senate = term.type === "sen";
    members.set(bioguideId, {
      bioguideId,
      name: person.name?.official_full ?? [person.name?.first, person.name?.last].filter(Boolean).join(" "),
      chamber: senate ? "senate" : "house",
      state: term.state,
      district: senate ? null : Number(term.district ?? 0),
      party: term.party ?? null,
      officialUrl: term.url ?? null,
      photoUrl: `https://unitedstates.github.io/images/congress/225x275/${bioguideId}.jpg`,
    });
  }
}

const votes = {};
for (const bill of bills) {
  const raw = votesRaw[bill.id] ?? {};
  const out = {};
  for (const [bioguide, pos] of Object.entries(raw)) {
    if (!/^[A-Z]\d{6}$/.test(bioguide)) continue;
    if (pos === "Y") out[bioguide] = "YEA";
    else if (pos === "N") out[bioguide] = "NAY";
  }
  votes[bill.id] = out;
}

const dataset = {
  generatedFrom: "RepReceipts bundled public roll-call dataset",
  memberRoster: rosterFlag !== -1 ? "full" : "bundled",
  bills,
  members: [...members.values()].sort((a, b) => a.bioguideId.localeCompare(b.bioguideId)),
  votes,
};

const outDir = resolve(apiDir, "src/generated");
mkdirSync(outDir, { recursive: true });
writeFileSync(resolve(outDir, "data.json"), JSON.stringify(dataset) + "\n");

const yaml = readFileSync(resolve(apiDir, "openapi.yaml"), "utf8");
writeFileSync(
  resolve(outDir, "openapi.ts"),
  "// Generated by scripts/build-data.mjs from openapi.yaml. Do not edit by hand.\n" +
    `export const OPENAPI_YAML = ${JSON.stringify(yaml)};\n`
);

console.log(`Built ${bills.length} bills, ${dataset.members.length} members, ${Object.values(votes).reduce((n, v) => n + Object.keys(v).length, 0)} recorded votes.`);
