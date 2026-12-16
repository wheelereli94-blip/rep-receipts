# RepReceipts iPhone app

The iPhone app is the RepReceipts web app (`../web`) packed inside a native shell with Capacitor 9.
All files are bundled in the app: it makes no network requests, has no accounts and collects no data.
Native extras: the iOS share sheet for the scorecard image and challenge text, and a light tap when you vote.

- Bundle ID: `app.by5.repreceipts` (same as the Android build) · Team: `3PY4D762WD` (automatic signing)
- iPhone only, portrait only, iOS 16+ · `ITSAppUsesNonExemptEncryption = false`
- Needs Node 24+ (Capacitor CLI) and Xcode on a Mac.

## Build and upload (Mac)

```sh
cd ios-app
npm install
npm run sync                      # copies ../web into www/ and updates the Xcode project
cd ios/App
xcodebuild -project App.xcodeproj -scheme App -configuration Release \
  -destination 'generic/platform=iOS' -archivePath build/App.xcarchive \
  -allowProvisioningUpdates CURRENT_PROJECT_VERSION=<build number> archive
xcodebuild -exportArchive -archivePath build/App.xcarchive -exportPath build/export \
  -exportOptionsPlist ExportOptions.plist -allowProvisioningUpdates
```

`ExportOptions.plist`: `method` = `app-store-connect`, `destination` = `upload`, `teamID` = `3PY4D762WD`,
`signingStyle` = `automatic`. With `destination` = `upload` the export step sends the build to App Store Connect.
Each upload needs a higher build number.

Changing the web app only? Run `npm run sync` again and upload a new build: the app does not load a website.

## App Store listing (first submission)

| Field | Value |
|---|---|
| Name | RepReceipts (if taken: "RepReceipts: Vote Blind") |
| Subtitle (30) | Vote blind. Check the receipts. |
| Category | News (secondary: Reference) |
| Price | Free |
| Age rating | 4+ (no objectionable content, no user-generated content, no web browsing) |
| Privacy policy URL | https://rep-receipts.eli-4c5.workers.dev/privacy.html |
| Support URL | https://rep-receipts.eli-4c5.workers.dev/privacy.html#contact |
| App Privacy | Data Not Collected |
| Copyright | 2026 BY5 LLC |
| Keywords (100) | congress,vote,voting,representative,senator,bills,politics,civics,election,government,nonpartisan |
| Screenshots | Project files `repreceipts-store/iphone-6.9in/` (1320 x 2868, 5 images) |

Description:

> Skip the speeches. Check the receipts.
>
> RepReceipts shows how your members of Congress really vote, compared with how you would have voted.
>
> 1. Enter your ZIP code to find your U.S. Representative and both Senators.
> 2. Vote Yea or Nay on real bills that Congress voted on, without seeing anyone's vote first.
> 3. Reveal your receipts: how each of your members voted on every bill, their match score with you, and the biggest split.
>
> Share your scorecard image or challenge a friend to vote on the same bills.
>
> PRIVATE BY DESIGN. No account, no ads, no tracking. Your ZIP and your votes stay on your phone and are never sent anywhere.
>
> NONPARTISAN. Every bill shows what supporters and critics say, with links to the official roll call on clerk.house.gov, senate.gov and congress.gov.
>
> RepReceipts is independent and is not affiliated with any government agency.

Review notes for Apple:

> RepReceipts works fully offline from data bundled in the app; no sign-in is needed. Try ZIP 10001, vote on 3 or more
> bills, then tap "Reveal my receipts". The share buttons use the native iOS share sheet. Vote data is public roll-call
> data from clerk.house.gov and senate.gov. The app is independent and not affiliated with any government.
