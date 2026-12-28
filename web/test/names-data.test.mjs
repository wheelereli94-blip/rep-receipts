import { test } from "node:test";
import assert from "node:assert/strict";
import { data, readRepo } from "./helpers.mjs";
import { extractLastName, extractInitials, shortTitleName, districtTag, wrapText } from "../lib/core.js";

test("short names follow the Android MemberNameFormatter", () => {
  assert.equal(extractLastName("Chris Van Hollen"), "Van Hollen");
  assert.equal(extractLastName("Catherine Cortez Masto"), "Cortez Masto");
  assert.equal(extractLastName("Danny K. Davis"), "Davis");
  assert.equal(extractLastName("Robert Menendez Jr."), "Menendez");
  assert.equal(extractLastName("Lisa Blunt Rochester"), "Blunt Rochester");
  assert.equal(extractLastName("Madonna"), "Madonna");
  assert.equal(extractInitials("Alexandria Ocasio-Cortez"), "AO");
  assert.equal(extractInitials(""), "US");
  assert.equal(shortTitleName({ name: "Chellie Pingree", chamber: "house" }), "Rep. Pingree");
  assert.equal(shortTitleName({ name: "Angus King", lastName: "King", chamber: "senate" }), "Sen. King");
});

test("district tags", () => {
  assert.equal(districtTag("ME", 1), "ME-01");
  assert.equal(districtTag("VT", 0), "VT-AL");
  assert.equal(districtTag("TX", 37), "TX-37");
});

test("text wrap respects width and line limits", () => {
  const measure = (t) => t.length;
  assert.deepEqual(wrapText("one two three four", 9, measure), ["one two", "three", "four"]);
  const cut = wrapText("one two three four", 9, measure, 2);
  assert.equal(cut.length, 2);
  assert.ok(cut[1].endsWith("…"));
});

test("bundled data is complete and consistent", () => {
  assert.equal(data.bills.length, 12);
  assert.equal(data.states.length, 50);
  for (const st of data.states) {
    const senators = data.members.filter((m) => m.chamber === "senate" && m.state === st.code);
    assert.equal(senators.length, 2, `${st.code} senators`);
  }
  const seats = data.members.filter((m) => m.chamber === "house").map((m) => `${m.state}-${m.district}`);
  assert.equal(new Set(seats).size, seats.length, "one member per House seat");
  assert.ok(seats.length >= 420 && seats.length <= 435, `${seats.length} House members`);
  assert.match(data.rosterAsOf, /^\d{4}-\d{2}-\d{2}$/);
  for (const b of data.bills) {
    assert.ok(b.title && b.summary && b.billNumber && /^\d{4}-\d{2}-\d{2}$/.test(b.voteDate), b.id);
    assert.ok(b.houseRollCallUrl || b.senateRollCallUrl, `${b.id} has no official roll call`);
    for (const pos of Object.values(data.votes[b.id])) assert.ok(pos === "Y" || pos === "N");
  }
  const json = JSON.stringify(data);
  assert.doesNotMatch(json, /\(202\)/, "phone numbers must not be bundled");
  assert.doesNotMatch(json, /Democrat|Republican|DEMOCRAT|REPUBLICAN/, "party labels must not be bundled");
});

test("bills are exactly the ones the selection rule picked, with the official tallies", () => {
  const picked = JSON.parse(readRepo("web/scripts/selected-bills.json"));
  assert.deepEqual(data.bills.map((b) => b.id), picked.map((b) => b.id), "run scripts/update-votes.mjs, then update FallbackBillsDataset.kt");
  for (const [i, b] of data.bills.entries()) {
    const { house, senate, voteDate, congress } = picked[i];
    assert.equal(b.voteDate, voteDate, b.id);
    assert.equal(b.officialTally, `House ${house.yea}–${house.nay} · Senate ${senate.yea}–${senate.nay}`, b.id);
    assert.equal(b.congressSession, `${congress}th Congress · House Roll #${house.roll} · Senate Vote #${senate.roll}`, b.id);
    assert.equal(b.houseRollCallUrl, house.url, b.id);
    assert.equal(b.senateRollCallUrl, senate.url, b.id);
  }
  for (let i = 1; i < picked.length; i++) assert.ok(picked[i - 1].voteDate >= picked[i].voteDate, "newest first");
});

test("the text shown before voting names no party and no sitting member", () => {
  for (const b of data.bills) {
    const text = [b.title, b.summary, b.supporters, b.critics].join(" ");
    assert.doesNotMatch(text, /democrat|republican|\bgop\b|liberal|conservative|president trump|biden/i, b.id);
    for (const m of data.members) assert.ok(!text.includes(m.name), `${b.id} names ${m.name}`);
  }
});
