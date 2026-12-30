"""Draws the app icon, a masala dabba seen from above: seven small bowls in one round box. Needs Pillow.

  python -I tools/make_icon.py     writes the app's vector icon, and for Play store/graphics/icon.png and feature.png
"""
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
BACK, RIM, STEEL, INSIDE = "#8A45DB", "#FFFFFF", "#E9E2F5", "#C9BCE6"
SPICES = ["#FFC93C", "#F0563F", "#FF9A3D", "#4FBF8B", "#FF6FA8", "#4CB3F0"]
MIDDLE = "#FFFFFF"
BIG, WALL, RING, BOWL, FILL = 33.0, 30.0, 18.6, 8.7, 7.0  # in the icon's 108 units; the safe circle's radius is 33


def circles():
    yield 54, 54, BIG, RIM
    yield 54, 54, WALL, INSIDE
    places = [(54, 54, MIDDLE)] + [(54 + RING * math.sin(math.radians(60 * i)), 54 - RING * math.cos(math.radians(60 * i)), c)
                                   for i, c in enumerate(SPICES)]
    for x, y, c in places:
        yield x, y, BOWL, STEEL
        yield x, y, FILL, c


# A speech mark in the middle bowl: three bars of sound.
BARS = [(50.6, 2.2), (54.0, 4.0), (57.4, 2.2)]


def vector():
    out = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Made by tools/make_icon.py -->",
           '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp"',
           '    android:viewportWidth="108" android:viewportHeight="108">']
    for x, y, r, c in circles():
        out.append(f'    <path android:fillColor="{c}" android:pathData="M{x - r:.2f},{y:.2f}a{r},{r} 0 1,0 {2 * r:.2f},0a{r},{r} 0 1,0 -{2 * r:.2f},0z" />')
    for x, h in BARS:
        out.append(f'    <path android:strokeColor="{BACK}" android:strokeWidth="2" android:strokeLineCap="round" android:pathData="M{x},{54 - h}L{x},{54 + h}" />')
    return "\n".join(out + ["</vector>", ""])


def picture(size=512, over=4):
    n = size * over
    k = n / 72  # Play shows the middle 72 of the 108 units
    im = Image.new("RGB", (n, n), BACK)
    d = ImageDraw.Draw(im)
    p = lambda v: (v - 18) * k
    for x, y, r, c in circles():
        d.ellipse([p(x - r), p(y - r), p(x + r), p(y + r)], fill=c)
    for x, h in BARS:
        d.rounded_rectangle([p(x - 1), p(54 - h - 1), p(x + 1), p(54 + h + 1)], radius=k, fill=BACK)
    return im.resize((size, size), Image.LANCZOS)


def banner():
    im = Image.new("RGB", (1024, 500), BACK)
    im.paste(picture(440), (560, 30))
    d = ImageDraw.Draw(im)
    font = lambda size: ImageFont.truetype(str(next((ROOT / "app/src/main/res/font").glob("baloo*"))), size)
    d.text((64, 130), "AI Dabba", font=font(108), fill="#FFFFFF")
    d.text((68, 268), "Small AI models that\nwork without internet", font=font(42), fill="#FFE9A8", spacing=6)
    return im


if __name__ == "__main__":
    (ROOT / "app/src/main/res/drawable/ic_launcher_foreground.xml").write_text(vector(), "utf-8", newline="\n")
    (ROOT / "store/graphics").mkdir(parents=True, exist_ok=True)
    picture().save(ROOT / "store/graphics/icon.png")
    banner().save(ROOT / "store/graphics/feature.png")
