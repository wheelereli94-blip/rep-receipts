import { test } from "node:test";
import assert from "node:assert/strict";
import { calculateForRep, overallMatchPercent, biggestOverallMismatch, positionFor, substantiveVoteCount, MIN_VOTES_FOR_REVEAL } from "../lib/core.js";

// A tiny fixture so the expected numbers are obvious.
const fx = {
  votes: {
    b1: { M1: "Y", M2: "N" },
    b2: { M1: "N", M2: "N" },
    b3: { M1: "Y" },
    b4: { M1: "Y", M2: "Y" },
  },
};
const bills = ["b1", "b2", "b3", "b4"].map((id) => ({ id, billNumber: id.toUpperCase(), title: id }));
const M1 = { id: "M1", name: "Alex Example", chamber: "senate", state: "ME" };
const M2 = { id: "M2", name: "Sam Sample Jr.", chamber: "house", state: "ME", district: 1 };

test("positions map Y/N and treat anything else as no recorded vote", () => {
  assert.equal(positionFor(fx, "b1", "M1"), "YEA");
  assert.equal(positionFor(fx, "b1", "M2"), "NAY");
  assert.equal(positionFor(fx, "b3", "M2"), "NO_RECORDED_VOTE");
  assert.equal(positionFor(fx, "nope", "M1"), "NO_RECORDED_VOTE");
});

test("plain agreement percentage, skips ignored", () => {
  const votes = { b1: { choice: "YEA" }, b2: { choice: "YEA" }, b3: { choice: "SKIP" }, b4: { choice: "YEA" } };
  const r = calculateForRep(fx, M1, bills, votes);
  assert.equal(r.matched, 2);
  assert.equal(r.mismatched, 1);
  assert.equal(r.percent, 67);
  assert.equal(r.comparisons.length, 3);
});

test("high priority votes count double", () => {
  const votes = { b1: { choice: "YEA" }, b2: { choice: "YEA", priority: true }, b4: { choice: "YEA" } };
  const r = calculateForRep(fx, M1, bills, votes);
  assert.equal(r.weightedTotal, 4);
  assert.equal(r.weightedMatched, 2);
  assert.equal(r.percent, 50);
  assert.equal(r.biggestMismatch.bill.id, "b2");
});

test("bills with no recorded vote are excluded and counted", () => {
  const votes = { b3: { choice: "NAY" } };
  const r = calculateForRep(fx, M2, bills, votes);
  assert.equal(r.percent, null);
  assert.equal(r.noRecord, 1);
});

test("overall score averages members with a score and rounds", () => {
  assert.equal(overallMatchPercent([{ percent: 67 }, { percent: 50 }, { percent: null }]), 59);
  assert.equal(overallMatchPercent([{ percent: null }]), null);
  assert.equal(overallMatchPercent([]), null);
});

test("biggest split prefers high priority, then the lowest-matching member", () => {
  const votes = { b1: { choice: "NAY" }, b2: { choice: "YEA" }, b4: { choice: "NAY", priority: true } };
  const r1 = calculateForRep(fx, M1, bills, votes);
  const r2 = calculateForRep(fx, M2, bills, votes);
  const spot = biggestOverallMismatch([r1, r2]);
  assert.equal(spot.comparison.bill.id, "b4");
  assert.equal(spot.comparison.isHighPriority, true);

  const plain = { b1: { choice: "NAY" }, b2: { choice: "NAY" } };
  const a = calculateForRep(fx, M1, bills, plain); // 50%
  const b = calculateForRep(fx, M2, bills, plain); // 100%
  assert.equal(biggestOverallMismatch([b, a]).member.id, "M1");
  assert.equal(biggestOverallMismatch([b]), null);
});

test("reveal threshold counts only Yea/Nay", () => {
  const votes = { b1: { choice: "YEA" }, b2: { choice: "SKIP" }, b3: { choice: "NAY" } };
  assert.equal(substantiveVoteCount(votes), 2);
  assert.equal(substantiveVoteCount(votes, ["b1"]), 1);
  assert.equal(MIN_VOTES_FOR_REVEAL, 3);
});
