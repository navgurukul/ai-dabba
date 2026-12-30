# Offline Models: rules for anyone working in this repo (people and coding agents)

A free Android app by NavGurukul that runs small AI models for other apps. The plan is in [docs/PLAN.md](docs/PLAN.md).

**This repo is public.** No keys, no prompt logs, no names of people, no internal notes, no fonts or models whose licence
doesn't allow it.

## Never break these

- **Private.** Sound and text never leave the phone. No ads, no advertising ID, no tracking libraries, no login, no names.
  It asks for no permission that isn't in `store/allowed-permissions.txt`. `tools/check_release.py` (in CI) checks this.
- **It works offline** once a model is downloaded. The internet is used only to download a model the person chose.
- **Every model is under 100 MB and its licence lets us share it.** See docs/CATALOGUE.md.
- **Ids are permanent.** Saved progress is keyed by content ids. Never rename or reuse one.
- **Every push to `main` goes to Play internal testing** once the Play secrets are set. Work on a branch; a pull
  request runs the tests and never releases.
- **Release notes are for users.** If they could notice the change, update `store/release-notes.txt` in the same push:
  plain words, at most 500 characters, never commit text, never mention AI.
- **Secrets never go in the repo**: upload keys, `keystore.properties`, service-account JSON.
- **Content is ours or public domain.** Never copy questions, stories or pictures from books, sites or other apps.

## Device tests (required by the org playbook)

- `.github/workflows/device-tests.yml`, `app/src/test/.../LaunchSmokeTest.kt` (Robolectric opens the first screen) and
  the Firebase Test Lab step before production in `play-internal.yml` (`tools/test_lab.sh`) are required. Keep them;
  if the first screen needs something Robolectric can't run, stub that part in the test, never delete it.

## Layout

- `core/`: plain Kotlin, no Android, unit-tested: `Csv`, `ContentRepo`, and the app's own logic.
- `app/`: Compose screens (`ui/`, look in `ui/Theme.kt`), `ShareCard` (a picture card for WhatsApp), `Analytics` (off).
- `app/src/main/assets/content/`: the app's CSV files.
- `store/`: listing, privacy policy, Data safety answers, release notes, Play setup (`play-ci.md`).
- `docs/`: the app's plan, and the starter version it was made from.

Baloo 2 here has Latin letters only; Hindi is drawn in the phone's own Hindi font.

## Before you push

1. `./gradlew :core:test testDebugUnitTest lintRelease assembleDebug` (JDK 17, Android SDK 36)
2. Look at the change on an emulator or phone, in Hindi and English.
3. Review the diff (`/gstack-review` with Claude Code) and fix what it finds.
