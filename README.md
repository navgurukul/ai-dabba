# AI Dabba

An Android app by NavGurukul that downloads small AI models once and lets any app on the phone use them, without
internet. Free, no ads, no sign-in; sound and text stay on the phone.

**Status, 30 December 2026:** version 1 is being built and is not on Play yet. The plan: [docs/PLAN.md](docs/PLAN.md).

## Use it from your app

Speaking, with Android's own class (first check that `org.navgurukul.aidabba` is installed, or Android quietly uses
another engine):

```kotlin
val tts = TextToSpeech(context, { ready -> }, "org.navgurukul.aidabba")
tts.language = Locale("hi", "IN")   // LANG_MISSING_DATA: open ACTION_INSTALL_TTS_DATA so the person can download it
```

Listening to sound your app recorded (Android 13 or later; 16-bit mono, 8 to 48 kHz, at most 60 seconds):

```kotlin
val listener = ComponentName("org.navgurukul.aidabba", "org.navgurukul.aidabba.ListenService")
SpeechRecognizer.createSpeechRecognizer(context, listener).startListening(
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe)            // the read end of a ParcelFileDescriptor pipe
        .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000))
```

Or let the person speak on our screen: `Intent(RECOGNIZE_SPEECH).setPackage("org.navgurukul.aidabba")`. Your manifest
needs the `<queries>` in [client/src/main/AndroidManifest.xml](client/src/main/AndroidManifest.xml); the tests beside it
show every call. The person must have allowed AI Dabba the microphone once (its models page asks), or you get
`ERROR_INSUFFICIENT_PERMISSIONS`. Android 11 and later may give a recogniser that isn't the phone's own no sound from the microphone, so
send the sound yourself.

## Read more

| | |
|---|---|
| [docs/PLAN.md](docs/PLAN.md) | what version 1 does and how other apps use it |
| [docs/CATALOGUE.md](docs/CATALOGUE.md) | the models, their sizes and licences, and what was left out |
| [docs/VENDORS.md](docs/VENDORS.md) | similar apps, Android's rules and Play's rules, with links |
| [docs/REVIEW.md](docs/REVIEW.md) | the plan reviews |

Code: [GPL-3.0](LICENSE). Each model has its own licence, listed in the catalogue.
The NavGurukul voice's `espeak-ng-data` is eSpeak NG's with a few sounds changed (GPL-3.0-or-later): the source is
[voice/text_step.py](voice/text_step.py).
