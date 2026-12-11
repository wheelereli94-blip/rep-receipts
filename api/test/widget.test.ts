import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { beforeEach, describe, expect, it } from "vitest";
import worker from "../src/index";
import { limiter } from "./helpers";

const src = readFileSync(resolve(__dirname, "../widget/embed.js"), "utf8");

// Tiny DOM stand-in, just enough to run embed.js offline.
class Node {
  children: Node[] = [];
  attrs: Record<string, string> = {};
  text = "";
  constructor(public tag: string) {}
  set textContent(v: string) { this.text = v; this.children = []; }
  get textContent(): string { return this.text + this.children.map((c) => c.textContent).join(" "); }
  setAttribute(k: string, v: string) { this.attrs[k] = String(v); }
  getAttribute(k: string) { return this.attrs[k] ?? null; }
  appendChild(c: Node) { this.children.push(c); return c; }
  attachShadow() { const r = new Node("#shadow"); (this as any).shadow = r; return r; }
  find(pred: (n: Node) => boolean): Node[] {
    return [...(pred(this) ? [this] : []), ...this.children.flatMap((c) => c.find(pred))];
  }
}

async function runWidget(member: string) {
  const host = new Node("div");
  host.setAttribute("data-repreceipts-member", member);
  const requested: string[] = [];
  const g: any = {
    document: {
      currentScript: { src: "https://api.test/embed.js" },
      readyState: "complete",
      createElement: (t: string) => new Node(t),
      querySelectorAll: () => [host],
      addEventListener() {},
    },
    location: { href: "https://example.org/page" },
    window: {},
    fetch: (url: string, init: RequestInit) => {
      requested.push(url);
      expect(init.credentials).toBe("omit");
      return worker.fetch(new Request(url, { headers: { "CF-Connecting-IP": "192.0.2.50" } }));
    },
  };
  new Function("document", "location", "window", "fetch", "URL", src)(g.document, g.location, g.window, g.fetch, URL);
  await new Promise((r) => setTimeout(r, 50));
  return { host, shadow: (host as any).shadow as Node, requested };
}

beforeEach(() => limiter.reset());

describe("embed.js", () => {
  it("is small and free of cookies, storage and party color coding", () => {
    expect(Buffer.byteLength(src)).toBeLessThan(15 * 1024);
    expect(src).not.toMatch(/document\.cookie|localStorage|sessionStorage|indexedDB/);
    expect(src).not.toMatch(/democrat|republican|party/i);
    expect(src).toContain("https://by5.app/?utm_source=repreceipts&utm_medium=embed&utm_campaign=widget");
  });

  it("renders an accessible card of a member's recent votes from the API", async () => {
    const { shadow, requested } = await runWidget("k000377");
    expect(requested).toEqual(["https://api.test/v1/members/K000377/votes?limit=5"]);
    const card = shadow.find((n) => n.tag === "section")[0];
    expect(card.getAttribute("aria-busy")).toBe("false");
    expect(card.getAttribute("aria-label")).toBe("Recent votes by Mark Kelly");
    expect(shadow.find((n) => n.tag === "li")).toHaveLength(5);
    const badges = shadow.find((n) => n.tag === "span" && (n.attrs.class ?? "").startsWith("p "));
    for (const b of badges) expect(b.getAttribute("aria-label")).toMatch(/^Voted: (Yea|Nay|No recorded vote)$/);
    const links = shadow.find((n) => n.tag === "a").map((a) => a.attrs.href);
    expect(links).toContain("https://by5.app/?utm_source=repreceipts&utm_medium=embed&utm_campaign=widget");
    expect(links.every((h) => h.startsWith("https://"))).toBe(true);
  });

  it("shows a friendly message for a bad ID without calling the API", async () => {
    const { shadow, requested } = await runWidget("nope");
    expect(requested).toEqual([]);
    expect(shadow.textContent).toMatch(/valid bioguide ID/);
  });
});
