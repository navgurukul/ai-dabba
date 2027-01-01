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
- [x] Play forms: content rating (all other app types, every answer No), target audience 18+, Data safety (nothing
      collected or shared), ads (none), advertising ID (no). Look at the content rating again when language models arrive:
      it asks about content the app makes or downloads
- [x] Listing text and pictures (`listing.md`, `graphics/`, `screenshots/`), sent by `tools/play_listing.py`. New
      pictures: Actions, Device tests, `store_pictures`

Testers: the list "Ella Team". They join at https://play.google.com/apps/internaltest/4698785760826973193

Version code 1 (0.1.0) went to internal testing from CI on 2 Jan 2027, as a full release. If Play ever takes only a
draft, the run says so: roll it out by hand in Play Console.
