# Building the Rep Receipts Android app

GitHub builds the app for you every time code is pushed. This page explains how to
get the app file, how to set up signing for the Play Store (one time), and how to
put the app on Google Play.

The builds made here use the package name **app.by5.repreceipts**.
(AI Studio still uses its own package name; nothing changes there.)

---

## 1. Get the test app (debug APK)

1. Open the repo on GitHub and click the **Actions** tab.
2. Click the newest **Android build** run with a green check mark.
3. Scroll down to **Artifacts** and click **rep-receipts-debug-apk**. A zip downloads.
4. Unzip it. Inside is `app-debug.apk`.
5. Copy it to an Android phone and open it to install (you may need to allow
   "install unknown apps" for your file app).

Notes:
- The debug app is for testing only. It cannot go on the Play Store.
- Each build is signed with a new throwaway test key, so you may need to uninstall
  the old debug app before installing a newer one.
- Test results are in the **unit-test-reports** artifact on the same page.

---

## 2. One-time: make your upload key (on your own computer)

The Play Store needs every release to be signed with your **upload key**. You make
it once, on your own computer, and keep it safe.

Rules:
- Make it on your own computer only.
- Save the key file **and** both passwords in your password manager.
- Never email it, never put it in a chat, and never commit it to GitHub.
- If you lose it, Google can reset it (because of Play App Signing, below), but it
  takes time.

Steps:

1. Install Java (for example, Temurin 17 from adoptium.net) if you don't have it.
   `keytool` comes with Java.
2. Open a terminal (Mac/Linux) or Command Prompt (Windows) in a private folder.
3. Run:

   ```
   keytool -genkeypair -v -keystore upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```

4. It asks for a **keystore password** (this is `STORE_PASSWORD`), your name and
   organization, and then a **key password** (this is `KEY_PASSWORD`; press Enter
   to reuse the same password).
5. You now have `upload-key.jks`. Save it and both passwords in your password manager.

The alias must stay **upload** — the app's build file expects that name.

---

## 3. One-time: add the key to GitHub as secrets

GitHub needs the key as text. Turn the file into base64 text:

- **Mac:** `base64 -i upload-key.jks | pbcopy` (the text is now copied)
- **Linux:** `base64 -w 0 upload-key.jks` (copy the output)
- **Windows (PowerShell):**
  `[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload-key.jks")) | Set-Clipboard`

Then in GitHub:

1. Open the repo > **Settings** > **Secrets and variables** > **Actions**.
2. Click **New repository secret** and add these three, one at a time:

   | Name | Value |
   |---|---|
   | `UPLOAD_KEYSTORE_BASE64` | the base64 text you just copied |
   | `STORE_PASSWORD` | your keystore password |
   | `KEY_PASSWORD` | your key password |

3. Close the terminal and clear your clipboard (copy something else).

GitHub keeps secrets hidden; they never show up in build logs.

---

## 4. Build the signed release (AAB + APK)

Pick either way:

- **Button:** **Actions** tab > **Android build** (left side) > **Run workflow**.
  You can type a version name like `1.0.1`, or leave it empty.
- **Tag:** push a tag that starts with `v`, for example:

  ```
  git tag v1.0.0
  git push origin v1.0.0
  ```

  The version name becomes `1.0.0`.

When the run finishes, its **Artifacts** section has:
- **rep-receipts-release-aab** — the file you upload to Google Play
- **rep-receipts-release-apk** — a signed APK you can install directly

The version code is the run number, so it always goes up (Play requires that).

If the three secrets are missing, the release job just skips with a note.

Publishing a **GitHub Release** (a downloadable APK on the repo's Releases page) is a
separate step that this workflow does not do. You can choose to do it yourself from
the repo's **Releases** page, attaching the release APK.

---

## 5. Put the app on Google Play

1. Go to the **Google Play Console** (play.google.com/console) and sign in with your
   developer account.
2. Click **Create app**. Fill in the name (Rep Receipts), language, app or game,
   free or paid, and accept the declarations.
3. When asked about app signing, keep **Play App Signing** turned on (enroll). Google
   then holds the final signing key; your upload key only proves uploads come from you.
4. Go to **Testing > Internal testing** > **Create new release**.
5. Upload the `.aab` file from the **rep-receipts-release-aab** artifact (unzip it first).
6. Add yourself (and any testers) to the internal testers list, then roll out.
7. Finish the required Play Console sections (store listing, privacy policy link,
   content rating, data safety) before moving to closed/open testing or production.

---

## 6. Make Google Sign-In work (Firebase)

Google Sign-In only works if (a) the build has the real Firebase config file and
(b) Firebase knows the app's signing fingerprints.

**(a) The Firebase config file.** The repo does not contain `google-services.json`.
Until you add it as a secret, GitHub builds use a placeholder (all zeros), so the app
opens but Firebase, the community features and Google Sign-In will not work.
Once the Android app below is registered in Firebase:

1. In Firebase **Project settings** > **Your apps** > the **app.by5.repreceipts** app,
   click **Download google-services.json**.
2. Open the file in a text editor and copy all of it.
3. In GitHub: **Settings** > **Secrets and variables** > **Actions** >
   **New repository secret**, name `GOOGLE_SERVICES_JSON`, paste the text, save.

**(b) The fingerprints.**

1. In Play Console, open your app > **Test and release** > **App integrity**
   (older menus: **Setup > App integrity**) > **App signing**.
2. Copy the **SHA-1** and **SHA-256** under **App signing key certificate**.
   Also copy the ones under **Upload key certificate** (useful for testing signed APKs
   from GitHub).
3. Go to the **Firebase console** > your project > gear icon > **Project settings**.
4. Under **Your apps**, add an **Android app** with package name
   **app.by5.repreceipts** (if it isn't there yet).
5. In that app, click **Add fingerprint** and paste each SHA-1 and SHA-256.
6. Make sure **Google** is turned on under **Authentication > Sign-in method**.

The debug APK from step 1 uses a throwaway key, so Google Sign-In will not work in
it unless you add that build's fingerprint too. Use the Play internal testing build
to test sign-in.
