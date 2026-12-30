# Releasing Offline Models

Every push to `main` is tested, built, signed and released to Play **internal testing**. Until the secrets below are set
it only tests and builds. Pull requests never release. Production: Actions → Run workflow → tick **production**.

## Setup, once per app

- [ ] Play Console app `org.navgurukul.models` in the NavGurukul developer account
- [ ] Upload key, kept outside the repo. The first bundle is uploaded by hand
- [ ] The app's own service account, with access to this app only: "Release apps to testing tracks"
- [ ] GitHub secrets: `PLAY_SERVICE_ACCOUNT`, `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`,
      `UPLOAD_KEY_PASSWORD`, and `FIREBASE_TEST_LAB` (the shared Test Lab key for the real-phone check before production)
- [ ] Privacy policy published on the web
- [ ] Play forms: content rating, target audience, Data safety, ads (none), advertising ID (no)
- [ ] Listing text and pictures (`listing.md`)
