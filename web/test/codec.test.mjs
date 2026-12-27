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
  const picks = [["s_1353_119", "hr_6500_119", "s_4668_119"], ALL, ["hr_1520_119"], ["s_1071_119", "s_2_119", "hr_7148_119", "hr_5334_119"]];
  for (const ids of picks) {
    const code = encodeCode(ids, ALL);
    assert.match(code, /^RR-[M-X]+$/);
    assert.deepEqual(androidDecode(code), ids);
    assert.deepEqual(androidDecode(buildDeepLink(ids, ALL)), ids);
    assert.deepEqual(androidDecode(buildWebLink("https://example.org/app/?x=1#y", ids, ALL)), ids);
    assert.deepEqual(androidDecode(buildChallengeShareText(ids, data.bills, "https://example.org/")), ids);
    assert.deepEqual(decodeBillIds(code), ids);
  }
});

test("encode keeps order, drops duplicates and unknown IDs", () => {
  assert.equal(encodeCode(["hr_6500_119", "s_1353_119", "hr_6500_119", "nope"], ALL), "RR-SM");
});

test("empty input falls back to the first five bills, like the app", () => {
  assert.equal(encodeCode([], ALL), "RR-MNOPQ");
  assert.equal(buildDeepLink([], ALL), "repreceipts://challenge?bills=MNOPQ");
});

test("decoder accepts every form the Android app accepts", () => {
  assert.deepEqual(decodeBillIds("RR-MNO"), ["s_1353_119", "s_4668_119", "hr_11270_119"]);
  assert.deepEqual(decodeBillIds("rr-mno"), ["s_1353_119", "s_4668_119", "hr_11270_119"]);
  assert.deepEqual(decodeBillIds("mno"), ["s_1353_119", "s_4668_119", "hr_11270_119"]);
  assert.deepEqual(decodeBillIds("repreceipts://challenge?bills=XW"), ["s_1071_119", "hr_6938_119"]);
  assert.deepEqual(decodeBillIds("Hey! Challenge code: RR-SMS try it"), ["hr_6500_119", "s_1353_119"]);
  assert.deepEqual(decodeBillIds("RR-MZZN"), ["s_1353_119", "s_4668_119"]);
  for (const bad of ["", "   ", null, undefined, "12345", "bills=123", "RR-", "hello world", "RR-ABCDEFGHIJKL"]) {
    assert.deepEqual(decodeBillIds(bad), [], String(bad));
  }
});

test("share text never contains votes", () => {
  const text = buildChallengeShareText(["s_1353_119", "hr_6500_119", "s_4668_119"], data.bills, "https://example.org/");
  assert.match(text, /Challenge code: RR-MSN/);
  assert.match(text, /https:\/\/example\.org\/\?bills=MSN/);
  assert.doesNotMatch(text, /\b(Yea|Nay)\b/);
});
