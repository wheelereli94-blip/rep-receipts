#!/usr/bin/env node
// Picks the bills by a fixed rule and downloads how every member voted on them.
//
// THE RULE: the 12 bills with the most recent votes, where the House and the Senate have each passed the
// bill in a recorded roll call. Newest first. Nothing else is considered: not the topic, not the margin,
// not how any member or party voted.
//   - Bills only (H.R. and S.). Joint resolutions, nominations and procedural votes are left out.
//   - Each chamber's vote is its latest one that passed the bill or agreed to the other chamber's changes.
//   - A bill's date is the later of the two votes. Veto overrides are not counted as passage.
//
//   node scripts/update-votes.mjs [--cache <folder>]
//
// Writes:
//   web/scripts/selected-bills.json               the chosen bills, dates, tallies and official links
//   app/src/main/resources/roll_call_votes.json   Yea/Nay by member, used by the Android and web apps
// A newly chosen bill also needs its plain-language text in FallbackBillsDataset.kt and a new challenge
// letter. `npm test` fails until both are there. See "Update the bills" in web/README.md.
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const BILL_COUNT = 12;
const YEARS_BACK = 2;
const LEGISLATORS = "https://raw.githubusercontent.com/unitedstates/congress-legislators/gh-pages/legislators-current.json";
const here = dirname(fileURLToPath(import.meta.url));
const cacheFlag = process.argv.indexOf("--cache");
const cacheDir = cacheFlag === -1 ? null : resolve(process.argv[cacheFlag + 1]);
if (cacheDir) mkdirSync(cacheDir, { recursive: true });

async function download(url) {
  for (let attempt = 1; ; attempt++) {
    try {
      const res = await fetch(url, { signal: AbortSignal.timeout(30000) });
      if (res.status === 404) return null;
      if (res.ok) return await res.text();
      throw new Error(`HTTP ${res.status}`);
    } catch (error) {
      if (attempt === 3) throw new Error(`${url}: ${error.message}`);
      await new Promise((r) => setTimeout(r, 1000 * attempt));
    }
  }
}

const decode = (s) => s.replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&#39;|&apos;/g, "'").replace(/&amp;/g, "&");
const tag = (xml, name) => {
  const m = new RegExp(`<${name}(?:\\s[^>]*)?>([\\s\\S]*?)</${name}>`).exec(xml);
  return m ? decode(m[1].replace(/<[^>]*>/g, " ")).replace(/\s+/g, " ").trim() : "";
};
const isoDate = (s) => {
  const d = new Date(`${s} UTC`);
  if (Number.isNaN(d.getTime())) throw new Error(`Unparseable date: ${s}`);
  return d.toISOString().slice(0, 10);
};
/** "H R 6644", "H.R. 6644" -> "H.R. 6644". Null for anything that is not a bill. */
const billNumber = (s) => {
  const m = /^(HR|S)(\d+)$/.exec(s.replace(/[ .]/g, "").toUpperCase());
  return m ? `${m[1] === "HR" ? "H.R." : "S."} ${m[2]}` : null;
};
const congressOf = (year) => Math.floor((year - 1789) / 2) + 1;

const HOUSE_PASSAGE = /^On (Passage|Motion to Suspend the Rules and (Pass|Concur)|Motion to Concur|Agreeing to the Conference Report)/i;
// The House can also pass a bill's final text by agreeing to a resolution that names the bill.
const HOUSE_CONCURRENCE = /^Providing for the concurrence by the House in the Senate amendments? to (H\.R\. \d+|S\. \d+)/i;
const passed = (result) => /^(Bill )?(Passed|Agreed to)|Agreed to$/i.test(result);

async function houseVotes(year) {
  const votes = [];
  const load = async (n) => {
    const url = `https://clerk.house.gov/evs/${year}/roll${String(n).padStart(3, "0")}.xml`;
    const file = cacheDir && resolve(cacheDir, `house-${year}-${n}.xml`);
    const xml = file && existsSync(file) ? readFileSync(file, "utf8") : await download(url);
    // Past the last vote of the year the Clerk's site answers with a short error document.
    if (!xml || !xml.includes("<rollcall-vote")) return null;
    if (file && !existsSync(file)) writeFileSync(file, xml);
    return { url, n, xml };
  };
  for (let start = 1; ; start += 6) {
    const batch = await Promise.all([0, 1, 2, 3, 4, 5].map((i) => load(start + i)));
    for (const roll of batch.filter(Boolean)) {
      const question = tag(roll.xml, "vote-question");
      const concurrence = /^On (Motion to Suspend the Rules and Agree|Agreeing to the Resolution)/i.test(question)
        && HOUSE_CONCURRENCE.exec(tag(roll.xml, "vote-desc"));
      const number = concurrence ? concurrence[1] : HOUSE_PASSAGE.test(question) && billNumber(tag(roll.xml, "legis-num"));
      if (!number || !passed(tag(roll.xml, "vote-result"))) continue;
      const totals = tag(roll.xml, "totals-by-vote") && /<totals-by-vote>[\s\S]*?<\/totals-by-vote>/.exec(roll.xml)[0];
      votes.push({
        bill: number, date: isoDate(tag(roll.xml, "action-date").replace(/-/g, " ")), roll: roll.n, url: roll.url,
        yea: Number(tag(totals, "yea-total")), nay: Number(tag(totals, "nay-total")), xml: roll.xml,
      });
    }
    if (batch.every((r) => r === null)) return votes;
  }
}

