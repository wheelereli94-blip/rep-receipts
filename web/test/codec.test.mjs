import { test } from "node:test";
import assert from "node:assert/strict";
import { data, readRepo } from "./helpers.mjs";
import { BILL_TOKENS, encodeCode, decodeBillIds, buildDeepLink, buildWebLink, buildChallengeShareText } from "../lib/core.js";

const KT = readRepo("app/src/main/java/com/example/util/ChallengeCodeCodec.kt");
const ALL = data.bills.map((b) => b.id);

// The token table and patterns read straight from the Android source.
const ktTokens = Object.fromEntries([...KT.matchAll(/"([a-z0-9_]+)"\s+to\s+'([A-Z])'/g)].map((m) => [m[1], m[2]]));

/** Decoder built only from the Android source's rules, used to check web-made codes. */
function androidDecode(raw) {
  const tokenToBill = Object.fromEntries(Object.entries(ktTokens).map(([id, t]) => [t, id]));
  const s = String(raw).trim();
  let p = "";
  if (/bills=/i.test(s)) p = /bills=([A-Za-z]{1,20})/i.exec(s)?.[1] ?? "";
  else if (/RR-/i.test(s)) p = /RR-([A-Za-z]{1,20})/i.exec(s)?.[1] ?? "";
  else if (/^[A-Za-z]{1,20}$/.test(s)) p = s;
  return [...new Set([...p.toUpperCase()].map((t) => tokenToBill[t]).filter(Boolean))];
}

test("token table matches the Android ChallengeCodeCodec exactly", () => {
  assert.equal(Object.keys(ktTokens).length, 12);
  assert.deepEqual({ ...BILL_TOKENS }, ktTokens);
  assert.ok(KT.includes('"bills=([A-Za-z]{1,20})"'), "Android deep-link pattern changed");
  assert.ok(KT.includes('"RR-([A-Za-z]{1,20})"'), "Android code pattern changed");
  assert.ok(KT.includes('private const val CODE_PREFIX = "RR-"'));
});

test("every bundled bill has a token", () => {
  for (const id of ALL) assert.ok(BILL_TOKENS[id], `missing token for ${id}`);
});

test("codes made on the web decode with the Android rules", () => {
  const picks = [["hr_7521", "hr_9495", "s_2073_kosa"], ALL, ["hr_5376_ira_health"], ["hr_1_energy", "hr_7024", "hr_5378", "hr_7888"]];
  for (const ids of picks) {
    const code = encodeCode(ids, ALL);
    assert.match(code, /^RR-[A-L]+$/);
    assert.deepEqual(androidDecode(code), ids);
    assert.deepEqual(androidDecode(buildDeepLink(ids, ALL)), ids);
    assert.deepEqual(androidDecode(buildWebLink("https://example.org/app/?x=1#y", ids, ALL)), ids);
    assert.deepEqual(androidDecode(buildChallengeShareText(ids, data.bills, "https://example.org/")), ids);
    assert.deepEqual(decodeBillIds(code), ids);
  }
});

test("encode keeps order, drops duplicates and unknown IDs", () => {
  assert.equal(encodeCode(["hr_9495", "hr_7521", "hr_9495", "nope"], ALL), "RR-FA");
});

test("empty input falls back to the first five bills, like the app", () => {
  assert.equal(encodeCode([], ALL), "RR-ABCDE");
  assert.equal(buildDeepLink([], ALL), "repreceipts://challenge?bills=ABCDE");
});

test("decoder accepts every form the Android app accepts", () => {
  assert.deepEqual(decodeBillIds("RR-ABC"), ["hr_7521", "s_2073_kosa", "s_4361_border"]);
  assert.deepEqual(decodeBillIds("rr-abc"), ["hr_7521", "s_2073_kosa", "s_4361_border"]);
  assert.deepEqual(decodeBillIds("abc"), ["hr_7521", "s_2073_kosa", "s_4361_border"]);
  assert.deepEqual(decodeBillIds("repreceipts://challenge?bills=LK"), ["hr_5376_ira_health", "hr_1_energy"]);
  assert.deepEqual(decodeBillIds("Hey! Challenge code: RR-FAF try it"), ["hr_9495", "hr_7521"]);
  assert.deepEqual(decodeBillIds("RR-AZZB"), ["hr_7521", "s_2073_kosa"]);
  for (const bad of ["", "   ", null, undefined, "12345", "bills=123", "RR-", "hello world"]) {
    assert.deepEqual(decodeBillIds(bad), [], String(bad));
  }
});

test("share text never contains votes", () => {
  const text = buildChallengeShareText(["hr_7521", "hr_9495", "s_2073_kosa"], data.bills, "https://example.org/");
  assert.match(text, /Challenge code: RR-AFB/);
  assert.match(text, /https:\/\/example\.org\/\?bills=AFB/);
  assert.doesNotMatch(text, /\b(Yea|Nay)\b/);
});
