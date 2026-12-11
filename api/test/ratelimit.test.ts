import { describe, expect, it } from "vitest";
import { RateLimiter } from "../src/ratelimit";

describe("RateLimiter", () => {
  it("allows the limit, blocks after, and resets after the window", () => {
    const rl = new RateLimiter(3, 1000);
    expect([1, 2, 3].map(() => rl.check("a", 0).allowed)).toEqual([true, true, true]);
    const blocked = rl.check("a", 500);
    expect(blocked).toMatchObject({ allowed: false, remaining: 0, resetSeconds: 1 });
    expect(rl.check("b", 500).allowed).toBe(true);
    expect(rl.check("a", 1000).allowed).toBe(true);
  });

  it("bounds memory by sweeping expired keys", () => {
    const rl = new RateLimiter(1, 1000, 2);
    rl.check("a", 0);
    rl.check("b", 0);
    rl.check("c", 2000);
    expect((rl as any).windows.size).toBeLessThanOrEqual(2);
  });
});
