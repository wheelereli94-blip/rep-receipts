# Web page

This folder holds the static landing page for RepReceipts: `index.html` (single file, inline CSS, no JavaScript), `og-image.png` (1200x630 social preview), `robots.txt`, `sitemap.xml` and `llms.txt`.

## How to host

**Option A: GitHub Pages from /docs**

1. In the repository on GitHub, open Settings, then Pages.
2. Under "Build and deployment", pick "Deploy from a branch", choose the branch and the `/docs` folder, and save.
3. The page will be served at `https://<user>.github.io/rep-receipts/`.

**Option B: copy to by5.app/repreceipts**

1. Copy every file in this folder to the `/repreceipts/` path on by5.app.
2. Serve `robots.txt` and `llms.txt` from the site root too (or merge their lines into the root files), because crawlers only read them at the root.

## Before going live

- The canonical URL is `https://by5.app/repreceipts`. If the page is hosted anywhere else, update it in `index.html` (canonical link, `og:url`, `og:image`, `twitter:image`, JSON-LD `url` and `image`), `sitemap.xml`, `robots.txt` and `llms.txt`.
- The Download button points to GitHub Releases. Publish a release with the APK so that page is not empty.
- When the Google Play listing is live, change the Download button to the Play Store link.
