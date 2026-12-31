# Releasing AI Dabba

Every push to `main` is tested, built, signed and released to Play **internal testing**. Until the secrets below are set
it only tests and builds. Pull requests never release. Production: Actions → Run workflow → tick **production**.

## Setup, once per app

- [ ] Play Console app `org.navgurukul.aidabba` in the NavGurukul developer account
- [x] Upload key, kept outside the repo
- [ ] The service account our apps share for releases, given access to this app
- [ ] GitHub secret `PLAY_SERVICE_ACCOUNT`, set last: from then on every push to `main` releases
- [x] The other GitHub secrets: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`,
      `UPLOAD_KEY_PASSWORD`, and `FIREBASE_TEST_LAB` (the shared Test Lab key for the real-phone check before production)
- [x] Privacy policy published on the web
- [ ] Play forms: content rating, target audience, Data safety, ads (none), advertising ID (no)
- [ ] Listing text and pictures (`listing.md`, `graphics/`, `screenshots/`), sent by `tools/play_listing.py`. New
      pictures: Actions, Device tests, `store_pictures`
