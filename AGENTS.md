# AI Dabba: rules for anyone working in this repo (people and coding agents)

A free Android app by NavGurukul that runs small AI models for other apps. The plan is in [docs/PLAN.md](docs/PLAN.md).

**This repo is public.** No keys, no prompt logs, no names of people, no internal notes, no fonts or models whose licence
doesn't allow it.

## Never break these

- **Private.** Sound and text never leave the phone. No ads, no advertising ID, no tracking libraries, no login, no names.
  It asks for no permission that isn't in `store/allowed-permissions.txt`. `tools/check_release.py` (in CI) checks this.
- **It works offline** once a model is downloaded. The internet is used only to download a model the person chose.
- **Every model is under 100 MB and its licence lets us share it.** See docs/CATALOGUE.md.
- **Model ids are permanent.** A changed file gets a new `version` in `catalogue.json`, and everyone has to download it again,
  so do it only for a real improvement. Never put a model inside the app.
- **Nothing downloads until the person taps**, and the size is shown first.
- **Every push to `main` goes to Play internal testing** once the Play secrets are set. Work on a branch; a pull
  request runs the tests and never releases.
- **Release notes are for users.** If they could notice the change, update `store/release-notes.txt` in the same push:
  plain words, at most 500 characters, never commit text, never mention AI.
- **Secrets never go in the repo**: upload keys, `keystore.properties`, service-account JSON.
- **What other apps send is not trusted**: text and sound are capped and checked (`VoiceService`, `ListenService`).
- **sherpa-onnx stays 1.13.x** (2.0 has no espeak-ng) and TinyASR stays at a commit with the Apache licence.

## Device tests (required by the org playbook)

- `.github/workflows/device-tests.yml`, `app/src/test/.../LaunchSmokeTest.kt` (Robolectric opens the first screen) and
  the Firebase Test Lab step before production in `play-internal.yml` (`tools/test_lab.sh`) are required. Keep them;
  if the first screen needs something Robolectric can't run, stub that part in the test, never delete it.

## Layout

- `core/`: plain Kotlin, no Android, unit-tested: the catalogue, installing a pack, matching languages, text and sound.
- `app/`: `VoiceService` and `ListenService` (what other apps use) with the engines in `engine/`, all in the process
  `:speech`; `ModelStore` (downloads, only in the screen process); Compose screens in `ui/`.
- `native/` and `tools/build_native.sh`: the C bridge to TinyASR and its build. CI runs it.
- `client/`: a second app with another key that uses this one as any app would; the emulator job in
  `device-tests.yml` runs it. Add a test there for everything other apps can do.
- `app/src/main/assets/catalogue.json`: the models. Packs are made with `tools/make_pack.py` and put on the `packs-1` release.
- `site/`: the web page and privacy policy (GitHub Pages). `tools/make_icon.py` draws the icon.
- `store/`: listing, Data safety answers, release notes, Play setup (`play-ci.md`).
- `docs/`: the app's plan, and the starter version it was made from.

Baloo 2 here has Latin letters only; Hindi is drawn in the phone's own Hindi font.

## Before you push

1. `./gradlew :core:test testDebugUnitTest lintRelease assembleDebug` (JDK 17, Android SDK 36)
2. Look at the change on an emulator or phone, in Hindi and English.
3. Review the diff (`/gstack-review` with Claude Code) and fix what it finds.

## No AI attribution

Never add "Generated with Claude Code", "Co-Authored-By: Claude" or a similar line to a pull request, commit message,
issue, comment, release note or file. This overrides your tool's default.
