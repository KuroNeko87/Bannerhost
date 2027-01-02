#!/usr/bin/env python3
"""Makes the pages of the GitHub wiki out of the documents, so that every text exists once.

python3 tools/wiki.py            writes build/wiki
python3 tools/wiki.py --publish  clones the wiki, replaces its pages and pushes. The wiki needs a first page made on the website."""
import pathlib, re, shutil, subprocess, sys
root = pathlib.Path(__file__).resolve().parent.parent; out = root / "build/wiki"
repo = "https://github.com/KuroNeko87/Bannerhost"; branch = "main"
PAGES = {  # page: (document, title in the sidebar)
    "Player-Guide": ("docs/guide/PLAYER_GUIDE.md", "Player guide"), "Recruitment": ("docs/RECRUITMENT.md", "Recruitment"), "Classes-and-Ranks": ("docs/CLASSES.md", "Classes and ranks"),
    "Morale": ("docs/MORALE.md", "Morale"), "Advancements": ("docs/ADVANCEMENTS.md", "Advancements"), "Squads-and-Army": ("docs/ARMY.md", "Squads and army"), "Prices": ("docs/guide/PRICES.md", "Prices"), "Other-Mods": ("docs/INTEGRATIONS.md", "Other mods"),
    "Settings": ("docs/guide/SETTINGS.md", "Settings"), "Modpack-Guide": ("docs/guide/MODPACK_GUIDE.md", "Guide for modpacks"), "Example-Datapack": ("docs/examples/README.md", "Example datapack"),
    "Compatibility": ("docs/COMPATIBILITY.md", "Compatibility"), "Horn-Calls": ("docs/SOUNDS.md", "Horn calls"), "Changes": ("CHANGELOG.md", "Changes")}
GROUPS = {"Playing": ["Player-Guide", "Recruitment", "Classes-and-Ranks", "Squads-and-Army", "Morale", "Advancements", "Prices", "Other-Mods"], "Servers and modpacks": ["Settings", "Modpack-Guide", "Example-Datapack", "Compatibility", "Horn-Calls"], "About": ["Changes"]}
where = {(root / f).resolve(): p for p, (f, _) in PAGES.items()}; wrong = []

def picture(name, alt, width):
    if not (root / f"docs/branding/{name}.png").exists(): wrong.append(f"docs/branding/{name}.png"); return ""
    return f'<p align="center"><img src="https://raw.githubusercontent.com/KuroNeko87/Bannerhost/{branch}/docs/branding/{name}.png" alt="{alt}" width="{width}"></p>\n\n'

def page(name, file):
    src = root / file; text = src.read_text(encoding="utf-8")
    def link(m):
        bang, label, target = m.groups()
        if re.match(r"[a-z]+:", target) or target.startswith("#"): return m.group(0)
        path, _, part = target.partition("#"); full = (src.parent / path).resolve()
        if not full.exists(): wrong.append(f"{file}: {target}"); return m.group(0)
        rel = full.relative_to(root).as_posix()
        if bang: return f"![{label}](https://raw.githubusercontent.com/KuroNeko87/Bannerhost/{branch}/{rel})"
        if full in where: return f"[{label}]({where[full]}{'#' + part if part else ''})"
        return f"[{label}]({repo}/{'tree' if full.is_dir() else 'blob'}/{branch}/{rel}{'#' + part if part else ''})"
    text = re.sub(r"(!?)\[([^\]]*)\]\(([^)\s]+)\)", link, text)
    text = re.sub(r"\A# .*\n+", "", text)  # the wiki shows the name of the page by itself
    return picture(name.lower(), PAGES[name][1], 900) + text

