# Releasing AI Dabba

Every push to `main` is tested, built, signed and released to Play **internal testing**. Until the secrets below are set
it only tests and builds. Pull requests never release. Production: Actions → Run workflow → tick **production**.

## Setup, once per app

- [x] Play Console app `org.navgurukul.aidabba` in the NavGurukul developer account (app id 4974448779585105218, default
      language en-IN, made 1 Jan 2027; Play's automatic protection left on)
- [x] Upload key, kept outside the repo
- [x] The service account our apps share for releases, given access to this app: drafts (needed until the first
      review), testing tracks, production and store presence
- [x] GitHub secret `PLAY_SERVICE_ACCOUNT`, set last: from then on every push to `main` releases
- [x] The other GitHub secrets: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_ALIAS`,
      `UPLOAD_KEY_PASSWORD`, and `FIREBASE_TEST_LAB` (the shared Test Lab key for the real-phone check before production)
- [x] Privacy policy published on the web
- [ ] Play forms: content rating, target audience, Data safety, ads (none), advertising ID (no)
- [x] Listing text and pictures (`listing.md`, `graphics/`, `screenshots/`), sent by `tools/play_listing.py`. New
      pictures: Actions, Device tests, `store_pictures`

Until Play's first review, builds from CI land as drafts: roll each one out by hand in Play Console.
