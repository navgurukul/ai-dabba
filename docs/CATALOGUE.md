# Model catalogue

Rule: under 100 MB to download, and a licence that lets us copy it to other people's phones. Sizes and licences were read
at the source on 30 Dec 2026. "Not measured" means nobody has timed it on a phone that we know of.

## Version 1

| Id | What | Languages | Download | Licence | Speed |
|---|---|---|---|---|---|
| `tts-navgurukul-hi-en` | NavGurukul voice (Piper) | Hindi, Indian English, mixed | 38 MB (64 MB on the phone, so that it opens faster) | CC BY-NC 4.0: free to use with credit, not in commercial work | not measured here |
| `stt-tinyasr-hi-mr-ur` | TinyASR | Hindi, Marathi, Urdu | 31.8 MB | Apache-2.0 | see below |
| `stt-tinyasr-en-es-it-pt` | TinyASR | English, Spanish, Italian, Portuguese | 32.2 MB | Apache-2.0 | see below |
| `vad-silero` | Voice activity; comes with any TinyASR pack | any | 1.9 MB | MIT | |

TinyASR's published word error rates on FLEURS: Hindi 10.4%, Marathi 18.2%, Urdu 13.1%, English 7.8%. These are the
authors' numbers; we have not repeated them. Speed, reported by a user on a Redmi Note 11 (Snapdragon 680), recorded
files: about 0.10 to 0.13 seconds of work per second of sound, about 250 MB memory at peak
(github.com/dkaraush/tinyasr/issues/38).

## Next, same two engines, no new code

| Id | Languages | Download | Licence |
|---|---|---|---|
| `stt-tinyasr-ta-te-kn-ml` | Tamil, Telugu, Kannada, Malayalam | 38.7 MB | Apache-2.0 |
| `stt-tinyasr-bn` | Bengali | 35.8 MB | Apache-2.0 |
| `stt-tinyasr-gu-bn-pa-si-or-as` | Gujarati, Bengali, Punjabi, Sinhala, Odia, Assamese | 38.3 MB | Apache-2.0 |
| Piper `*-google-medium` | Bengali, Gujarati, Kannada, Malayalam, Marathi, Tamil, Telugu | about 63 MB each before shrinking | recordings CC BY-SA 4.0 (OpenSLR 37, 63 to 66, 78, 79), base voice CC BY 4.0 |
| Piper `en_GB-cori`, `en_US-ljspeech` | English | about 21 MB shrunk (int8) | CC BY 4.0; public domain |

A voice goes in only after blind listeners pass it in its own language.

## Language models (version 2)

| Model | Languages | Download | Licence | Fits? |
|---|---|---|---|---|
| SmolLM2 135M Instruct (GGUF, about 4 bits) | English | 88 to 92 MB | Apache-2.0 | yes: the only known general one that does |
| Small models NavGurukul trains for one job (fix a sentence, make a hint, sort an answer) | to be decided | aim under 100 MB | ours | the main reason for this kind |
| Gemma 3 270M | many | 180 MB at the smallest, about 240 MB at 4 bits | Gemma terms | no |
| LFM2 350M | several | about 219 MB | LFM licence | no |
| OPUS-MT English to Hindi, and back (translation) | Hindi, English | to be measured after shrinking | Apache-2.0 | probably; quality to be tested |

A model this small is poor at open questions. It goes in with one clear job and a test that shows it does it.

## Left out, and why

| Model | Reason |
|---|---|
| Piper `hi_IN-pratham`, `hi_IN-priyamvada` | CC BY-NC-SA: non-commercial only |
| Piper `hi_IN-rohan`, `te_IN-maya` | IndicTTS (IIT Madras) licence not settled |
| Piper `lessac`; `amy` | Lessac's licence is its own (Blizzard); amy's card only says "see URL" |
| Piper `te_IN-padmavathi`, `te_IN-venkatesh` | recordings are CC BY 4.0, but the card doesn't name the base voice |
| Meta MMS voices | CC BY-NC; also over 100 MB |
| Supertonic 3 | 129 MB; OpenRAIL-M |
| IndicConformer Hindi, Parakeet 110M (in Awaaz) | 182 MB and 104 MB |
| Vosk small Hindi, Indian English | under 100 MB and Apache-2.0, but on our own test English was wrong on half the words, and Hindi 0.158 against TinyASR's published 0.104. A third engine for less |

## Attribution

Every pack carries its licence and credits, and the app shows them on the model's page.
