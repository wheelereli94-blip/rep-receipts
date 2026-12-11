# RepReceipts

**Skip the speeches. Check the receipts.**

RepReceipts is an open-source, nonpartisan U.S. civic transparency and local organizing app for Android (Kotlin + Jetpack Compose). Anyone can look up their Congressional delegation, vote blind on real roll-call bills without creating an account, inspect alignment receipts, and coordinate local community action.

## Features

- **Zero-Login Instant Home & District Lookup:** Start voting blind immediately from the home screen, tap **Locate Me** (optional coarse GPS via U.S. Census Geocoder), try 1-tap sample cities, or search any 5-digit ZIP code, full street address, or state to inspect your U.S. Senators, U.S. Representative (with live in-state district offices), City/Town, County, State Senate & House districts, School District, live State Legislators (via Open States), real U.S. Census TIGERweb district map boundaries, and official 50-state `.gov` portals.
- **60-Second Blind Vote:** Vote `Yea`, `Nay`, or `Skip` on real Congressional bills with balanced arguments for/against, category filtering, and `2x` High Priority weighting while sponsors, parties, and representative votes stay hidden.
- **Receipts & Alignment Dashboard:** Weighted alignment rings, Biggest Split spotlight, filterable Bill-by-Bill Audit matrix, interactive state district map, 1080×1080 PNG Scorecard export, and official D.C. & local district office contact scripts.
- **Nonprofit & Action Group Hub + Admin Console (Optional Google Sign-In):** Register nonprofits (501(c)(3)/501(c)(4)) and local coalitions with dedicated organization pages (Feed, Schedule, About, Edit), RSVP to events, set 1-tap local event reminders or zero-permission calendar exports, share invites, report/hide abusive content, and manage organization verifications and moderation in the Admin Console.

## Privacy & Security Architecture

- **Private-by-Default Voting:** All Blind Vote choices and district selections stay strictly local on your device via Jetpack DataStore. We never collect or upload how you vote. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for full details.
- **Ad-Free, Privacy-First Analytics (1-Tap Opt-Out):** Advertising IDs (`AD_ID`) and ad personalization signals are stripped at build time. Aggregate product usage (e.g., screen views, lookup method, milestone counts—never vote stances, street addresses, or exact GPS coordinates) can be turned off anytime in **Privacy & Safety**.
- **Zero-Trust Firestore Rules:** Community Action Hub data, organization verification badges, and Admin Console privileges are enforced by schema-validated rules in `firestore.rules` with automated emulator tests in `firestore.test.js`.
- **HTTPS-Only Transport & Safe URL Validation:** Cleartext HTTP traffic is blocked via `network_security_config.xml`, automatic backups are disabled, and all external links are validated against unsafe schemes and private network addresses.
- **Minimal Permissions:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, and optional foreground runtime permissions (`ACCESS_COARSE_LOCATION` only if you tap **Locate Me**, and `POST_NOTIFICATIONS` only if you enable event reminders) are used.

## For Civic Organizations & Nonprofits

Nonpartisan voter-education groups, local coalitions, and 501(c)(3)/501(c)(4) nonprofits can create an Action Hub page, post town halls and voter drives, and request a **Verified Organization** badge directly inside the app at no cost.

## Getting Started (Contributors)

1. **Clone the repository:**
   ```bash
   git clone https://github.com/wheelereli94-blip/rep-receipts.git
   cd rep-receipts
   ```
2. **Configure environment variables (optional):**
   Copy `.env.example` to `.env` and optionally provide:
   - `OPENSTATES_API_KEY` from [openstates.org](https://openstates.org/accounts/signup/) for live State Senator & State Representative cards.
   - `MAPS_API_KEY` from [Google Cloud Console](https://console.cloud.google.com/) (Maps SDK for Android) for interactive street-level map tiles beneath the U.S. Census district polygons.
   - `CONGRESS_API_KEY` from [api.congress.gov](https://api.congress.gov/sign-up/) for live House roll-call syncing.
   Never commit `.env`.
3. **Configure Firebase (for the Action Hub):**
   - Create a Firebase project with **Firestore** and **Authentication (Google Sign-In)** enabled.
   - Add your Android app (`com.aistudio.repreceipts.kxvqmr`) with your debug/release SHA-1 and SHA-256 fingerprints.
   - Download `google-services.json` to `app/google-services.json` (see `app/google-services.json.example`) and set your Firestore database ID in `app/src/main/res/values/firebase_applet_config.xml`.
   - Deploy security rules: `firebase deploy --only firestore:rules`.
4. **Run tests:**
   ```bash
   # Unit tests
   ./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest

   # Firestore security rules tests (with Firestore Emulator running on 127.0.0.1:8085)
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```

## Disclaimer

RepReceipts is an independent, nonpartisan open-source civic transparency tool and is **not affiliated with any U.S. government agency**.

## License

MIT License — see [LICENSE](LICENSE). Privacy Policy — see [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

