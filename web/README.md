# RepReceipts web app

A static, installable web version (PWA) of RepReceipts' core flow:

1. Enter a ZIP code. The app finds your state, House district and senators from bundled data.
   Split or unverified ZIPs ask you to pick your district, like the Android app.
2. Vote Yea, Nay or Skip on real bills, one at a time, without seeing how anyone voted.
   You can mark a bill as high priority so it counts double.
3. After 3 Yea/Nay votes, reveal your receipts: how your own members voted on each bill,
   their agreement score, and the biggest split.
4. Share a 1080x1080 scorecard image (Web Share or PNG download), copy a text summary,
   or send a friend challenge code that works with the Android app's code format.

Votes are kept in `localStorage` only. There are no accounts, cookies, analytics, trackers or
external requests: the page loads only its own files (enforced by a Content Security Policy).
"Clear my data" in the footer removes everything.

No framework and no runtime dependencies: plain HTML, CSS and JavaScript modules.

## Files

| Path | What it is |
| --- | --- |
| `index.html`, `app.js`, `styles.css` | The app |
| `lib/core.js` | Pure logic: ZIP lookup, scoring, member short names, challenge codec, share text |
| `lib/card.js` | Draws the share card on a canvas |
| `data/data.json` | Generated data (bills, members, votes, states, ZIP table). Do not edit by hand |
| `scripts/build-data.mjs` | Builds `data/data.json` from the Android app's data files in this repo |
| `sw.js`, `manifest.webmanifest`, `icons/` | Offline support and install |
| `privacy.html` | Privacy notice for the web app |
| `test/` | `node --test` tests |

## Run it locally

Any static file server works. From this `web/` folder:

```sh
python3 -m http.server 8080
# then open http://localhost:8080
```

(Opening `index.html` straight from disk won't work, because browsers block module scripts and
`fetch` on `file://` pages.)

## Test

Needs Node 20 or newer. No packages to install.

```sh
npm test
```

The tests cover ZIP lookup (verified ZIPs, split ZIPs, Maine's county rules, at-large states,
unsupported ZIPs), scoring (weights, skips, no-recorded-vote, overall score, biggest split),
the challenge codec (it reads the token table and patterns from the Android
`ChallengeCodeCodec.kt` and checks that codes made on the web decode with the same rules),
member short names, and data integrity (no phone numbers or party labels bundled).

## Rebuild the data

```sh
npm run build:data
```

It reads, from this repo:

- `app/src/main/resources/roll_call_votes.json` (official House Clerk and Senate roll calls)
- `app/src/main/java/com/example/data/FallbackBillsDataset.kt`
- `web/scripts/roster.json` (every sitting senator and House member)
- `app/src/main/java/com/example/data/UsStatesCatalog.kt`
- `app/src/main/java/com/example/data/ZipDistrictResolver.kt`

### Update the members

```sh
npm run update:roster
```

This downloads the current list from the public-domain @unitedstates congress-legislators project,
rewrites `scripts/roster.json` and rebuilds `data/data.json`. Run it after a new Congress is sworn
in (January 3 of odd years) and after special elections. The script stops without changing anything
if the list looks incomplete, which can happen for a few days while the source is updated.

### Update the bills

The app shows the **12 most recent bills that both the House and the Senate passed in a recorded
vote**, newest first. That rule is the only thing that decides which bills appear. Topic, margin, and
how any member or party voted play no part. Nominations, resolutions, procedural votes and bills
passed by voice vote or unanimous consent are left out, because they are not bills or have no
member-by-member record in both chambers. A House resolution counts only when it
passes the final text of a bill.

```sh
npm run update:votes
```

This reads the official House Clerk and Senate roll calls, checks each member list against the
official tally, and rewrites `scripts/selected-bills.json` and the Android `roll_call_votes.json`.
For each newly picked bill, then:

1. Write its title, summary and the case for and against in `FallbackBillsDataset.kt`. Describe what
   the final text does, because the official title can be left over from an unrelated bill. Name no
   party or member, and give both sides similar space.
2. Give it an unused letter in `ChallengeCodeCodec.kt` and `lib/core.js`. Letters A to L belonged to
   the first 12 bills, so reuse those last.
3. Update the bill IDs in the tests that name them, then run `npm run build:data` and `npm test`,
   which fails if the text, order, dates, tallies or letters don't match.

### When a new Congress starts (January 3 of odd years)

Run `npm run update:roster` once the source lists the new members. Until the new Congress passes
bills, the 12 bills stay the same, and new members correctly show "No recorded vote". Run
`npm run update:votes` every month or so after that.

After changing any app file, bump `VERSION` in `sw.js` so returning visitors get the update.

## Hosting it for free (owner's step)

Nothing has been deployed. These steps are for the repo owner to do when ready.

**Cloudflare Pages (simplest):** in the Cloudflare dashboard, create a Pages project connected to
this GitHub repo, choose the branch to publish, leave the build command empty and set the build
output directory to `web`.

**GitHub Pages:** Pages can only publish a branch's root or its `/docs` folder, so either copy
`web/` into the folder you publish, or add a GitHub Actions Pages workflow that uploads `web/` as
the site. Then turn on Pages under the repo's Settings > Pages.

After it's live, change the `og:image` meta tag in `index.html` to the full https address of
`icons/icon-512.png` (social sites need an absolute URL), and add a `<link rel="canonical">`.

## Known gaps

- Vacant House seats have no member, so the app scores only the two senators there.
- Only 12 bills. Members who took office after a vote show "No recorded vote" on it.
- The bill summaries are written by hand from public sources, so read them before each release.
- The verified ZIP table covers about 50 ZIPs plus Maine's county rules. Other ZIPs in
  multi-district states ask the user to pick a district (with a link to house.gov's lookup).
  Washington, D.C. and U.S. territories are not supported.
- Party labels are intentionally not shown anywhere.
- Tested with `node --test` and a scripted DOM run of the full flow. It has not been checked by
  hand in real browsers or with a screen reader yet.
- Sharing an image needs a browser that supports sharing files (most phones). Others download
  the PNG instead.
