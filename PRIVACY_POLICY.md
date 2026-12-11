# RepReceipts Privacy Policy

**Last Updated:** December 3, 2026

RepReceipts is an independent, nonpartisan open-source civic transparency and local community organizing app hosted at [https://github.com/wheelereli94-blip/rep-receipts](https://github.com/wheelereli94-blip/rep-receipts). **RepReceipts is not affiliated with, endorsed by, or representing any local, state, or federal government entity.**

---

## 1. Information That Stays Strictly On Your Device (Zero-Login Features)

You do **not** need an account to look up your district, inspect Congressional representatives, or complete a Blind Vote audit.

- **ZIP Code, Street Address & Optional Coarse Location Lookups:** Saved locally on your device using Android Jetpack DataStore so your district stays remembered between sessions. When you perform a lookup—or explicitly tap **Locate Me** (optional foreground approximate location)—your ZIP, address, or approximate coordinates are sent directly over encrypted HTTPS to the public U.S. Census Bureau Geocoder (and Zippopotam.us for 5-digit ZIP coordinates) strictly to identify your Congressional, state legislative, county, municipal, and school districts. RepReceipts never tracks background location and never stores your address or coordinates on our servers.
- **Blind Vote Choices & Alignment Scores:** Stored exclusively on your device. You can export your personal audit summary or permanently clear all local votes at any time from **Privacy & Safety** inside the app.
- **Event Reminders:** Event reminder preferences are stored locally on your device. If you opt in to local notifications, Android schedules a reminder on your device without sending notification tokens to any external push server.

---

## 2. Optional Google Sign-In & Community Action Hub Data

Signing in with Google is **optional** and is only required if you choose to participate in the **Community Action Hub** (joining or registering nonprofits/action groups, RSVPing to events, or posting updates).

When you sign in with Google via Android Credential Manager and Firebase Authentication, we store only the data required to run the Action Hub in Google Cloud Firestore:

- **Account Identity:** Your Firebase User ID (`uid`), display name, and email address (used for attribution on groups/events/posts you create and for verified Admin Console access).
- **Community Content You Publish:** Organization profiles (name, mission, city, state, district, optional website, optional contact email, optional EIN, meeting cadence), scheduled events, RSVPs, group memberships, and community updates.
- **Safety & Moderation Records:** Content reports you submit (target type, target ID, reason, optional details, and status) and your private list of hidden items (`hidden_items`), which is strictly isolated to your account.

---

## 3. Public Government & Civic Data Sources

RepReceipts displays publicly available civic information from:

- **U.S. Census Bureau Geocoder & TIGERweb District Boundaries:** `https://geocoding.geo.census.gov` and `https://tigerweb.geo.census.gov`
- **United States Congress Legislators Open Dataset:** `https://unitedstates.github.io/congress-legislators/`
- **Official U.S. Senate LIS & Congress.gov API (optional):** `https://www.senate.gov` and `https://api.congress.gov`
- **Open States API (optional, for live state legislators):** `https://v3.openstates.org`
- **Official 50-State Government Portals:** Official `.gov` and `.us` state legislature, governor, and election websites linked directly from the app.

---

## 4. Data Sharing, Advertising & Privacy-First Analytics

- **No Ads or Data Brokers:** RepReceipts does not display third-party ads, include ad SDKs, collect Android Advertising IDs (`AD_ID` is explicitly removed), or sell or rent user data.
- **Privacy-First Product Analytics (Opt-Out Available):** RepReceipts uses Firebase Analytics strictly for aggregate product reliability and feature usage (such as screen views, lookup method, ballot completion milestones, and Receipts reveals). We **never** log how you vote (`Yea`/`Nay`), your street address, or your GPS coordinates, and all ad-personalization signals are disabled. You can disable analytics anytime in one tap inside **Privacy & Safety → Anonymous usage analytics**.
- **No Hidden Tracking:** RepReceipts does not track your background location or access your contacts, SMS, call logs, or photo gallery.
- **Calendar Export:** "Add to Calendar" opens your device's native calendar app via a zero-permission Android Intent; RepReceipts never reads your personal calendar.

---

## 5. Your Controls & Data Deletion

- **Clear Local Votes:** Open the shield icon (**Privacy & Safety**) in the top bar and tap **Clear Local Votes** to wipe your on-device voting history immediately.
- **Delete Community Content:** Organizers and authors can delete their own organizations, cancel their own events, delete their own posts, leave groups, or cancel RSVPs directly inside the app.
- **Sign Out & Account Deletion:** You can sign out of Google Sign-In at any time in the Action Hub. To request complete removal of your Firebase Auth account or any residual community records, open a request via [https://github.com/wheelereli94-blip/rep-receipts/issues](https://github.com/wheelereli94-blip/rep-receipts/issues) or [Private Vulnerability Reporting](https://github.com/wheelereli94-blip/rep-receipts/security/advisories/new).

---

## 6. Children's Privacy

RepReceipts is intended for general civic audiences and is not directed to children under 13. We do not knowingly collect personal information from children under 13.

---

## 7. Security

All network connections enforce HTTPS (cleartext HTTP traffic is disabled), automatic Android cloud backups are disabled (`allowBackup="false"`), external links are validated against unsafe schemes, and Firestore data is protected by schema-validated, zero-trust security rules.

---

## 8. Changes to This Policy

We may update this Privacy Policy as features evolve. Material updates will be reflected in the **Last Updated** date above and inside the in-app **Privacy & Safety** sheet.
