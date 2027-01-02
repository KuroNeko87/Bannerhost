# Guide for modpack makers

Bannerhost needs nothing but NeoForge. It uses what your pack has and leaves out what it does not have. Nothing has to be configured to begin.

## What to decide first

| Question | Where |
|---|---|
| May soldiers' equipment be bought, or must players make it? | `sell_equipment` in the [settings](SETTINGS.md), see [packs balanced around forging](../INTEGRATIONS.md#packs-balanced-around-forging) |
| How many soldiers per player? | `max_soldiers_per_player`, 100 as delivered. What a server can bear is in [BETA.md](../BETA.md) |
| Gold or coins? | With Numismatic Overhaul both work, `numismatic_bronze_per_nugget` is the rate |
| How hard should bosses be for an army? | Entity tag `bannerhost:bosses` with `boss_damage_multiplier`, and `crowd_damage_falloff` for everybody |
| Do kills by soldiers count for the player? | Section `kill_rewards`, all off as delivered |

## What to change where

All of it is data, and there is a [complete datapack to copy](../examples/README.md) that is loaded by a real server in the tests.

| To change | File or tag | Read |
|---|---|---|
| Classes, what they may hold and do | `military_class` | [CLASSES.md](../CLASSES.md#for-pack-makers) |
| Promotions and prices | `promotion` | [Examples](../examples/README.md) |
| Equipment for sale | `loadout` | [Examples](../examples/README.md) |
| Ranks | `military_rank` | [CLASSES.md](../CLASSES.md#ranks) |
| Recruits, and who comes to which board | `recruitment`, `recruitment_pool` | [RECRUITMENT.md](../RECRUITMENT.md#for-pack-makers) |
| Courage | `morale/default.json` | [MORALE.md](../MORALE.md) |
| Spells of casters | `military_class`, with Spell Engine | [INTEGRATIONS.md](../INTEGRATIONS.md#in-a-class-file) |
| Outposts and halls | `worldgen`, biome tags `bannerhost:has_structure/...` | [RECRUITMENT.md](../RECRUITMENT.md#places-in-the-world) |
| Material of the board | Item tags `bannerhost:recruitment_board/frame`, `notices`, `seal` | |
| Weapons that classes accept | Item tags `bannerhost:one_handed`, `two_handed`, `polearms`, `halberds`, `bows`, `crossbows` | [CLASSES.md](../CLASSES.md) |
| Monsters that attack soldiers or never do | Entity tags `bannerhost:attacks_soldiers`, `ignores_soldiers`, or the section `monsters` | [COMPATIBILITY.md](../COMPATIBILITY.md#modded-monsters) |
| Horn calls | A resource pack | [SOUNDS.md](../SOUNDS.md) |

A file that cannot be read is named in the log with the reason, and the rest is loaded. After a change use `/reload`.

## Advancements and quests

The advancements are data like the rest, and three triggers let you ask for armies, victories and deeds of your own: [ADVANCEMENTS.md](../ADVANCEMENTS.md#for-modpack-makers). Quest mods that understand advancements can use them too.

## Things to know

- **Versions.** Spell Engine, Better Combat, Curios and Numismatic Overhaul are used only in the versions listed in [INTEGRATIONS.md](../INTEGRATIONS.md). With others Bannerhost runs without them and says so in the log.
- **Mods removed later.** Soldiers survive. A class whose mod is missing acts as its `fallback`. Equipment of the missing mod is kept and comes back with it.
- **Your own files.** Give classes and the like a namespace of your own. If you rename one later, soldiers who have it act as militia.
- **Several players.** Without `/bannerhost diplomacy` the owner decides who is friend or foe. FTB Teams and Minecraft's teams are not read.
- **Updating.** From 0.9 on, worlds go forward without loss. Make a backup all the same, and do not go back to an older version with the same world.

## To report a fault

Send the version of Bannerhost, `latest.log`, and what the soldier was doing. The log names at the start which other mods Bannerhost has recognised.
