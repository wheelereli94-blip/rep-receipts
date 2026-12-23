#!/usr/bin/env node
// Refreshes web/scripts/roster.json: every sitting senator and House member for the 50 states.
// Source: the public-domain @unitedstates congress-legislators project.
//
//   node scripts/update-roster.mjs                 download the current list
//   node scripts/update-roster.mjs --file x.json   use a copy already on disk
//
// Then run `npm run build:data`. No party or phone number is kept.
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const SOURCE = "https://raw.githubusercontent.com/unitedstates/congress-legislators/gh-pages/legislators-current.json";
const NOT_STATES = new Set(["AS", "DC", "GU", "MP", "PR", "VI"]);
const out = resolve(dirname(fileURLToPath(import.meta.url)), "roster.json");

const fileFlag = process.argv.indexOf("--file");
let people;
if (fileFlag !== -1) {
  people = JSON.parse(readFileSync(resolve(process.argv[fileFlag + 1]), "utf8"));
} else {
  const res = await fetch(SOURCE);
  if (!res.ok) throw new Error(`Roster download failed: HTTP ${res.status}`);
  people = await res.json();
}

const today = new Date().toISOString().slice(0, 10);
const members = [];
for (const person of people) {
  const term = person.terms.at(-1);
  // A term that has ended or not begun is not a sitting member.
  if (NOT_STATES.has(term.state) || term.start > today || term.end < today) continue;
  members.push({
    id: person.id.bioguide,
    name: person.name.official_full ?? `${person.name.first} ${person.name.last}`,
    lastName: person.name.last,
    chamber: term.type === "sen" ? "senate" : "house",
    state: term.state,
    district: term.type === "sen" ? null : term.district,
    url: term.url ?? null,
  });
}
members.sort((a, b) => a.id.localeCompare(b.id));

const senators = members.filter((m) => m.chamber === "senate").length;
const house = members.length - senators;
// Seats go vacant, but a big gap means the source is mid-update. Keep the old file then.
if (senators < 95 || senators > 100 || house < 420 || house > 435) {
  throw new Error(`Unexpected roster size: ${senators} senators, ${house} House members. roster.json was not changed.`);
}
writeFileSync(out, `{"asOf":"${today}","members":[\n${members.map((m) => JSON.stringify(m)).join(",\n")}\n]}\n`);
console.log(`Roster as of ${today}: ${senators} senators, ${house} House members (${435 - house} seats vacant or not listed).`);
