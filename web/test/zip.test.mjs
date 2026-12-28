import { test } from "node:test";
import assert from "node:assert/strict";
import { data } from "./helpers.mjs";
import { resolveZip, findStateByZip, delegationFor, cleanZip } from "../lib/core.js";

test("rejects malformed ZIPs", () => {
  for (const z of ["", "123", "abcde", null, undefined, "12a45"]) {
    assert.deepEqual(resolveZip(data, z), { ok: false, reason: "invalid" });
  }
  assert.equal(cleanZip(" 04073-1234"), "04073");
});

test("verified single-district ZIP resolves without asking", () => {
  const r = resolveZip(data, "04073");
  assert.equal(r.ok, true);
  assert.equal(r.state.code, "ME");
  assert.equal(r.primaryDistrict, 1);
  assert.equal(r.needsConfirmation, false);
  assert.equal(r.city, "Sanford");
});

test("verified split ZIP asks the user to pick between its districts", () => {
  const r = resolveZip(data, "78704");
  assert.equal(r.state.code, "TX");
  assert.deepEqual(r.candidates, [21, 37]);
  assert.equal(r.needsConfirmation, true);
  assert.equal(r.isMultiDistrictZip, true);
});

test("Maine county rules", () => {
  assert.deepEqual(resolveZip(data, "04001").candidates, [1]); // York County, not in the table
  assert.deepEqual(resolveZip(data, "04412").candidates, [2]); // Penobscot County
  assert.deepEqual(resolveZip(data, "04350").candidates, [1, 2]); // Kennebec border zone
  assert.equal(resolveZip(data, "04350").needsConfirmation, true);
});

test("at-large states resolve to district 0", () => {
  const r = resolveZip(data, "05401"); // Vermont
  assert.equal(r.state.code, "VT");
  assert.deepEqual(r.candidates, [0]);
  assert.equal(r.needsConfirmation, false);
});

test("unverified ZIP in a multi-district state never guesses", () => {
  const r = resolveZip(data, "94110"); // California, not in the verified table
  assert.equal(r.state.code, "CA");
  assert.equal(r.needsConfirmation, true);
  assert.equal(r.candidates.length, 52);
});

test("DC and territories are reported as unsupported", () => {
  assert.equal(findStateByZip(data, "20001"), null);
  assert.deepEqual(resolveZip(data, "20001"), { ok: false, reason: "unsupported" });
  assert.deepEqual(resolveZip(data, "00901"), { ok: false, reason: "unsupported" });
});

test("delegation has two senators and the House member unless the seat is vacant", () => {
  const d = delegationFor(data, "ME", 1);
  assert.equal(d.senators.length, 2);
  assert.equal(d.house?.id, "P000597");
  assert.equal(d.members.length, 3);
  // A vacant seat has no member: only the senators are left.
  const withVacancy = { ...data, members: data.members.filter((m) => m.id !== "P000597") };
  const missing = delegationFor(withVacancy, "ME", 1);
  assert.equal(missing.house, null);
  assert.equal(missing.members.length, 2);
});
