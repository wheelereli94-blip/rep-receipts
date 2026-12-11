import { beforeEach, describe, expect, it } from "vitest";
import worker from "../src/index";
import { limiter, mcp } from "./helpers";

beforeEach(() => limiter.reset());

const call = (name: string, args: unknown, id = 1) => mcp({ jsonrpc: "2.0", id, method: "tools/call", params: { name, arguments: args } });

describe("MCP over Streamable HTTP", () => {
  it("initializes and negotiates the protocol version", async () => {
    const { res, body } = await mcp({
      jsonrpc: "2.0",
      id: 1,
      method: "initialize",
      params: { protocolVersion: "2025-06-18", capabilities: {}, clientInfo: { name: "test", version: "1" } },
    });
    expect(res.status).toBe(200);
    expect(res.headers.get("Content-Type")).toBe("application/json");
    expect(res.headers.get("Access-Control-Allow-Origin")).toBe("*");
    expect(body.result.protocolVersion).toBe("2025-06-18");
    expect(body.result.capabilities.tools).toBeDefined();
    expect(body.result.serverInfo.name).toBe("repreceipts");

    const unknown = await mcp({ jsonrpc: "2.0", id: 2, method: "initialize", params: { protocolVersion: "1999-01-01" } });
    expect(unknown.body.result.protocolVersion).toBe("2025-11-25");
  });

  it("accepts notifications with 202 and no body", async () => {
    const { res, body } = await mcp({ jsonrpc: "2.0", method: "notifications/initialized" });
    expect(res.status).toBe(202);
    expect(body).toBeNull();
  });

  it("lists four read-only tools", async () => {
    const { body } = await mcp({ jsonrpc: "2.0", id: 1, method: "tools/list" });
    const tools = body.result.tools;
    expect(tools.map((t: any) => t.name)).toEqual(["search_bills", "get_bill_votes", "find_my_members", "get_member_votes"]);
    for (const t of tools) {
      expect(t.inputSchema.type).toBe("object");
      expect(t.annotations.readOnlyHint).toBe(true);
      expect(t.annotations.destructiveHint).toBe(false);
    }
  });

  it("search_bills", async () => {
    const { body } = await call("search_bills", { query: "FAA" });
    expect(body.result.isError).toBe(false);
    expect(body.result.structuredContent.bills[0].id).toBe("hr_3935_faa");
    expect(body.result.structuredContent.sources).toHaveLength(3);
    expect(JSON.parse(body.result.content[0].text).total).toBe(1);
  });

  it("get_bill_votes", async () => {
    const { body } = await call("get_bill_votes", { bill_id: "s_2073_kosa", position: "NAY" });
    const out = body.result.structuredContent;
    expect(out.countsInDataset).toEqual({ yea: 91, nay: 3 });
    expect(out.votes).toHaveLength(3);
    expect(out.votes.every((v: any) => v.position === "NAY")).toBe(true);
  });

  it("find_my_members", async () => {
    const district = (await call("find_my_members", { state: "ny", district: 14 })).body.result.structuredContent;
    expect(district.label).toBe("NY-14");
    expect(district.senators).toHaveLength(2);
    const state = (await call("find_my_members", { state: "AZ" })).body.result.structuredContent;
    expect(state.members.length).toBeGreaterThanOrEqual(2);
  });

  it("get_member_votes", async () => {
    const out = (await call("get_member_votes", { bioguide_id: "K000377", limit: 5 })).body.result.structuredContent;
    expect(out.member.name).toBe("Mark Kelly");
    expect(out.votes).toHaveLength(5);
  });

  it("returns tool errors as isError results", async () => {
    for (const [name, args] of [
      ["get_bill_votes", {}],
      ["get_bill_votes", { bill_id: "nope" }],
      ["get_member_votes", { bioguide_id: "bad" }],
      ["find_my_members", { state: "ME", district: 99 }],
      ["search_bills", { category: "sports" }],
    ] as const) {
      const { body } = await call(name, args);
      expect(body.result.isError, `${name} ${JSON.stringify(args)}`).toBe(true);
    }
  });

  it("returns JSON-RPC errors for protocol problems", async () => {
    expect((await call("delete_everything", {})).body.error.code).toBe(-32602);
    expect((await mcp({ jsonrpc: "2.0", id: 9, method: "resources/list" })).body.error.code).toBe(-32601);
    const parse = await mcp("{not json");
    expect(parse.res.status).toBe(400);
    expect(parse.body.error.code).toBe(-32700);
    expect((await mcp({ id: 1, method: "ping" })).body.error.code).toBe(-32600);
    expect((await mcp({ jsonrpc: "2.0", id: 3, method: "ping" })).body.result).toEqual({});
  });

  it("handles batches", async () => {
    const { body } = await mcp([
      { jsonrpc: "2.0", id: 1, method: "ping" },
      { jsonrpc: "2.0", method: "notifications/initialized" },
      { jsonrpc: "2.0", id: 2, method: "tools/list" },
    ]);
    expect(body.map((r: any) => r.id)).toEqual([1, 2]);
  });

  it("rejects unsupported protocol version headers and GET", async () => {
    const bad = await mcp({ jsonrpc: "2.0", id: 1, method: "ping" }, { "MCP-Protocol-Version": "2000-01-01" });
    expect(bad.res.status).toBe(400);
    const res = await worker.fetch(new Request("https://api.test/mcp", { headers: { "CF-Connecting-IP": "192.0.2.1" } }));
    expect(res.status).toBe(405);
  });
});
