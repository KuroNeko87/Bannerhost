#!/usr/bin/env python3
"""Writes docs/guide/PRICES.md from the data files. Run it after changing promotions, equipment or recruits."""
import json, pathlib
root = pathlib.Path(__file__).resolve().parent.parent; data = root / "src/main/resources/data/bannerhost"
lang = json.loads((root / "src/main/resources/assets/bannerhost/lang/en_us.json").read_text())
def files(kind): return {p.stem: json.loads(p.read_text()) for p in sorted((data / kind).glob("*.json"))}
def words(x): return x.replace("_", " ").capitalize()
def name(kind, id): ns, p = id.split(":"); return lang.get(f"{kind}.{ns}.{p}", words(p))
MODS = {"magistuarmory": "Epic Knights", "paladins": "Paladins & Priests", "wizards": "Wizards", "archers": "Archers", "spartan_weaponry_unofficial": "Spartan Weaponry"}
def item(x):
    if isinstance(x, dict): n = x.get("count", 1); return (f"{n} " if n > 1 else "") + item(x.get("id", x.get("item", "?")))
    if x.startswith("#"): return "any " + words(x.split(":")[1].split("/")[-1]).lower() + (" ingot" if "ingots/" in x else "")
    ns, p = x.split(":"); return lang.get(f"item.{ns}.{p}", words(p)).lower() if ns in ("minecraft", "bannerhost") else words(p).lower()
def mods(l): return ", ".join(dict.fromkeys(MODS[i.split(":")[0]] for i in l if isinstance(i, str) and i.split(":")[0] in MODS))
def cost(l):
    out = [f"{c['price']} gold" if c["type"] == "coins" else item(c) if "item" in c else ", ".join(item(i) for i in c["items"]) if "items" in c else f"{c.get('levels', '?')} levels" for c in l or []]
    return ", ".join(out) or "Nothing"
classes = files("military_class")
def needs(id):
    c = classes.get(id.split(":")[1]); return ", ".join(MODS.get(m, m) for m in c.get("required_mods", [])) if c else ""
o = ["# Prices", "", "Written from the data files by `tools/reference.py`. Prices in gold nuggets, 9 to an ingot. Packs can change all of it, so what the game shows counts.", "", "## Promotions", "", "| From | To | Experience | Price | Needs |", "|---|---|---|---|---|"]
for k, p in sorted(files("promotion").items(), key=lambda x: (x[1]["experience"], x[0])): o.append(f"| {name('class', p['from'])} | {name('class', p['to'])} | {p['experience']} | {cost(p.get('costs'))} | {needs(p['to'])} |")
o += ["", "## Recruits", "", "| Who | Brings | Price | Needs |", "|---|---|---|---|"]
for k, r in files("recruitment").items():
    who = name("class", r["class"]); s = r.get("service", 0)
    o.append(f"| {who}{f', {s} service' if s else ''} | {', '.join(item(i) for i in r.get('equipment', [])) or 'Nothing'} | {cost(r.get('costs'))} | {needs(r['class']) or mods(r.get('equipment', []))} |")
o += ["", "## Equipment", "", "Sold on the soldier's screen unless `sell_equipment` is off.", "", "| Set | For | Contains | Price | Needs |", "|---|---|---|---|---|"]
for k, l in files("loadout").items(): o.append(f"| {name('loadout', 'bannerhost:' + k)} | {', '.join(name('class', c) for c in l['classes'])} | {', '.join(item(i) for i in l['items'])} | {cost(l.get('costs'))} | {mods(l['items'])} |")
(root / "docs/guide/PRICES.md").write_text("\n".join(o) + "\n")
