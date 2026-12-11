/**
 * Best-effort fixed-window rate limiter kept in the memory of one Worker isolate.
 * Cloudflare runs many isolates, so the effective limit can be higher than configured and
 * resets whenever an isolate is recycled. It is a courtesy limit, not a guarantee.
 * IPs are held only in memory for the current window and are never logged or stored.
 */
export interface RateResult {
  allowed: boolean;
  limit: number;
  remaining: number;
  resetSeconds: number;
}

export class RateLimiter {
  private windows = new Map<string, { start: number; count: number }>();

  constructor(
    private readonly limit = 60,
    private readonly windowMs = 60_000,
    private readonly maxKeys = 10_000
  ) {}

  check(key: string, now = Date.now()): RateResult {
    let w = this.windows.get(key);
    if (!w || now - w.start >= this.windowMs) {
      if (!w && this.windows.size >= this.maxKeys) this.sweep(now);
      w = { start: now, count: 0 };
      this.windows.set(key, w);
    }
    w.count++;
    const resetSeconds = Math.max(1, Math.ceil((w.start + this.windowMs - now) / 1000));
    return {
      allowed: w.count <= this.limit,
      limit: this.limit,
      remaining: Math.max(0, this.limit - w.count),
      resetSeconds,
    };
  }

  private sweep(now: number) {
    for (const [k, w] of this.windows) if (now - w.start >= this.windowMs) this.windows.delete(k);
    if (this.windows.size >= this.maxKeys) this.windows.clear();
  }

  reset() {
    this.windows.clear();
  }
}