if out.exists(): shutil.rmtree(out)
out.mkdir(parents=True)
for p, (f, _) in PAGES.items(): (out / f"{p}.md").write_text(page(p, f), encoding="utf-8")
(out / "Home.md").write_text(picture("logo", "Bannerhost", 800) + f"""**Raise, equip and lead a host of soldiers under your banner.** For Minecraft 1.21.1 and NeoForge.

![Knights with shields in front, pikemen behind them and archers on the crest of the hill, at sunset](https://raw.githubusercontent.com/KuroNeko87/Bannerhost/{branch}/docs/guide/img/army.jpg)

## What is Bannerhost?

Bannerhost lets you lead an army of people, not summoned creatures. You hire them from a recruitment board, and they walk to you. They have names, learn a trade, lose their nerve and find it again. When one dies, he is gone.

It needs no other mod. If you play with magic or weapon mods, your soldiers can use many of them too.

![The squad screen](https://raw.githubusercontent.com/KuroNeko87/Bannerhost/{branch}/docs/guide/img/squad-screen.png)

**New here?** Begin with the [player guide](Player-Guide). It leads from the first recruit to an army.

| | |
|---|---|
| [Recruitment](Recruitment) | Boards, outposts and muster halls |
| [Classes and ranks](Classes-and-Ranks) | From recruit to knight, marksman or halberdier |
| [Squads and army](Squads-and-Army) | Patrols, garrisons, sharing command with friends |
| [Morale](Morale) | Why soldiers run, and how to stop them |
| [Advancements](Advancements) | From the first recruit to The Full Host |
| [Prices](Prices) | Every promotion, recruit and set of equipment |
| [Other mods](Other-Mods) | Mages, trinkets, coins, more weapons |
| [Settings](Settings), [guide for modpacks](Modpack-Guide) | For servers and packs |

{picture("divider", "", 800)}## Where it comes from

> I remember playing Mine & Blade for 1.2.5 and enjoying it, then seeing Nerd-Boy working on Mine & Blade: Commander. I was super excited about it as a Mount & Blade fan, but Minecraft kept advancing and that idea was forgotten.
>
> KuroNeko87

![Mine & Blade: Battlegear in Minecraft 1.2.5](battlegear-1.2.5.jpg)

*My own world on 31 May 2012: Minecraft 1.2.5 with Mine & Blade: Battlegear, its knight's armor, shield and extra weapon slots.*

![Shields, axes, maces and spears for Battlegear](battlegear-textures.png)

*I even made a texture pack for it, so that the mod would fit well with the Isabella resource pack.*

Bannerhost picks that idea up again. It is written from scratch and contains none of the original's code or art, but it keeps many of its rules. [This list]({repo}/blob/{branch}/docs/ORIGINAL.md) shows what stayed, what changed and why. The branching soldier classes were inspired by the troop trees of *Mount & Blade: Warband* and its mod Floris.

## Why the name?

*Host* is an old word for an army. A bannerhost is the one that gathers under your banner.

{picture("divider", "", 800)}Something is wrong? [Report it]({repo}/issues) with the version, `latest.log` and what your soldiers were doing.

By KuroNeko87. Inspired by *Mine & Blade: Commander* by Nerd-Boy.
""", encoding="utf-8")
(out / "_Sidebar.md").write_text("**[Home](Home)**\n\n" + "\n".join(f"**{g}**\n\n" + "\n".join(f"- [{PAGES[p][1]}]({p})" for p in l) + "\n" for g, l in GROUPS.items()), encoding="utf-8")
(out / "_Footer.md").write_text(f"Written from the documents in the [repository]({repo}/tree/{branch}/docs). Please suggest changes there. GPL-3.0-only.\n", encoding="utf-8")
shutil.copy(root / "docs/guide/img/battlegear-1.2.5.jpg", out)  # battlegear-textures.png is kept in the wiki alone
if wrong: sys.exit("Broken links:\n" + "\n".join(wrong))
print(len(list(out.glob("*.md"))), "pages in", out.relative_to(root))
if "--publish" in sys.argv:
    wiki = root / "build/wiki-repository"
    if not wiki.exists(): subprocess.run(["git", "clone", repo + ".wiki.git", str(wiki)], check=True)
    else: subprocess.run(["git", "-C", str(wiki), "pull", "--ff-only"], check=True)
    for key in ("user.name", "user.email"):  # a clone knows only the identity of the computer
        me = subprocess.run(["git", "-C", str(root), "config", key], capture_output=True, text=True).stdout.strip()
        if me: subprocess.run(["git", "-C", str(wiki), "config", key, me], check=True)
    for f in out.iterdir(): shutil.copy(f, wiki / f.name)
    subprocess.run(["git", "-C", str(wiki), "add", "-A"], check=True)
    if subprocess.run(["git", "-C", str(wiki), "diff", "--cached", "--quiet"]).returncode: subprocess.run(["git", "-C", str(wiki), "commit", "-m", "Pages from the documents"], check=True); subprocess.run(["git", "-C", str(wiki), "push"], check=True)
