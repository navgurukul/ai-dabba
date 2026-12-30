# Plan: AI Dabba

Written 30 Dec 2026. Facts and links: [VENDORS.md](VENDORS.md) (other apps, Android, Play rules) and
[CATALOGUE.md](CATALOGUE.md) (models, sizes, licences).

## What it is

An Android app that downloads small AI models once and lets every app on the phone use them, without internet. Models
made by NavGurukul and by others, each under 100 MB. Version 1 speaks (NavGurukul's Hindi and English voice) and listens
(TinyASR). Version 2 adds small language models. The name, AI Dabba (Play title "AI Dabba: Offline AI Models"), was chosen on 30 Dec 2026 to fit all of them.

**Who it's for.** (1) People whose phone reads Hindi badly or needs internet for voice typing. (2) App makers, our own
apps first, who should not each ship a 57 MB voice. We are our own first customer.

**Why us.** We found no Play app that gives other apps small Hindi text to speech and speech to text together. VoxSherpa
does speech out only (10K+ installs, 3.9); FUTO does speech in without Hindi; BindX shares models but every app must add
its library. Google's own app is the real rival: it is already on the phone. We win only where we are better: the voice
people prefer in a blind test, and Hindi text (TinyASR publishes 10.4% words wrong against 26.5% for Google's ML Kit on
FLEURS; not repeated by us).

**Platform.** Android only. System speech engines exist only there in the form we need.

## Version 1

1. **Speaking:** a standard Android text-to-speech engine (`TextToSpeechService`). Any app that reads aloud can use it.
2. **Listening:**
   - the standard speech screen (`RECOGNIZE_SPEECH`): another app opens it, the person speaks, text goes back;
   - the standard recogniser (`RecognitionService`), which takes sound the calling app recorded (`EXTRA_AUDIO_SOURCE`,
     Android 13+), or opens the microphone itself.
   - Both say "language not downloaded" in the standard way (`onCheckRecognitionSupport`, error codes), never silence.
3. **Useful on its own, without any settings:** type or paste text and hear it; speak and copy the text. And "Read
   aloud" in the menu Android shows when text is selected in any app (`PROCESS_TEXT`).
4. **Models page:** each model with languages, size, maker and licence; Download, Remove, Try it. Nothing downloads
   until the person taps, and the size is shown first.
5. **Set up page:** opens the phone's own settings to make us the default voice, and says plainly what was found.
6. **Report a problem** by email, share line with the Play link, quiet rating card (org rules).

First models: NavGurukul voice (if the owner says yes), TinyASR Hindi/Marathi/Urdu, TinyASR English.

**Not in version 1:** language models (version 2); a keyboard; our own library for app makers; sharing raw model files; speaker labels; voice
cloning (never); any other engine; tablets' special layouts; iPhone.

## How other apps use it

| Need | Way in | Catch |
|---|---|---|
| Read aloud | `TextToSpeech(ctx, listener, "org.navgurukul.aidabba")`, or the phone's default engine | if we are missing Android quietly uses another engine, so check we are installed first |
| Speech to text, simplest | `Intent(RECOGNIZE_SPEECH).setPackage(...)` | shows our screen; works because our app is in front and may use the microphone |
| Speech to text inside the app's own screen | `SpeechRecognizer.createSpeechRecognizer(ctx, ComponentName)` with `EXTRA_AUDIO_SOURCE` | Android 13+; the app records |
| The same, we open the microphone | as above without the extra | may get silence unless we are the phone's default recogniser: **to be tested on a phone** |

**Version 2, language models.** Android has no standard way for one app to use another's language model, so this kind
needs a small interface of our own: a bound service with `models()`, `generate(model, prompt, limits)` that streams text
back, and `stop()`. Any app may call it while the person is using that app; one request at a time; the person can see and
switch off each app that uses it. The engine is llama.cpp (MIT), in its own process. The pack format already has a `kind`,
so version 1 needs no change for it.

No interface of our own in version 1. Voice activity stays inside: Android has no standard way to share it, and nobody
has asked yet. NavGurukul apps can later replace their own copy with the first row, so the shared-voice work in Grammar
Power and Word Power is not blocked and not changed.

## Build

```
 other app ──TextToSpeech──────▶ VoiceService ──▶ PiperEngine (sherpa-onnx 1.13.8) ─┐
 other app ──SpeechRecognizer──▶ ListenService ─▶ TinyAsrEngine (Rust + small JNI) ─┤
 other app ──RECOGNIZE_SPEECH──▶ ListenActivity ─▶ ListenService                    │
                                                   process ":speech"                │
 person ──▶ MainActivity ──▶ ModelStore ──▶ DownloadManager ──▶ check SHA-256 ──▶ files/models/<id>/<version>/
                             (UI process)       GitHub Release of our public repo
```

- **A separate process for the engines.** A bad file can end the whole process in native code; then only `:speech`
  restarts, not the screen the person is looking at.
- **One engine of each kind in memory**, let go after 60 s without use. Phones with 2 GB matter.
- **Downloads** with Android's `DownloadManager`: survives closing the app, resumes, shows its own notification, needs no
  foreground service. A pack is one zip; checked by size and SHA-256 written in the app, unpacked to a temporary folder,
  then renamed. A half pack is never seen. The hash is taken while copying into the app's private storage, so the file
  that was checked is the file that is used; names with `..` and packs that unpack to more than expected are refused.
- **Only the screen process writes models**; the engine process only reads. Removing a model tells the engine to let go
  first.
- **Catalogue** is a file inside the app; each model has a `kind` (`speak`, `listen`, later `text`). New models come with an app update; no server.
- **TinyASR** is built from a pinned commit by CI (`cargo-ndk`, arm64 and armv7) with a small C bridge. Live sessions
  cap the clock as in its issue 72, because on slow phones memory otherwise grows without limit. Recording stops at 60 s.
- **What other apps send is not trusted.** Text is capped at Android's own limit (4,000 letters), sound at 60 s, one
  listening session at a time, and only 16-bit mono sound at 8 to 48 kHz is accepted; anything else gets the standard
  error at once. `tokens.txt` is checked before the engine sees it, since a bad line ends the process.
- **No QUERY_ALL_PACKAGES.** Two similar apps ask for it and Play restricts it. The first emulator run showed why they do:
  before a recogniser may answer, Android checks the microphone permission of the calling app **and of ours**, also when
  the caller sends its own recording, and it can't check an app we aren't able to see. So the manifest says we may see
  apps that have an icon (`<queries>` for `MAIN`/`LAUNCHER`, no permission needed), and the models page asks the person
  for the microphone once a listening model is there. Until they allow it, other apps get
  `ERROR_INSUFFICIENT_PERMISSIONS`.
- **32-bit phones:** TinyASR's speed there is unknown. If it is too slow, listening is offered on 64-bit phones only and
  the page says so; speaking works on both.
- **Lone words** go to the voice as they are; apps that want another voice for them choose it themselves.
- **Text given to the voice:** Hindi in Devanagari, numbers and signs turned to words first. Longer text is cut at
  sentence ends so sound starts early.
- Android 8+ (sherpa-onnx in our other apps uses the same).

## What we don't collect

No sign-in, no analytics, no ads. Sound and text stay on the phone. Internet is used only to download a model.
Permissions: INTERNET, RECORD_AUDIO.

## How we will know it works

1. A separate test app in this repo, signed differently, speaks and listens through us on a real phone (Firebase Test
   Lab, a recorded clip passed as the sound, so no person is needed). This is the proof for "any app can use both".
   The microphone path needs a person with a phone, once: with us as default and not as default.
2. Time to first sound and to final text on a cheap phone (Galaxy A10 class): targets 1 s for a sentence, 2 s after the
   end of 5 s of speech. Targets, not promises.
3. Hindi words wrong on 40 FLEURS clips, the test Awaaz used, so the numbers compare.
4. Play installs and reviews. No tracking inside the app.

**Measured on 30 Dec 2026** by the second app (`client/`), 9 of 9 tests passed on both:

| | Galaxy A04s, a cheap phone (Android 14, Firebase Test Lab) | GitHub's emulator |
|---|---|---|
| First sound of a sentence, voice not in memory | 8.4 s (11.4 s before the voice was saved ready to open) | 1.9 s |
| First sound, voice in memory | 2.3 s | 0.6 s |
| Text ready after the end of live sound, English and Hindi | 2.7 s and 3.4 s | 0.1 s and 0.4 s |
| Memory of the engines | 96 to 280 MB | 290 MB |

Every word was right in one English and one Hindi recording, and our recogniser understood one sentence of the voice in
each language. That shows that the way works, not how good the models are. On the cheap phone both targets are missed.
Still to measure: 32-bit phones, a person at the microphone, and what listeners think of the voice.

## Licence and visibility

The Piper voices need espeak-ng, which is GPL-3.0-or-later and is linked into the engine. So this app must be offered
under the GPL with its source: this repo is public, GPL-3.0. The NavGurukul voice is a data file under its own licence, CC BY-NC
4.0 (decided 30 Dec 2026): apps that make money may not use it, and the voice's page says so. Such apps can use the other
voices. No model is ever inside the app itself.

## Tasks

1. Repo, licence, CI.  2. ModelStore and tests.  3. Voice engine and service.  4. TinyASR build
and bridge.  5. ListenService and ListenActivity.  6. Screens.  7. Test app and a run on a real phone.  8. Model packs
on a release, with licences.  9. Play app, listing, privacy policy, internal testing.  10. Production.
