# RepReceipts Public API, MCP server and embed

Free, read-only, nonpartisan data on how members of the U.S. Congress voted on the bills the
RepReceipts app tracks. Made by [BY5](https://by5.app/?utm_source=repreceipts&utm_medium=readme&utm_campaign=api).

- **Public government data only:** members of Congress, tracked bills, and official recorded
  roll-call votes. The API has **no user data at all**: no accounts, no community posts, no app
  user's votes.
- **Votes are never guessed.** A member with no recorded Yea/Nay on a bill is `NO_RECORDED_VOTE`.
- **Not affiliated with, endorsed by, or speaking for any government body.**

It runs as one Cloudflare Worker (free tier) with the data bundled at build time:

| Path | What |
| --- | --- |
| `GET /v1/...` | REST API (below), JSON, CORS open |
| `POST /mcp` | Remote MCP server for AI assistants (Streamable HTTP) |
| `GET /embed.js` | Embeddable vote card for any website |
| `GET /demo.html` | Embed demo page |
| `GET /openapi.yaml` | OpenAPI 3.1 spec ([openapi.yaml](openapi.yaml)) |
| `GET /llms.txt` | Plain-text summary for AI crawlers |

`YOUR-API-HOST` below means the Worker's address after the owner deploys it (see **Deploy**).

## Endpoints

| Endpoint | Notes |
| --- | --- |
| `GET /v1/bills` | `q`, `category`, `congress`, `chamber`, `limit` (≤100), `offset`. Newest vote first. |
| `GET /v1/bills/{id}` | e.g. `hr_7521`. Includes official roll-call and congress.gov links. |
| `GET /v1/bills/{id}/votes` | Every recorded Yea/Nay. Filters: `position=YEA\|NAY`, `state=ME`. |
| `GET /v1/members?state=&district=` | With both, returns that district's representative plus the state's senators. `district=0` or `AL` = at-large. `chamber` filter too. |
| `GET /v1/members/{bioguideId}` | e.g. `K000377`. `inRoster: false` means the ID is in the vote data but not in the bundled roster. |
| `GET /v1/members/{bioguideId}/votes` | The member's position on each tracked bill. `limit`, `recordedOnly=true`. |
| `GET /v1/districts/{state}-{district}` | e.g. `ME-01`, `VT-AL`. |

Every JSON response includes `sources` (clerk.house.gov, senate.gov, congress.gov) and a
`disclaimer`. Errors look like `{"error": {"code": "not_found", "message": "..."}, "sources": [...]}`.

```bash
curl "https://YOUR-API-HOST/v1/members?state=AZ"
curl "https://YOUR-API-HOST/v1/members/K000377/votes?limit=3"
```

## Free-tier limits

- No key, no sign-up.
- **60 requests per minute per IP.** Over that you get `429` with `Retry-After`.
  `X-RateLimit-Limit`, `X-RateLimit-Remaining` and `X-RateLimit-Reset` are on every API response.
- The limit is kept in memory per Cloudflare isolate, so it is **best effort**, not exact.
  IPs are only held in memory for the current minute and are never logged or stored.
- Responses are cached (`Cache-Control: public, max-age=3600, s-maxage=86400`).
- **Planned, not built:** an optional free API key (`X-API-Key`) for higher limits, and
  [webhooks](docs/webhooks.md) for new roll calls.

## Use it from AI assistants (MCP)

Remote MCP server URL: `https://YOUR-API-HOST/mcp` (no auth, read-only).

Tools: `search_bills`, `get_bill_votes`, `find_my_members` (state + district),
`get_member_votes` (bioguide ID).

**Claude (web, desktop, mobile):** Settings → Connectors → Add custom connector → name
`RepReceipts`, URL `https://YOUR-API-HOST/mcp`. No OAuth needed.

**Claude Code:**

```bash
claude mcp add --transport http repreceipts https://YOUR-API-HOST/mcp
```

**ChatGPT:** Settings → Apps & Connectors (developer mode may need to be on) → Create →
MCP server URL `https://YOUR-API-HOST/mcp`, authentication: none. Menu names change between
versions; look for "connectors" or "apps".

**Any MCP client config** that takes a remote server:

```json
{ "mcpServers": { "repreceipts": { "type": "http", "url": "https://YOUR-API-HOST/mcp" } } }
```

The server is stateless and answers with plain JSON (no SSE stream; `GET /mcp` returns 405).
Supported protocol versions: 2025-11-25, 2025-06-18, 2025-03-26, 2024-11-05.

## Embed on any website

```html
<div data-repreceipts-member="K000377"></div>
<script src="https://YOUR-API-HOST/embed.js" async></script>
```

Shows a small, accessible card of that member's recent votes on tracked bills, with links to
the official roll calls and a "Powered by RepReceipts · BY5" link. Options on the `div`:
`data-repreceipts-limit="5"` (1–12), `data-repreceipts-api="https://YOUR-API-HOST"` (if you
host `embed.js` yourself), `data-repreceipts-photo="off"`.

Under 15 KB, no dependencies, no cookies, no local storage. Styling is neutral (no party
colors) and follows the reader's light or dark mode. Find bioguide IDs with
`/v1/members?state=ME&district=1`.

## Data sources

- Recorded votes: Office of the Clerk, U.S. House of Representatives (clerk.house.gov) and the
  U.S. Senate (senate.gov) roll-call records, as bundled in the app's
  `app/src/main/resources/roll_call_votes.json`.
- Bill details and links: congress.gov, from the app's `FallbackBillsDataset.kt`.
- Member roster: the app's bundled roster (`FallbackLegislatorsDataset.kt`: all 100 senators and
  70 representatives). Phone numbers are left out. For every current member, download the
  public-domain `legislators-current.json` from the @unitedstates congress-legislators project
  and run `node scripts/build-data.mjs --roster path/to/legislators-current.json`.
- Counts under `counts` / `countsInDataset` are tallies of the bundled Yea/Nay records (both
  chambers together). The official result is in each bill's `officialTally`.

## Develop

```bash
cd api
npm install
npm test          # rebuilds src/generated from the app data, then runs vitest offline
npm run typecheck
npm run dev       # local Worker at http://localhost:8787
```

`src/generated/` is built by `scripts/build-data.mjs`. Commit it after data changes.

## Deploy (owner's step)

Nothing has been deployed. These steps are for the owner, on their own Cloudflare account:

1. `cd api && npm install`
2. `npx wrangler login` (opens the browser to sign in to Cloudflare; free plan is enough)
3. `npm run deploy` → prints the `*.workers.dev` address. Replace `YOUR-API-HOST` in this README,
   `servers` in `openapi.yaml`, and `widget/demo.html` with it.
4. Optional: add a custom domain in `wrangler.toml` (`routes`) and redeploy.

No account ID or secret is stored in this repo; wrangler uses the account you log in with.
