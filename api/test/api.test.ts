import { beforeEach, describe, expect, it } from "vitest";
import data from "../src/generated/data.json";
import { get, limiter } from "./helpers";

const SOURCE_URLS = ["https://clerk.house.gov", "https://www.senate.gov", "https://www.congress.gov"];

beforeEach(() => limiter.reset());

function expectEnvelope(body: any) {
  expect(body.sources.map((s: any) => s.url)).toEqual(SOURCE_URLS);
  expect(body.disclaimer).toMatch(/Not affiliated with/);
}

describe("bills", () => {
  it("lists all tracked bills newest first, with CORS, cache and attribution", async () => {
    const { res, body } = await get("/v1/bills");
    expect(res.status).toBe(200);
    expect(res.headers.get("Access-Control-Allow-Origin")).toBe("*");
    expect(res.headers.get("Cache-Control")).toBe("public, max-age=3600, s-maxage=86400");
    expect(res.headers.get("X-RateLimit-Limit")).toBe("60");
    expectEnvelope(body);
    expect(body.data).toHaveLength(12);
    expect(body.pagination).toEqual({ total: 12, limit: 50, offset: 0 });
    const dates = body.data.map((b: any) => b.voteDate);
    expect([...dates].sort().reverse()).toEqual(dates);
  });

  it("searches and filters", async () => {
    expect((await get("/v1/bills?q=faa")).body.data.map((b: any) => b.id)).toEqual(["hr_3935_faa"]);
    expect((await get("/v1/bills?q=HR%207521")).body.data.map((b: any) => b.id)).toEqual(["hr_7521"]);
    const senate = (await get("/v1/bills?chamber=senate")).body.data;
    expect(senate.every((b: any) => b.chambers.includes("senate"))).toBe(true);
    expect((await get("/v1/bills?category=defense")).body.data).toHaveLength(2);
    expect((await get("/v1/bills?congress=117")).body.data.map((b: any) => b.id)).toEqual(["hr_5376_ira_health"]);
    expect((await get("/v1/bills?limit=2&offset=1")).body.data).toHaveLength(2);
  });

  it("rejects bad parameters with 400", async () => {
    for (const q of ["category=nope", "limit=0", "limit=abc", "chamber=both", "congress=x"]) {
      const { res, body } = await get(`/v1/bills?${q}`);
      expect(res.status, q).toBe(400);
      expectEnvelope(body);
    }
  });

  it("gets one bill with official links", async () => {
    const { res, body } = await get("/v1/bills/hr_7521");
    expect(res.status).toBe(200);
    expect(body.data.billNumber).toBe("H.R. 7521");
    expect(body.data.houseRollCallUrl).toMatch(/^https:\/\/clerk\.house\.gov\//);
    expect(body.data.senateRollCallUrl).toMatch(/^https:\/\/www\.senate\.gov\//);
    expect(body.data.congressGovUrl).toBe("https://www.congress.gov/bill/118th-congress/house-bill/7521");
  });

  it("404s unknown bills", async () => {
    const { res, body } = await get("/v1/bills/hr_0");
    expect(res.status).toBe(404);
    expect(body.error.code).toBe("not_found");
    expectEnvelope(body);
  });

  it("returns bill votes matching the bundled dataset", async () => {
    const { body } = await get("/v1/bills/s_2073_kosa/votes");
    const raw = Object.values((data as any).votes.s_2073_kosa);
    expect(body.data.counts).toEqual({ yea: raw.filter((v) => v === "YEA").length, nay: raw.filter((v) => v === "NAY").length });
    expect(body.data.counts).toEqual({ yea: 91, nay: 3 });
    expect(body.data.votes).toHaveLength(94);
    const nays = (await get("/v1/bills/s_2073_kosa/votes?position=NAY")).body.data.votes;
    expect(nays).toHaveLength(3);
    const maine = (await get("/v1/bills/s_2073_kosa/votes?state=me")).body.data.votes;
    expect(maine.every((v: any) => v.member.state === "ME")).toBe(true);
  });
});

describe("members", () => {
  it("finds a district's representative plus the state's senators", async () => {
    const { body } = await get("/v1/members?state=NY&district=14");
    const ids = body.data.map((m: any) => `${m.chamber}:${m.state}:${m.district}`);
    expect(ids.filter((x: string) => x.startsWith("senate:NY"))).toHaveLength(2);
    expect(ids).toContain("house:NY:14");
    expect(body.data.every((m: any) => m.chamber === "senate" || m.district === 14)).toBe(true);
  });

  it("supports at-large and chamber filters", async () => {
    const vt = (await get("/v1/members?state=VT&district=AL&chamber=house")).body.data;
    expect(vt).toHaveLength(1);
    expect(vt[0].district).toBe(0);
    const senators = (await get("/v1/members?chamber=senate&limit=100")).body;
    expect(senators.pagination.total).toBe(100);
  });

  it("validates member params", async () => {
    expect((await get("/v1/members?district=3")).res.status).toBe(400);
    expect((await get("/v1/members?state=Maine")).res.status).toBe(400);
    expect((await get("/v1/members/notanid")).res.status).toBe(400);
  });

  it("gets a roster member and a roll-call-only member", async () => {
    const kelly = (await get("/v1/members/K000377")).body.data;
    expect(kelly).toMatchObject({ bioguideId: "K000377", chamber: "senate", state: "AZ", inRoster: true });
    expect(kelly.bioguideUrl).toBe("https://bioguide.congress.gov/search/bio/K000377");

    const rosterIds = new Set((data as any).members.map((m: any) => m.bioguideId));
    const voteOnly = Object.keys((data as any).votes.hr_1_energy).find((id) => !rosterIds.has(id))!;
    const m = (await get(`/v1/members/${voteOnly}`)).body.data;
    expect(m).toMatchObject({ bioguideId: voteOnly, inRoster: false, name: null });

    expect((await get("/v1/members/Z999999")).res.status).toBe(404);
  });

  it("returns a member's votes newest first with roll-call links", async () => {
    const { body } = await get("/v1/members/K000377/votes");
    expect(body.data.member.bioguideId).toBe("K000377");
    expect(body.data.votes).toHaveLength(12);
    for (const v of body.data.votes) {
      expect(["YEA", "NAY", "NO_RECORDED_VOTE"]).toContain(v.position);
      expect(v.position).toBe((data as any).votes[v.bill.id]?.K000377 ?? "NO_RECORDED_VOTE");
    }
    const kosa = body.data.votes.find((v: any) => v.bill.id === "s_2073_kosa");
    expect(kosa.rollCallUrl).toMatch(/senate\.gov/);
    const recorded = (await get("/v1/members/K000377/votes?recordedOnly=true&limit=3")).body.data.votes;
    expect(recorded.length).toBeLessThanOrEqual(3);
    expect(recorded.every((v: any) => v.position !== "NO_RECORDED_VOTE")).toBe(true);
  });
});

describe("districts", () => {
  it("parses ST-NN, ST-N and ST-AL", async () => {
    const a = (await get("/v1/districts/NY-14")).body.data;
    expect(a.label).toBe("NY-14");
    expect(a.representative.district).toBe(14);
    expect(a.senators).toHaveLength(2);
    expect((await get("/v1/districts/ny-014")).res.status).toBe(400);
    const vt = (await get("/v1/districts/VT-AL")).body.data;
    expect(vt.label).toBe("VT-AL");
    expect(vt.representative.state).toBe("VT");
  });

  it("explains when a district's representative is not in the bundled roster", async () => {
    const d = (await get("/v1/districts/ME-02")).body.data;
    if (d.representative === null) expect(d.note).toMatch(/bundled roster/);
    expect(d.senators).toHaveLength(2);
  });
});

describe("platform behavior", () => {
  it("answers CORS preflight", async () => {
    const { res } = await get("/v1/bills", undefined, { method: "OPTIONS" });
    expect(res.status).toBe(204);
    expect(res.headers.get("Access-Control-Allow-Methods")).toContain("GET");
  });

  it("is read-only", async () => {
    const { res } = await get("/v1/bills", undefined, { method: "POST" });
    expect(res.status).toBe(405);
  });

  it("serves index, openapi, llms.txt and 404s", async () => {
    const idx = await get("/");
    expect(idx.body.endpoints.mcp).toBe("https://api.test/mcp");
    const spec = await get("/openapi.yaml");
    expect(spec.body).toMatch(/^openapi: 3\.1\.0/);
    expect(spec.res.headers.get("Content-Type")).toContain("yaml");
    expect((await get("/llms.txt")).body).toMatch(/RepReceipts Public API/);
    expect((await get("/v1/nope")).res.status).toBe(404);
    expect((await get("/nope")).res.status).toBe(404);
  });

  it("rate limits at 60 requests per minute per IP with 429 + Retry-After", async () => {
    const ip = "198.51.100.7";
    for (let i = 0; i < 60; i++) expect((await get("/v1/bills/hr_7521", ip)).res.status).toBe(200);
    const blocked = await get("/v1/bills/hr_7521", ip);
    expect(blocked.res.status).toBe(429);
    expect(Number(blocked.res.headers.get("Retry-After"))).toBeGreaterThan(0);
    expect(blocked.res.headers.get("X-RateLimit-Remaining")).toBe("0");
    expect(blocked.body.error.code).toBe("rate_limited");
    expect(blocked.res.headers.get("Access-Control-Allow-Origin")).toBe("*");
    expect((await get("/v1/bills/hr_7521", "198.51.100.8")).res.status).toBe(200);
  });
});

describe("privacy", () => {
  it("contains no user data, phone numbers or emails", async () => {
    const blob = JSON.stringify(data);
    expect(blob).not.toMatch(/\(\d{3}\) \d{3}-\d{4}/);
    expect(blob).not.toMatch(/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[a-z]{2,}/);
    expect(Object.keys(data).sort()).toEqual(["bills", "generatedFrom", "memberRoster", "members", "votes"]);
    for (const m of (data as any).members) {
      expect(Object.keys(m).sort()).toEqual(["bioguideId", "chamber", "district", "name", "officialUrl", "party", "photoUrl", "state"]);
    }
  });
});
