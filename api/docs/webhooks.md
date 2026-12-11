# Webhooks (planned, not built)

> **Status: design only.** Nothing in this document is implemented or deployed yet. The free
> API today is pull-only (`GET /v1/...`). This is the plan for push notifications.

## Event: `vote.recorded`

Sent when a new official roll call lands (House Clerk or Senate) for a bill RepReceipts tracks.

```json
{
  "id": "evt_01J...",
  "type": "vote.recorded",
  "createdAt": "2027-01-15T18:04:11Z",
  "data": {
    "bill": { "id": "hr_7521", "billNumber": "H.R. 7521", "title": "...", "congressGovUrl": "https://www.congress.gov/..." },
    "chamber": "house",
    "rollCall": { "number": 86, "date": "2024-03-13", "url": "https://clerk.house.gov/evs/2024/roll086.xml" },
    "result": "Passed",
    "counts": { "yea": 352, "nay": 65, "notVoting": 15 },
    "votesUrl": "https://YOUR-API-HOST/v1/bills/hr_7521/votes"
  },
  "sources": [
    { "name": "Office of the Clerk, U.S. House of Representatives", "url": "https://clerk.house.gov" },
    { "name": "United States Senate", "url": "https://www.senate.gov" },
    { "name": "Congress.gov (Library of Congress)", "url": "https://www.congress.gov" }
  ]
}
```

The payload carries the tally and a link, not every member's vote, to keep it small. Receivers
fetch `votesUrl` for the full list. Public government data only; no user data, ever.

## Subscription model

- Subscriptions need the planned free API key (`X-API-Key`), so a subscription has an owner who can
  manage it and so abuse can be shut off.
- `POST /v1/webhooks` with `{ "url": "https://...", "events": ["vote.recorded"], "filter": { "billIds": ["hr_7521"], "chamber": "house", "bioguideIds": ["K000377"] } }`.
  All filters are optional; `bioguideIds` means "roll calls where any of these members voted".
- The response returns the subscription `id` and a signing `secret`, shown once.
- `GET /v1/webhooks`, `GET /v1/webhooks/{id}`, `DELETE /v1/webhooks/{id}`, and
  `POST /v1/webhooks/{id}/rotate-secret`.
- `POST /v1/webhooks/{id}/test` sends a sample `vote.recorded` event marked `"test": true`.
- Target URLs must be `https://` on a public host. Private, loopback and link-local addresses are
  refused, at subscribe time and again at delivery time (DNS can change).
- Free tier: up to 5 subscriptions per key.

## Delivery and signing

- `POST` to the target with `Content-Type: application/json` and headers:
  - `RepReceipts-Event-Id: evt_...` (stable across retries; use it to de-duplicate)
  - `RepReceipts-Event-Type: vote.recorded`
  - `RepReceipts-Timestamp: <unix seconds>`
  - `RepReceipts-Signature: v1=<hex HMAC-SHA256>`
- Signature = `HMAC_SHA256(secret, "<timestamp>.<raw request body>")`, hex encoded.
- Receivers should compare in constant time and reject timestamps more than 5 minutes old.
- During secret rotation both the old and new secret sign for 24 hours
  (`RepReceipts-Signature: v1=<new>,v1=<old>`).

Example check (Node):

```js
import { createHmac, timingSafeEqual } from "node:crypto";
function verify(secret, timestamp, rawBody, header) {
  if (Math.abs(Date.now() / 1000 - Number(timestamp)) > 300) return false;
  const expected = createHmac("sha256", secret).update(`${timestamp}.${rawBody}`).digest("hex");
  return header.split(",").some((part) => {
    const sig = part.trim().replace(/^v1=/, "");
    return sig.length === expected.length && timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
  });
}
```

## Retries

- Any `2xx` within 10 seconds counts as delivered. Anything else, or a timeout, is retried.
- Backoff schedule: 1 min, 5 min, 30 min, 2 h, 6 h, 12 h, 24 h (7 retries, about 45 hours total), with jitter.
- `410 Gone` disables the subscription right away.
- After 3 days of continuous failures the subscription is disabled; the key owner can re-enable it.
- Delivery is at-least-once and not ordered. Use `RepReceipts-Event-Id` to de-duplicate.

## How it would be built (for later)

- A scheduled Worker (Cron Trigger) polls the official House Clerk and Senate roll-call lists,
  matches new roll calls to tracked bills, and enqueues events.
- Cloudflare Queues for delivery with the retry schedule above; D1 or KV for subscriptions
  (secrets stored hashed for lookup plus encrypted for signing).
- Everything above fits the Cloudflare free tier at low volume; check current limits before building.