async function senateVotes(year) {
  const congress = congressOf(year);
  const session = year % 2 === 1 ? 1 : 2;
  const menu = await download(`https://www.senate.gov/legislative/LIS/roll_call_lists/vote_menu_${congress}_${session}.xml`);
  if (!menu || !menu.includes("<vote_summary")) return [];
  return [...menu.matchAll(/<vote>[\s\S]*?<\/vote>/g)].flatMap(([xml]) => {
    const number = billNumber(tag(xml, "issue"));
    const question = tag(xml, "question");
    const passage = /^On (Passage of the Bill|the Conference Report)/i.test(question)
      || (/^On the Motion$/i.test(question) && /^Motion to Concur/i.test(tag(xml, "title")));
    if (!number || !passage || !passed(tag(xml, "result"))) return [];
    const roll = Number(tag(xml, "vote_number"));
    return [{
      bill: number, date: isoDate(`${tag(xml, "vote_date").replace("-", " ")} ${year}`), roll,
      yea: Number(tag(xml, "yeas")), nay: Number(tag(xml, "nays")),
      url: `https://www.senate.gov/legislative/LIS/roll_call_votes/vote${congress}${session}/vote_${congress}_${session}_${String(roll).padStart(5, "0")}.xml`,
    }];
  });
}

const thisYear = new Date().getUTCFullYear();
const latest = { house: new Map(), senate: new Map() };
for (let year = thisYear - YEARS_BACK; year <= thisYear; year++) {
  const [house, senate] = await Promise.all([houseVotes(year), senateVotes(year)]);
  console.log(`${year}: ${house.length} House and ${senate.length} Senate votes that passed a bill`);
  for (const [chamber, votes] of [["house", house], ["senate", senate]]) {
    // Bill numbers start over in each Congress.
    for (const v of votes.sort((a, b) => a.roll - b.roll)) latest[chamber].set(`${congressOf(year)} ${v.bill}`, v);
  }
}

const chosen = [...latest.house.keys()]
  .filter((key) => latest.senate.has(key))
  .map((key) => {
    const house = latest.house.get(key);
    const senate = latest.senate.get(key);
    return { congress: Number(key.split(" ")[0]), billNumber: house.bill, voteDate: house.date > senate.date ? house.date : senate.date, house, senate };
  })
  // The bill number only settles ties, so the order never depends on anything else.
  .sort((a, b) => b.voteDate.localeCompare(a.voteDate) || a.billNumber.localeCompare(b.billNumber, "en", { numeric: true }))
  .slice(0, BILL_COUNT);
if (chosen.length < BILL_COUNT) throw new Error(`Only ${chosen.length} bills match the rule. Nothing was changed.`);

// The Senate publishes its own member IDs. Former senators are not in the list and are left out.
const legislators = JSON.parse(await download(LEGISLATORS));
const bioguideByLis = new Map(legislators.filter((p) => p.id.lis).map((p) => [p.id.lis, p.id.bioguide]));

const letter = (cast) => (/^(Yea|Aye)$/i.test(cast) ? "Y" : /^(Nay|No)$/i.test(cast) ? "N" : null);
const rollCalls = {};
for (const bill of chosen) {
  const positions = {};
  const count = { Y: 0, N: 0 };
  for (const [, id, cast] of bill.house.xml.matchAll(/<legislator name-id="([A-Z]\d{6})"[\s\S]*?<vote>([^<]*)<\/vote>/g)) {
    const p = letter(cast);
    if (p) { positions[id] = p; count[p]++; }
  }
  if (count.Y !== bill.house.yea || count.N !== bill.house.nay) throw new Error(`${bill.billNumber}: House votes don't add up to the official tally`);

  const xml = await download(bill.senate.url);
  Object.assign(count, { Y: 0, N: 0 });
  for (const [member] of xml.matchAll(/<member>[\s\S]*?<\/member>/g)) {
    const p = letter(tag(member, "vote_cast"));
    if (!p) continue;
    count[p]++;
    const id = bioguideByLis.get(tag(member, "lis_member_id"));
    if (id) positions[id] = p;
  }
  if (count.Y !== bill.senate.yea || count.N !== bill.senate.nay) throw new Error(`${bill.billNumber}: Senate votes don't add up to the official tally`);

  bill.id = `${bill.billNumber.replace(/\./g, "").replace(" ", "_").toLowerCase()}_${bill.congress}`;
  rollCalls[bill.id] = Object.fromEntries(Object.entries(positions).sort(([a], [b]) => a.localeCompare(b)));
}

const summary = chosen.map(({ id, billNumber: number, congress, voteDate, house, senate }) => ({
  id, billNumber: number, congress, voteDate,
  house: { roll: house.roll, date: house.date, yea: house.yea, nay: house.nay, url: house.url },
  senate: { roll: senate.roll, date: senate.date, yea: senate.yea, nay: senate.nay, url: senate.url },
}));
writeFileSync(resolve(here, "selected-bills.json"), JSON.stringify(summary, null, 2) + "\n");
writeFileSync(resolve(here, "../../app/src/main/resources/roll_call_votes.json"), JSON.stringify(rollCalls) + "\n");
for (const b of summary) console.log(`${b.voteDate}  ${b.id}  House ${b.house.yea}-${b.house.nay}  Senate ${b.senate.yea}-${b.senate.nay}`);
