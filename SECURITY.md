# Security Policy

## Reporting a Vulnerability

If you discover a security issue in RepReceipts—such as a Firestore rules bypass, unsafe URL handling, authentication flaw, or credential leak—please report it responsibly rather than opening a public issue:

- Use GitHub **Private Vulnerability Reporting** at [https://github.com/wheelereli94-blip/rep-receipts/security/advisories/new](https://github.com/wheelereli94-blip/rep-receipts/security/advisories/new), or contact the repository maintainers directly.
- Please include steps to reproduce, affected files or Firestore paths, and any proof-of-concept details.

We aim to acknowledge reports within 48 hours and release a fix promptly.

## Built-In Safeguards

- **No Hardcoded Secrets:** API keys are injected via `.env` / BuildConfig (never committed). `.env` and signing keystores are excluded in `.gitignore`, and `app/google-services.json.example` documents safe setup for forks.
- **Zero-Trust Firestore Security Rules:** All community collections enforce authentication, strict field allowlists, server-timestamp verification, atomic membership/RSVP counter sync, owner-only mutations, and immutable abuse reports.
- **Transport & Link Safety:** Cleartext HTTP is disabled via Android `network_security_config.xml`. User-submitted URLs are restricted to public `https://` destinations and checked before saving or launching intents.
- **Community Safety Controls:** Signed-in users can report groups, events, or posts, hide content immediately, delete their own posts/groups, and cancel events they created.
- **Least-Privilege Android Permissions:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, and optional foreground runtime permissions (`ACCESS_COARSE_LOCATION` when tapping Locate Me, and `POST_NOTIFICATIONS` when enabling local event reminders) are declared.
