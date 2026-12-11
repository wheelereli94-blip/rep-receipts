import worker, { limiter } from "../src/index";

let n = 0;
export function nextIp() {
  n++;
  return `203.0.113.${n % 250}`;
}

export async function get(path: string, ip = nextIp(), init: RequestInit = {}) {
  const res = await worker.fetch(new Request(`https://api.test${path}`, { headers: { "CF-Connecting-IP": ip }, ...init }));
  const ct = res.headers.get("Content-Type") ?? "";
  const body = ct.includes("json") ? await res.json() : await res.text();
  return { res, body: body as any };
}

export async function mcp(payload: unknown, headers: Record<string, string> = {}, ip = nextIp()) {
  const res = await worker.fetch(
    new Request("https://api.test/mcp", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json, text/event-stream", "CF-Connecting-IP": ip, ...headers },
      body: typeof payload === "string" ? payload : JSON.stringify(payload),
    })
  );
  const raw = await res.text();
  return { res, body: raw ? JSON.parse(raw) : null };
}

export { limiter };
