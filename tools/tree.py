#!/usr/bin/env python3
"""Draws docs/guide/img/class-tree.png: the promotions as they are in the data, with a picture of a soldier for each class.

1. gradlew runClient -PclientTest=portraits     puts the pictures into run-clienttest/screenshots
2. python3 tools/tree.py <screenshots> <Bannerhost-Regular.ttf>     needs Pillow and numpy"""
import json, pathlib, re, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
root = pathlib.Path(__file__).resolve().parent.parent; shots, face = pathlib.Path(sys.argv[1]), sys.argv[2]
data = root / "src/main/resources/data/bannerhost"; names = json.loads((root / "src/main/resources/assets/bannerhost/lang/en_us.json").read_text(encoding="utf-8"))
ABOUT = {"recruit": "learns fast", "militia": "any weapon", "hunter": "shoots better", "man_at_arms": "sword and shield", "spearman": "spears and polearms", "archer": "shoots straighter", "crossbowman": "stronger shots",
         "knight": "shield wall", "sellsword": "fast, two weapons", "pikeman": "stops a charge", "halberdier": "beats down shields", "longbowman": "longest range", "arbalestier": "hits hardest"}
LEAVES = ["knight", "sellsword", "pikeman", "halberdier", "longbowman", "arbalestier"]
# Whatever the data say about classes that need no other mod.
steps = {}
for f in sorted((data / "promotion").glob("*.json")):
    p = json.loads(f.read_text(encoding="utf-8")); a, b = (p[k].split(":")[1] for k in ("from", "to"))
    if a in ABOUT and b in ABOUT: steps.setdefault(a, []).append((b, p["experience"]))
def under(c): return [c] if c not in steps else [x for b, _ in steps[c] for x in under(b)]
assert sorted(under("recruit")) == sorted(LEAVES), "The tree has changed, and with it ABOUT and LEAVES"

S = 4                                                   # one pixel of the drawing, as in the branding guide
GOLD, BRIGHT, DARK, INK, STONE, CLOTH = (194, 146, 46), (221, 180, 78), (30, 20, 17), (56, 45, 41), (214, 203, 200), (110, 12, 24)
W, CW, CH, GAP = 1600, 248, 252, 76; rows = {}
def place(c, row=0):
    x = (LEAVES.index(c) + .5) * W / len(LEAVES) if c in LEAVES else sum(place(b, row + 1) for b, _ in steps[c]) / len(steps[c])
    rows[c] = (x, 3 if c in LEAVES else row); return x
place("recruit")
im = Image.new("RGBA", (W, 4 * CH + 3 * GAP + 2 * S)); d = ImageDraw.Draw(im); small = None
for f in ("segoeui.ttf", "DejaVuSans.ttf", "LiberationSans-Regular.ttf"):
    try: small = ImageFont.truetype(f, 20); break
    except OSError: pass
def snap(v): return int(round(v / S)) * S
def spot(c): x, r = rows[c]; return snap(x), S + r * (CH + GAP)
for a, to in steps.items():
    x, y = spot(a); mid = snap(y + CH + GAP / 2)
    xs = [spot(b)[0] for b, _ in to] + [x]
    for g, colour in ((2 * S, DARK), (S, GOLD)):
        parts = [(x, y + CH, x, mid), (min(xs), mid, max(xs), mid)] + [(spot(b)[0], mid, spot(b)[0], spot(b)[1]) for b, _ in to]
        for x0, y0, x1, y1 in parts: d.rectangle((x0 - g, y0 - g, x1 + g - 1, y1 + g - 1), fill=colour)

def cut(c):
    f = next(shots.glob(f"*_{c}.png")); n = np.asarray(Image.open(f).convert("RGB")).astype(int); r, g, b = n[..., 0], n[..., 1], n[..., 2]
    light = np.clip(n * 1.22, 0, 255)
    solid = ~((g > r * 1.35) & (g > b * 1.7))          # the wall is green, also in the shade
    out = np.dstack([light, solid * 255]).astype("uint8")
    ys, xs = np.where(solid); return Image.fromarray(out, "RGBA").crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
for c in rows:
    x, y = spot(c); l, t, r, b = x - CW // 2, y, x + CW // 2, y + CH; top = c in LEAVES
    for grow, colour in ((0, DARK), (S, BRIGHT if top else GOLD), (2 * S, DARK), (3 * S, INK)): d.rectangle((l + grow, t + grow, r - grow - 1, b - grow - 1), fill=colour)
    for cx, cy in ((l, t), (r - S, t), (l, b - S), (r - S, b - S)): d.rectangle((cx, cy, cx + S - 1, cy + S - 1), fill=(0, 0, 0, 0))
    bar = b - 76; d.rectangle((l + 3 * S, bar, r - 3 * S - 1, b - 3 * S - 1), fill=CLOTH if top else DARK); d.rectangle((l + 3 * S, bar, r - 3 * S - 1, bar + S - 1), fill=GOLD)
    p = cut(c); k = (bar - t - 5 * S) / p.height
    p = p.resize((round(p.width * k), round(p.height * k)), Image.LANCZOS); px = round(min(max(x - p.width / 2, l + 3 * S), r - 3 * S - p.width)); im.alpha_composite(p, (px, bar - p.height))
    text = names["class.bannerhost." + c]; size = 32; font = ImageFont.truetype(face, size)
    while font.getlength(text) > CW - 8 * S: size -= 1; font = ImageFont.truetype(face, size)
    d.text((x, bar + 22), text, font=font, fill=BRIGHT if top else STONE, anchor="mm"); d.text((x, bar + 51), ABOUT[c], font=small, fill=STONE, anchor="mm")
im.save(root / "docs/guide/img/class-tree.png", optimize=True); print(im.size, {a: to for a, to in steps.items()})
