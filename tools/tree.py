#!/usr/bin/env python3
"""Draws docs/guide/img/class-tree.png and class-tree-magic.png: the promotions as they are in the data, with a picture of a soldier for each class.

1. gradlew runClient -PclientTest=portraits     once alone, once with Wizards, Paladins & Priests and Archers in run-clienttest/mods. Keep run-clienttest/screenshots of both
2. python3 tools/tree.py <screenshots alone> <screenshots with the mods> <Bannerhost-Regular.ttf>     needs Pillow and numpy"""
import json, pathlib, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
root = pathlib.Path(__file__).resolve().parent.parent; shots, face = [pathlib.Path(x) for x in sys.argv[1:3]], sys.argv[3]
data = root / "src/main/resources/data/bannerhost"; names = json.loads((root / "src/main/resources/assets/bannerhost/lang/en_us.json").read_text(encoding="utf-8"))
steps = {}
for f in sorted((data / "promotion").glob("*.json")):
    p = json.loads(f.read_text(encoding="utf-8")); steps.setdefault(p["from"].split(":")[1], set()).add(p["to"].split(":")[1])

ABOUT = {"recruit": "learns fast", "militia": "any weapon", "hunter": "shoots better", "man_at_arms": "sword and shield", "spearman": "spears and polearms", "archer": "shoots straighter", "crossbowman": "stronger shots",
         "knight": "shield wall", "sellsword": "fast, two weapons", "pikeman": "stops a charge", "halberdier": "beats down shields", "longbowman": "longest range", "arbalestier": "hits hardest",
         "apprentice": "one simple spell", "battlemage": "bolts and bursts", "archmage": "meteors and beams", "acolyte": "heals the wounded", "priest": "heals many at once", "paladin": "fights and heals", "ranger": "rain of arrows"}
# Column and row of each class. The second tree shows classes of the first only where a branch begins.
WAR = {"recruit": (3, 0), "militia": (1.5, 1), "hunter": (4.5, 1), "man_at_arms": (.5, 2), "spearman": (2.5, 2), "archer": (4, 2), "crossbowman": (5, 2),
       "knight": (0, 3), "sellsword": (1, 3), "pikeman": (2, 3), "halberdier": (3, 3), "longbowman": (4, 3), "arbalestier": (5, 3)}
MAGIC = {"recruit": (.75, 0), "apprentice": (0, 1), "acolyte": (1.5, 1), "battlemage": (0, 2), "priest": (1, 2), "man_at_arms": (3, 2), "archer": (4, 2), "archmage": (0, 3), "paladin": (2, 3), "ranger": (4, 3)}
missing = (set(steps) | {b for to in steps.values() for b in to}) - set(WAR) - set(MAGIC)
if missing or (set(WAR) | set(MAGIC)) - set(ABOUT): sys.exit(f"The classes have changed, and with them the places in this file: {missing}")

S = 4                                                   # one pixel of the drawing, as in the branding guide
GOLD, BRIGHT, DARK, INK, STONE, CLOTH, IRON = (194, 146, 46), (221, 180, 78), (30, 20, 17), (56, 45, 41), (214, 203, 200), (110, 12, 24), (122, 114, 118)
W, CW, CH, GAP = 1600, 248, 252, 76
for f in ("segoeui.ttf", "DejaVuSans.ttf", "LiberationSans-Regular.ttf"):
    try: small = ImageFont.truetype(f, 20); break
    except OSError: pass

def cut(c):
    f = next(f for s in shots for f in s.glob(f"*_{c}.png")); n = np.asarray(Image.open(f).convert("RGB")).astype(float)
    def tone(x): return x / np.maximum(1, np.linalg.norm(x, axis=-1, keepdims=True))
    solid = np.minimum(*(np.linalg.norm(tone(n) - tone(n[y, 5]), axis=-1) for y in (5, -5))) > .13     # the wall has one colour, in light and in shade
    solid &= ~((n.sum(-1) < 24))
    ys, xs = np.where(solid); return Image.fromarray(np.dstack([np.clip(n * 1.22, 0, 255), solid * 255]).astype("uint8"), "RGBA").crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))

def draw(name, cells):
    """Classes that are shown only as the beginning of a branch have an iron frame. Those that lead no further are red."""
    columns = max(x for x, _ in cells.values()) + 1; width = W / columns
    im = Image.new("RGBA", (W, 4 * CH + 3 * GAP + 2 * S)); d = ImageDraw.Draw(im)
    spot = {c: (int(round((x + .5) * width / S)) * S, S + r * (CH + GAP)) for c, (x, r) in cells.items()}
    edges = [(a, b) for a in cells for b in sorted(steps.get(a, ())) if b in cells]; led = {b for _, b in edges}
    parts = []
    for a, b in edges:
        (x, y), (u, v) = spot[a], spot[b]; mid = y + CH + GAP // 2
        parts += [(x, y + CH, x, mid), (min(x, u), mid, max(x, u), mid), (u, mid, u, v)]
    for g, colour in ((2 * S, DARK), (S, GOLD)):
        for x0, y0, x1, y1 in parts: d.rectangle((x0 - g, y0 - g, x1 + g - 1, y1 + g - 1), fill=colour)
    for c, (x, y) in spot.items():
        guest = c not in led and c != "recruit"; top = not steps.get(c) and not guest
        l, t, r, b = x - CW // 2, y, x + CW // 2, y + CH; rim = IRON if guest else BRIGHT if top else GOLD
        for grow, colour in ((0, DARK), (S, rim), (2 * S, DARK), (3 * S, INK)): d.rectangle((l + grow, t + grow, r - grow - 1, b - grow - 1), fill=colour)
        for cx, cy in ((l, t), (r - S, t), (l, b - S), (r - S, b - S)): d.rectangle((cx, cy, cx + S - 1, cy + S - 1), fill=(0, 0, 0, 0))
        bar = b - 76; d.rectangle((l + 3 * S, bar, r - 3 * S - 1, b - 3 * S - 1), fill=CLOTH if top else DARK); d.rectangle((l + 3 * S, bar, r - 3 * S - 1, bar + S - 1), fill=IRON if guest else GOLD)
        p = cut(c); k = (bar - t - 5 * S) / p.height
        p = p.resize((round(p.width * k), round(p.height * k)), Image.LANCZOS); px = round(min(max(x - p.width / 2, l + 3 * S), r - 3 * S - p.width)); im.alpha_composite(p, (px, bar - p.height))
        text = names["class.bannerhost." + c]; size = 32; font = ImageFont.truetype(face, size)
        while font.getlength(text) > CW - 8 * S: size -= 1; font = ImageFont.truetype(face, size)
        d.text((x, bar + 22), text, font=font, fill=BRIGHT if top else STONE, anchor="mm"); d.text((x, bar + 51), ABOUT[c], font=small, fill=STONE, anchor="mm")
    im.save(root / f"docs/guide/img/{name}.png", optimize=True); print(name, im.size, edges)

draw("class-tree", WAR); draw("class-tree-magic", MAGIC)
