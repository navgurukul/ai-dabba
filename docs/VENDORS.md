# Shared on-device speech models for Android: existing apps, Android rules, Play policy

Checked 30 December 2026. Play figures come from the public US English listing. "Not on Play" means the listing URL for that package returned Not Found. Repo licence and dates come from the GitHub API. **[UNVERIFIED]** marks what could not be confirmed; **[INFERENCE]** marks my reading rather than a sourced statement. Nothing was tested on a phone.

## 1. Existing apps

### 1a. Text to speech (reached through Android's `TextToSpeech` / TTS_SERVICE)

| App | Where | Installs, rating | Last update | App size | Hindi | Licence | Model download |
|---|---|---|---|---|---|---|---|
| SherpaTTS `org.woheller69.ttsengine` | [F-Droid](https://f-droid.org/en/packages/org.woheller69.ttsengine/), [GitHub](https://github.com/woheller69/ttsEngine); not on Play | n/a; 854 stars | v3.5: GitHub 14 Dec, F-Droid 20 Dec 2026 | 88 MiB (F-Droid) | Yes, 3 Piper voices: pratham, priyamvada, rohan ([list](https://github.com/woheller69/ttsEngine/blob/main/app/src/main/res/values/arrays.xml)) | GPL-3.0 | In app from Hugging Face, or import .onnx + tokens |
| VoxSherpa TTS `com.CodeBySonu.VoxSherpa` | [Play](https://play.google.com/store/apps/details?id=com.CodeBySonu.VoxSherpa), [GitHub](https://github.com/CodeBySonu95/VoxSherpa-TTS) | 10K+, 3.9 (137 reviews) | Play 6 Dec; GitHub v4.1 25 Dec 2026 | 54 MB APK | Yes (README) | GPL-3.0 | In-app catalogue, plus .onnx import |
| sherpa-onnx TTS engine APKs | [APK list](https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html); not a consumer store app | n/a | 2.0.4 builds; [release 9 Dec 2026](https://github.com/k2-fsa/sherpa-onnx/releases) | 83.3 MB for the 1.12.15 Hindi pratham arm64 APK | Yes, 3 Piper voices | Apache-2.0 project; each model has its own licence | None: one APK carries one bundled model |
| "Rehnuma Awaz" `com.k2fsa.sherpa.onnx.tts.engine` | [Play](https://play.google.com/store/apps/details?id=com.k2fsa.sherpa.onnx.tts.engine) | 5K+, no rating shown | 24 Jul 2026 | [UNVERIFIED] | No: Urdu + English | [UNVERIFIED] | Built-in voices per listing |
| RHVoice | [Play](https://play.google.com/store/apps/details?id=com.github.olga_yakovleva.rhvoice.android), [F-Droid](https://f-droid.org/en/packages/com.github.olga_yakovleva.rhvoice.android/) | 100K+, 3.1 (1.86K) | Play 25 Oct; F-Droid 11 Nov 2026 | 15 MiB | No (not in the listing's language list; Nepali is) | Repo reports GPL-2.0; F-Droid says GPL-3.0-or-later | Pick a language, download a voice |
| eSpeak NG `com.reecedunn.espeak` | [F-Droid](https://f-droid.org/en/packages/com.reecedunn.espeak/); not on Play | n/a | Dec 2024 (1.52.0) | 9 MiB | Yes ([`hi` data](https://github.com/espeak-ng/espeak-ng/tree/master/espeak-ng-data/lang/inc)); robotic formant-style voice [INFERENCE] | GPL-3.0-or-later | None needed |
| HayaiTTS | [GitHub](https://github.com/HayaiApp/HayaiTTS) | 129 stars | release Jun, commits Dec 2026 | 37 MB arm64 | [UNVERIFIED] | GitHub cannot classify it; README describes GPL-3 binaries | Catalogue of 600+ voices, foreground-service downloader |
| NekoSpeak | [GitHub](https://github.com/siva-sub/NekoSpeak) | 246 stars | 6 Dec 2026 | 183 MB arm64 | [UNVERIFIED] | MIT | Starter voices bundled, more by download |

A raw Piper Hindi medium voice is [63.5 MB](https://huggingface.co/rhasspy/piper-voices/tree/main/hi/hi_IN/pratham/medium).

### 1b. Speech to text

| App | Where | Installs, rating | Last update | Size | Hindi | Licence | Interfaces | Model download |
|---|---|---|---|---|---|---|---|---|
| Google Speech Recognition & Synthesis (TTS + STT) | [Play](https://play.google.com/store/apps/details?id=com.google.android.tts) | 10B+, 4.0 (4.39M) | 11 Dec 2026 | [UNVERIFIED] | [Secondary source](https://en.wikipedia.org/wiki/Speech_Recognition_%26_Synthesis) says yes; no official page confirmed | Proprietary | System TTS + system recogniser | Language packs in settings |
| FUTO Voice Input | [Play](https://play.google.com/store/apps/details?id=org.futo.voiceinput), [GitHub](https://github.com/futo-org/voice-input) | 50K+, 3.8 (778) | 17 Nov 2026 | [UNVERIFIED] | Not in the README's 17 UI languages | FUTO Source First 1.0 (not a standard open licence) | RECOGNIZE_SPEECH + voice IME. **README says no SpeechRecognizer support**; [open request](https://github.com/futo-org/voice-input/issues/154) | Optional downloads in app |
| whisperIME `org.woheller69.whisper` | [F-Droid](https://f-droid.org/en/packages/org.woheller69.whisper/), [GitHub](https://github.com/woheller69/whisperIME); not on Play | n/a; 677 stars | 28 Dec 2026 (v4.0) | 19 MiB app + **~435 MB** models | Multilingual Whisper model; Hindi quality [UNVERIFIED] | MIT | IME + RecognitionService + RECOGNIZE_SPEECH | Automatic on first launch from Hugging Face |
| Sayboard | [F-Droid](https://f-droid.org/en/packages/com.elishaazaria.sayboard/), [GitHub](https://github.com/ElishaAz/Sayboard); not on Play | n/a; 594 stars | Release Aug 2024; last push Jul 2025 | 12 MiB + model | Yes, [small Vosk Hindi](https://github.com/ElishaAz/Sayboard/blob/main/app/src/main/java/com/elishaazaria/sayboard/data/ModelLink.kt) ([42M, Apache 2.0, WER 20.89-24.72](https://alphacephei.com/vosk/models)) | GPL-3.0 | IME + RecognitionService | In-app downloader or manual |
| LocalSTT | [GitHub](https://github.com/ccoreilly/LocalSTT) | 111 stars | Jan 2022; calls itself a proof of concept | [UNVERIFIED] | No (Catalan bundled) | GPL-3.0 | RecognitionService + RECOGNIZE_SPEECH | None; rebuild to change model |
| Vosk Android service | [GitHub](https://github.com/alphacep/vosk-android-service) | 63 stars | Release Jun 2022 | 84 MB | [UNVERIFIED] | Apache-2.0 | RecognitionService | No language picker ([#36](https://github.com/alphacep/vosk-android-service/issues/36)) |
| Kõnele | [Play](https://play.google.com/store/apps/details?id=ee.ioc.phon.android.speak), [F-Droid](https://f-droid.org/en/packages/ee.ioc.phon.android.speak/) | 10K+, 1.0 (217) | Play 5 Mar 2024 | 1.8 MiB | Estonian focus | Apache-2.0 | Front end: IME + intents; forwards to other services | n/a, uses a server or another recogniser |
| Transcribro | [GitHub](https://github.com/soupslurpr/Transcribro), Accrescent; not on Play | 774 stars | Release Aug 2025; push Nov 2026 | 109 MB | No, English only | ISC | Voice IME + recogniser, called explicitly or as default; Whisper + Silero VAD | Not described |
| Marmalade STT | [GitHub](https://github.com/maxwhipw/marmalade-stt-android) | 146 stars | 23 Dec 2026 | 30 MB arm64 | Claims 99 languages; Hindi quality [UNVERIFIED] | Apache-2.0 | Voice IME + apps asking Android for speech input | Recommends an engine for the phone's memory/language |
| Maise (TTS + STT) | [GitHub](https://github.com/Mobile-Artificial-Intelligence/maise) | 104 stars | 3 Sep 2026 | 381 MB arm64 | STT model is English only; Hindi TTS [UNVERIFIED] | MIT | System TTS + RecognitionService | Models appear bundled [INFERENCE from size] |

### 1c. Apps that host models

- **BindX: the closest match to the idea.** Tagline: download a model once, let every approved app share it. It has a [runtime daemon with no INTERNET permission and a separate manager app that downloads](https://github.com/fasternfaster/bindx-platform), and an [Apache-2.0 client SDK over AIDL](https://github.com/fasternfaster/bindx-open). It uses llama.cpp, sherpa-onnx, Piper and LiteRT, with STT and TTS samples and a Silero VAD helper in the SDK. Repo created 7 Oct 2026; v1.0.0-19 on 24 Dec 2026; platform is GPL-3.0. Runtime APK 150 MB, manager 4 MB. Play is a closed beta behind a Google Group; the public listing is Not Found. The repos have 0-1 stars. Apps must add its SDK. A code search found no RecognitionService or TTS_SERVICE in it, so it seems not to serve ordinary apps through the system interfaces [INFERENCE; code search can miss files]. Hindi catalogue [UNVERIFIED].
- **ArkLlm / localllmhost**: [LLM host app over AIDL](https://github.com/Ark946/localllmhost) with per-app consent. 1 star; not speech.
- **Google AI Edge Gallery**: [Play](https://play.google.com/store/apps/details?id=com.google.ai.edge.gallery), 1M+, 4.2, updated 16 Dec 2026, 97 MB APK, Apache-2.0. Downloads models inside the app for its own use. An [API server mode for outside access](https://github.com/google-ai-edge/gallery/issues/552) is still an open request, so I found no sharing with other apps.
- **Off Grid AI**: [Play](https://play.google.com/store/apps/details?id=ai.offgridmobile), 100K+, 3.7 (645). A local AI app with Whisper; sharing with other apps [UNVERIFIED].
- **ML Kit GenAI Speech Recognition (Google)**: [beta](https://developers.google.com/ml-kit/genai/speech-recognition/android); locale list includes hi-IN (beta). A library, not an app. Device coverage [UNVERIFIED].

### 1d. Complaint themes (paraphrased; small samples, not a full review crawl)

Play pages expose only about 3 reviews each, so Play themes are indicative. No review text was available for AI Edge Gallery or Rehnuma Awaz.

- **SherpaTTS** ([issues](https://github.com/woheller69/ttsEngine/issues)): downloads/imports fail or model not found (#138, #141, #143); crashes at start or on bad models (#148, #129, #123); wants several voices per language (#14, open) and auto language switching (#140); slow start (#139).
- **VoxSherpa** ([issues](https://github.com/CodeBySonu95/VoxSherpa-TTS/issues), Play): pauses/buffering between sentences in reader apps (#42); throttled with the screen locked (#49); model fails to load (#48, #37); voices filed under the wrong language, and other apps cannot pick a voice easily (#55).
- **RHVoice** (Play, [issues](https://github.com/RHVoice/RHVoice/issues)): voice preview/download did nothing; English quality and mispronunciations (#1085, #1076, #1075); no French/German.
- **eSpeak NG** ([issues](https://github.com/espeak-ng/espeak-ng/issues)): Android 14 incompatibility (#1862); reported unusable on Android (#1078); long wait for a release (#2329).
- **Google** (Play): wrong words; slows on long dictation; network buffering and no clear way to stay on-device.
- **FUTO** ([issues](https://github.com/futo-org/voice-input/issues), Play): poor language auto-detection; text duplicated or not inserted (#169); downloads failing (#160); Bluetooth mic (#179).
- **whisperIME** ([issues](https://github.com/woheller69/whisperIME/issues)): not selectable as system voice input on some phones (#53, #60); slow versus other Whisper tools (#141); recording limits (30 s) and dictation flow (#135); Duolingo broke because EXTRA_AUDIO_SOURCE was not supported (#154).
- **Sayboard** ([issues](https://github.com/ElishaAz/Sayboard/issues)): not recognised as voice input in some apps (#114, #83); stops transcribing intermittently (#90); no size shown before download (#94); capitalisation/punctuation (#57).
- **Kõnele** (Play): server unreachable; hijacks speech requests in Estonian; permission errors on Android 13 ([#97](https://github.com/Kaljurand/K6nele/issues/97)).
- **Transcribro** ([issues](https://github.com/soupslurpr/Transcribro/issues)): English only; stuck cancel button (#91); keyboard takes too much space (#104).
- **HayaiTTS / NekoSpeak**: installs of larger models fail ([#9](https://github.com/HayaiApp/HayaiTTS/issues/9)); [downloads stop when switching apps](https://github.com/siva-sub/NekoSpeak/issues/34).

Across apps, the repeated failures are model download/import, slow start and pauses, and other apps not finding the engine.

## 2. Android facts

### TTS
- An app can name an engine: [`TextToSpeech(Context, OnInitListener, String engine)`](https://developer.android.com/reference/android/speech/tts/TextToSpeech), where the string is the package name. The two-argument form uses the user's default.
- The 3-argument form **silently falls back** to the default engine, then the highest-ranked one, if the named engine is absent or cannot connect ([Android 16 source](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/core/java/android/speech/tts/TextToSpeech.java)). A client should check the engine is installed first.
- Apps targeting Android 11+ should declare `<queries><intent><action android:name="android.intent.action.TTS_SERVICE"/></intent></queries>` ([docs](https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine)).
- Users can switch the default engine, including third-party ones from Play: [Settings > Accessibility > Text-to-speech output](https://support.google.com/accessibility/android/answer/6006983). An app that never names an engine gets this default.
- Engine side: implement [`TextToSpeechService`](https://developer.android.com/reference/android/speech/tts/TextToSpeechService) (language methods, `onSynthesizeText`, `onStop`). Synthesis must be synchronous. Since API 21 override `onGetVoices`, `onIsValidVoiceName`, `onLoadVoice`, `onGetDefaultVoiceNameFor`; `setLanguage` works by resolving a default voice name. The defaults expose locale-based voices, so override them to offer several voices per language.
- Intents: [`CHECK_TTS_DATA`](https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine) returns available/unavailable voices as `lang-COUNTRY-variant`; `GET_SAMPLE_TEXT` returns sample text; `INSTALL_TTS_DATA` opens the engine's installer, and callers must not assume success; broadcast `TTS_DATA_INSTALLED` when the voice list changes. SherpaTTS declares the three activities plus `CONFIGURE_ENGINE`.

### Speech recognition: choosing a service
- [`createSpeechRecognizer(context)`](https://developer.android.com/reference/android/speech/SpeechRecognizer) uses the user's default; `createSpeechRecognizer(context, ComponentName)` names a service. Both need `<queries>` for `android.speech.RecognitionService` when targeting Android 11+.
- `createOnDeviceSpeechRecognizer` was added in API 31. The live reference now marks it and `isOnDeviceRecognitionAvailable` deprecated "in API level 10000" (a future/unreleased level), in favour of `createSpeechRecognizer` + `EXTRA_PREFER_OFFLINE`. In [Android 16 source](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/speech/SpeechRecognitionManagerServiceImpl.java) it uses a separate system-set component, so our app would not receive those calls [INFERENCE for ordinary phones].
- **Can a user change the default?** In AOSP, yes. Android 14, 15 and 16 Settings all contain a [Voice input picker](https://android.googlesource.com/platform/packages/apps/Settings/+/refs/heads/android16-release/res/xml/language_settings.xml) under Languages > Speech > Voice input. It [lists third-party services](https://android.googlesource.com/platform/packages/apps/Settings/+/refs/heads/android16-release/src/com/android/settings/language/VoiceInputHelper.java) that ship `recognition-service` XML metadata and are not marked `selectableAsDefault=false`. whisperIME documents System > Languages > Speech > Voice Input.
- **On real phones it is unreliable.** whisperIME warns that some phones show no entry or a hard-coded Google/Samsung list, needing [`adb shell settings put secure voice_recognition_service ...`](https://github.com/woheller69/whisperIME). A Samsung A54 / Android 14 user [could not select it](https://github.com/woheller69/whisperIME/issues/60). Xiaomi, Vivo, Oppo, Realme and Pixel behaviour [UNVERIFIED].
- **Keyboards:** FUTO's README says [Gboard and Samsung Keyboard are hard-coded](https://github.com/futo-org/voice-input) to Google/Samsung voice input; HeliBoard, FlorisBoard, AnySoftKeyboard and others accept a third-party voice IME.
- `RECOGNIZE_SPEECH` is an [activity intent](https://developer.android.com/reference/android/speech/RecognizerIntent#ACTION_RECOGNIZE_SPEECH): use startActivityForResult or a PendingIntent and catch ActivityNotFoundException. It is the most widely supported fallback among the apps above.
- `checkRecognitionSupport` / `triggerModelDownload` (API 33; progress listener API 34) are client calls; the service implements [`onCheckRecognitionSupport` / `onTriggerModelDownload`](https://developer.android.com/reference/android/speech/RecognitionService). This is the standard route for another app to ask us to fetch a language. Services allow one session at a time by default (`getMaxConcurrentSessionsCount`, API 34).

### Microphone rules
- **The calling app needs `RECORD_AUDIO`** ([docs](https://developer.android.com/reference/android/speech/SpeechRecognizer)). The base service checks the caller and returns `ERROR_INSUFFICIENT_PERMISSIONS` ([source](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/core/java/android/speech/RecognitionService.java)).
- **Our service also needs `RECORD_AUDIO`** if it opens the mic. The same source tells services to record through an attribution context built from `callback.getCallingAttributionSource()`, so both apps are credited properly.
- **Main trap: background mic access.** The system passes foreground/mic capability only to the default recogniser, the system on-device one, or a preinstalled one (`checkPrivilege`, same server source as above). A downloaded app chosen by ComponentName but not set as default does not get it. It may therefore receive no mic audio while in the background [INFERENCE; needs a phone test].
- **Way round it:** the client records and passes audio with [`EXTRA_AUDIO_SOURCE`](https://developer.android.com/reference/android/speech/RecognizerIntent#EXTRA_AUDIO_SOURCE) (ParcelFileDescriptor plus channel, encoding, sampling-rate extras). The Android 16 base service then skips its preflight permission check, though a later check still runs. Support is the service's job: [Duolingo now sends audio this way](https://github.com/woheller69/whisperIME/issues/154) and whisperIME failed until it was added. A custom AIDL call carrying audio would avoid our app opening the mic at all [INFERENCE].
- **Caller visibility:** whisperIME and Sayboard both declare `QUERY_ALL_PACKAGES`, commenting that otherwise callers fail with permission errors. [Play restricts that permission](https://support.google.com/googleplay/android-developer/answer/10158779) to apps whose core purpose needs it. Android docs say [an app that binds to your service becomes visible automatically](https://developer.android.com/training/package-visibility/automatic), but with SpeechRecognizer the system does the binding. Whether we can work without the permission is a must-test item.

### Voice activity
- I found no public Android system interface for sharing a VAD between apps [not exhaustively verified]. Existing apps embed one (Transcribro uses Silero). BindX also puts VAD in its client SDK, not its service. Sharing VAD needs our own SDK or service.

## 3. Play policy

### Downloading .onnx from our server or GitHub
- The [Device and Network Abuse policy](https://support.google.com/googleplay/android-developer/answer/16559646) bans downloading **executable code (such as dex, JAR, .so files)** from outside Google Play. It does not mention model weights.
- An .onnx file read by a runtime inside our app is data, so this looks allowed [INFERENCE: no Google sentence expressly permits it]. Precedent: VoxSherpa, FUTO and AI Edge Gallery are on Play and download models.
- Never download inference libraries (.so); ship them in the app. Verify hashes and use HTTPS (our recommendation, not policy).

### Play for On-device AI
- [Docs](https://developer.android.com/google/play/on-device-ai) (beta): models downloaded this way **"should only be used by your apps"**, and the next line says models shouldn't be offered to other apps. That conflicts with a shared model hub. It is worded as "should"; whether serving only inference results is acceptable is [UNVERIFIED]. The safe choice is not to use AI packs.
- Limits: 1.5 GB per AI pack, 4 GB cumulative; models only, no Java/Kotlin/native libraries; install-time, fast-follow or on-demand; mobile-data confirmation above 200 MB.
- Asset packs ([size limits](https://support.google.com/googleplay/android-developer/answer/9859372)): 1.5 GB each, 4 GB for modules + install-time packs, 30 GB on-demand/fast-follow. [Files sit in the app's internal storage](https://developer.android.com/guide/playcore/asset-delivery). I found no matching "other apps" sentence there, which is not permission.

### Foreground services and downloads
- Apps targeting Android 14+ must [declare each foreground service type](https://support.google.com/googleplay/android-developer/answer/13392821) in Play Console, with a description and a video of the user-initiated action.
- `dataSync` covers downloads but is [capped at 6 hours in 24](https://developer.android.com/develop/background-work/services/fgs/timeout), resetting when the user opens the app; it cannot start from BOOT_COMPLETED on Android 15+ targets.
- Better: [user-initiated data transfer jobs](https://developer.android.com/develop/background-work/background-tasks/uidt) (Android 14+), meant for user-started file downloads; need `RUN_USER_INITIATED_JOBS`, a notification and a visible app. WorkManager suits short, interruptible transfers and older phones.
- A `microphone` service needs RECORD_AUDIO and [cannot start from the background](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), with few exceptions.

### AI-generated content
- The [policy](https://support.google.com/googleplay/android-developer/answer/13985936) requires an **in-app way to report offensive content** in apps that generate content with AI. The [guidance](https://support.google.com/googleplay/android-developer/answer/14094294) names chatbots, image generators and apps that create voice/video recordings of **real-life individuals**.
- Plain TTS reading the user's own text in a stock voice is not named as covered or exempt. Whether Google applies the policy is [UNVERIFIED]. A small "Report a voice problem" button is cheap cover. Avoid voice cloning in version 1: it falls squarely in the named category. If a voice is modelled on a real person, keep written consent.

### Data safety and microphone
- [Audio processed only on the device](https://support.google.com/googleplay/android-developer/answer/10787469) need not be declared as **collected**.
- But passing user data **on the device to another app counts as "sharing"** and must be disclosed, unless an exemption applies, such as a specific user-initiated action where the user expects it, or prominent disclosure and consent. Returning a transcript to the app the user spoke to plausibly fits the exemption [INFERENCE].
- A [privacy policy is required even with no data collection](https://support.google.com/googleplay/android-developer/answer/9888076). Unexpected or background mic use needs an in-app disclosure and active consent before the permission prompt.
- Crash reports or analytics must be declared separately.

### Licence risk
- Hindi Piper voices normally depend on eSpeak NG phonemes, which is GPL-3. sherpa-onnx announced [removing espeak-ng in 2.0.0](https://github.com/k2-fsa/sherpa-onnx/issues/3731) for this reason; models then need a lexicon file or an external phonemiser. [2.0.4 is current](https://github.com/k2-fsa/sherpa-onnx/releases). Hindi TTS engine APKs exist for 2.0.4; how they handle phonemes is [UNVERIFIED].
- HayaiTTS says it stays off Play because of GPL-3 binaries, yet VoxSherpa (GPL-3.0) is on Play. So the claim is contested by example.

## 4. Gaps
1. No phone tests: default-recogniser setting on Indian-market phones, background mic for a non-default service, and working without QUERY_ALL_PACKAGES.
2. Google's own Hindi support and pack sizes not confirmed from an official page; Play download sizes are not shown on the web listing.
3. No explicit Google statement on hosting .onnx files outside Play, nor on TTS under the AI content policy.
4. Reviews: only the few on the public page were read.
5. BindX: Play installs, real use and Hindi models unknown.
6. Hindi quality of Whisper-based apps not checked. Licences of individual Hindi voices not checked.
