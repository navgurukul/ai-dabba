"""Uploads the Play store listing (text and images) from store/listing.md and store/graphics, store/screenshots.

  PLAY_SERVICE_ACCOUNT="$(cat key.json)" python -I tools/play_listing.py

Needs "Manage store presence" for AI Dabba. English text goes to en-IN and en-US; Hindi to hi-IN.
Images (icon, feature graphic, phone screenshots) go to every language. Category and App content stay in Play Console.
"""
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from play_release import API, UPLOAD, ok, session  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent


def sections():
    text = (ROOT / "store/listing.md").read_text(encoding="utf-8")
    out = {}
    for lang, body in re.findall(r"^## (English|Hindi)[^\n]*\n(.*?)(?=^## |\Z)", text, re.S | re.M):
        title = re.search(r"Title \(30 characters\):\n(.+)", body).group(1).strip()
        short = re.search(r"Short description \(80\):\n(.+)", body).group(1).strip()
        full = re.search(r"Full description \(4000\):\n(.+)", body, re.S).group(1).strip()
        assert len(title) <= 30 and len(short) <= 80 and len(full) <= 4000, (lang, len(title), len(short), len(full))
        out[lang] = {"title": title, "shortDescription": short, "fullDescription": full}
    return out


def main():
    s = session()
    text = sections()
    langs = {"en-IN": text["English"], "en-US": text["English"], "hi-IN": text["Hindi"]}
    edit = ok(s.post(f"{API}/edits"))["id"]
    ok(s.patch(f"{API}/edits/{edit}/details", json={
        "defaultLanguage": "en-IN", "contactEmail": "hi@navgurukul.org",
        "contactWebsite": "https://navgurukul.github.io/ai-dabba/"}))
    images = {"icon": [ROOT / "store/graphics/icon.png"],
              "featureGraphic": [ROOT / "store/graphics/feature.png"],
              "phoneScreenshots": sorted((ROOT / "store/screenshots").glob("[0-9]-*.png"))}
    for lang, listing in langs.items():
        ok(s.put(f"{API}/edits/{edit}/listings/{lang}", json={"language": lang, **listing}))
        for kind, files in images.items():
            ok(s.delete(f"{API}/edits/{edit}/listings/{lang}/{kind}"))
            for f in files:
                ok(s.post(f"{UPLOAD}/edits/{edit}/listings/{lang}/{kind}?uploadType=media",
                          data=f.read_bytes(), headers={"Content-Type": "image/png"}))
        print(f"{lang}: text and {sum(len(v) for v in images.values())} images")
    ok(s.post(f"{API}/edits/{edit}:commit"))
    print("Listing committed.")


if __name__ == "__main__":
    main()
