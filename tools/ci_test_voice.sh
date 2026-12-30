#!/usr/bin/env bash
# Makes the catalogue for the "check" build: the app's own, plus a public-domain English voice (Piper en_US ljspeech, made
# from LJ Speech) that the emulator downloads from this computer (tools/emulator_check.sh serves packs/). It stands in
# for the NavGurukul voice, which is not published yet, so the whole way of a voice is tested.
set -euo pipefail
cd "$(dirname "$0")/.."
name=vits-piper-en_US-ljspeech-medium-int8
mkdir -p packs/voice app/src/check/assets
curl -fsSL --retry 3 "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/$name.tar.bz2" -o packs/voice.tar.bz2
echo "$(cat tools/ci_test_voice.sha256)  packs/voice.tar.bz2" | sha256sum -c -
tar xjf packs/voice.tar.bz2 -C packs/voice --strip-components 1
python3 -I tools/make_pack.py packs/test-voice-en-1.zip LICENSE.txt=packs/voice/MODEL_CARD \
  model.onnx=packs/voice/en_US-ljspeech-medium.onnx tokens.txt=packs/voice/tokens.txt espeak-ng-data=packs/voice/espeak-ng-data
python3 -I - <<'PY'
import hashlib, json, zipfile
from pathlib import Path
zip_ = Path("packs/test-voice-en-1.zip")
cat = json.loads(Path("app/src/main/assets/catalogue.json").read_text("utf-8"))
cat["packs"].insert(0, {
    "id": "test-voice-en", "version": 1, "kind": "speak", "name": {"en": "Test voice", "hi": "Test voice"},
    "about": {"en": "Only in the test build.", "hi": "Only in the test build."}, "languages": ["en-US"],
    "maker": "LJ Speech", "licence": "Public domain", "licenceUrl": "https://keithito.com/LJ-Speech-Dataset/",
    "url": "http://10.0.2.2:8000/test-voice-en-1.zip", "bytes": zip_.stat().st_size,
    "unpacked": sum(i.file_size for i in zipfile.ZipFile(zip_).infolist()),
    "sha256": hashlib.sha256(zip_.read_bytes()).hexdigest()})
Path("app/src/check/assets/catalogue.json").write_text(json.dumps(cat, ensure_ascii=False), "utf-8")
PY
