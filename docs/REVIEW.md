# Plan reviews, 30 Dec 2026

Both gstack reviews were applied to `PLAN.md` with scope held. Not run: the outside reviewer and the skills' saved
review log. Nothing here has been built or tested yet.

## Product review

| Finding | Result |
|---|---|
| The pain is "my phone reads Hindi badly", but the plan's answer began with a settings page many people never finish, and some phones hide the recogniser choice | Added: the app is useful alone (type and hear, speak and copy) and "Read aloud" on selected text in any app |
| Google's app is already installed; "offline" alone is no reason to switch | The reason must be quality: blind test of our voice against Google's Hindi voice, and our own word error test, before any claim in the store text |
| "Any model for any app" is wider than anyone has asked for. Android has no standard way in except speech | Version 1 is speech. Small language models follow in version 2 (owner's decision), each with one clear job |
| BindX already offers a library for sharing models, with almost no use | We use Android's standard interfaces; no library of ours |

Twelve months on: every NavGurukul app speaks and listens through this one, in ten Indian languages, and other makers
do too. Version 1 gives the two services and the pack format; more languages are then data, not code.

## Engineering review

| # | Finding | Severity | Result |
|---|---|---|---|
| 1 | Android may give a downloaded, non-default recogniser no microphone | high | Lead with the speech screen and passed-in sound; test the third way on a phone |
| 2 | A native crash ends the process | high | Engines in their own process |
| 3 | Downloaded file could change between check and use | medium | Hash while copying into private storage |
| 4 | Live TinyASR memory grows without limit on slow phones (its issue 72, open) | high | Cap the clock, stop at 60 s, measure on a cheap phone |
| 5 | Two processes writing the same models | medium | One writer |
| 6 | Untrusted sound format or endless pipe from another app | medium | Accept one format family, cap length, read with a timeout |
| 7 | GPL reaches the whole app through espeak-ng | high | Open source: GPL-3.0 |
| 8 | Phones can't download from a private repo's releases | high | This repo is public |
| 9 | TinyASR changed licence on 29 Dec; older commits are GPL | medium | Pin `c2e03f2` or later; keep its LICENSE in each pack |

Other shape considered: one shared process and one service with our own AIDL for everything. Rejected: every app would
need our library, which is what holds BindX back.

### What goes wrong, and what the person sees

| Where | Failure | Handled by | Test | Person sees |
|---|---|---|---|---|
| Download | no internet, no space, file missing | DownloadManager status | unit | plain message and Try again |
| Pack | wrong hash, half file, bad name inside | ModelStore | unit | "Download was damaged", nothing installed |
| Speak | model removed or engine won't load | VoiceService returns the standard error | phone | the calling app's own fallback |
| Speak | process ends in native code | Android restarts the service | phone | that sentence is lost, next one works |
| Listen | no language, no permission, silence, too long | standard error codes | unit and phone | the calling app's message; our screen says it in words |
| Listen | another session running | ERROR_RECOGNIZER_BUSY | phone | as above |

### Tests

- Plain unit tests: catalogue parsing, hash, unzip limits, half installs, language matching (`hi`, `hin`, `hi-IN`),
  sentence cutting, sound conversion, `tokens.txt` check, TinyASR event reading.
- Robolectric: first screen opens; each model state is drawn.
- Real phone, from the separately signed test app: speak a Hindi and an English sentence to a file and check it is not
  silent; pass a recorded clip and check the words; ask for a language that isn't there; bad sound format.
