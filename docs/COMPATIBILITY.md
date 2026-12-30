# Compatibility findings

What is delivered for 1.21.1 is in [INTEGRATIONS.md](INTEGRATIONS.md). This page keeps what was found out on the way.

"Tested" means it ran on a Forge server with a soldier. "Read" means it comes from source code or the jar and has not been run.

## Epic Knights

Installed in the target pack: the six mods below and Swappable Helms 1.0. All jars were available and loaded together with Bannerhost.

| Mod | Weapons | Armour pieces | Shields | Ranged | Weapons with armour piercing |
|---|---|---|---|---|---|
| Epic Knights 10.15 | 228 | 70 | 100 | 2 | 100 |
| Addon 2.6 | 58 | 290 | 1 | 0 | 9 |
| Antique Legacy 1.13 | 20 | 84 | 5 | 0 | 0 |
| Dark Ages 1.1 | 22 | 104 | 0 | 0 | 0 |
| Slavic Armory 2.1 | 5 | 54 | 0 | 0 | 0 |
| Open Helms 1.3 | 0 | 58 | 0 | 0 | 0 |

| Feature | For a soldier | Evidence |
|---|---|---|
| Attack damage, speed, armour, toughness | Work like for a player | Tested |
| Armour piercing | Works | Tested with a warhammer and an estoc |
| Better Combat data | Epic Knights and three add-ons bring their own. Dark Ages brings none; Better Combat guesses most of it and 5 blades have no data | Tested |
| Shields | Raised and stop arrows | Tested with a heater shield |
| Longbow | Shoots, with vanilla damage | Tested. Its own power is not used yet |
| Silver damage, bleeding, unhorsing | Should work, they accept any living attacker | Read |
| Two-handed penalty, shield weight | Do not apply. They run only in a player's inventory | Read |
| Heavy crossbow | Needs its own action, planned with crossbows | Read |
| Lance charge, planting a pavise | Player only | Read |
| Swappable Helms | Client-side key for the player's own helmet. Open Helms are separate items, so soldiers can wear either version | Read |

What this means:

- Better Combat decides whether a weapon is two-handed. Epic Knights also has a "hand and a half" rating, which Better Combat treats inconsistently.
- Without Better Combat, two-handedness has to come from a Bannerhost item tag. This is open.
- A soldier never pays Epic Knights' penalty for a two-handed weapon beside a shield, because Bannerhost lowers the shield instead.
- A dedicated module is needed for bow and crossbow strength and for raising and lowering visors. Everything else works through ordinary equipment.

## Modded monsters

Any modded monster with Minecraft's ordinary player goal hunts soldiers without an adapter. Others can be added or excluded by tag or setting, see [PHASE1.md](PHASE1.md).

| Mod | Result | Evidence |
|---|---|---|
| Dwarfs' Tyranny 1.0.9 | Villager, king, guard, blacksmith and innkeeper hunt soldiers. The jeweler does not | Tested on a server |
| Villagers Reborn 1.0.9b, Villager Patrols 1.0.3 | They replace Minecraft's illagers and villagers by their own. The replacements hunt soldiers like the originals. Village guards, knights, elves and dwarves leave him alone | Tested on a server |
| Bones Uprising | Skeleton warrior, guard and archer hunt soldiers | Full pack |
| Savage and Ravage | They hunt soldiers. The creepie, a small creeper, now follows the creeper setting. The executioner disappeared before it could be judged | Full pack, creepie corrected afterwards |
| Alex's Mobs | Centipede, mimicube, guster and straddler hunt soldiers. Bone serpent, crimson mosquito, warped mosco, void worm, farseer, skreecher, murmur and others have their own targeting code. The rocky roller did not hunt within 10 seconds | Full pack |
| Dungeon Denizens, Dungeons2 | Orcs, ghouls, skeletons, jellies, gargoyles and most others hunt soldiers. Mimics, animated armor, violet fungus and shrieker do not. The grave zombies and the stone colossus did not hunt within 10 seconds | Full pack |
| Dungeon Now Loading | Hollow, spawner carrier and garhold hunt soldiers. The bosses, scuttle and ballista golem do not | Full pack |
| Hybrid Aquatic | Karkinos and karcinogen hunt soldiers. Karcinoma and beakling did not within 10 seconds | Full pack |
| Thermal | Basalz, blizz and blitz hunt soldiers | Full pack |
| Ancient Remnants | Not judged | |

In the full pack 192 kinds were tried: 117 hunt soldiers through the added goal, 3 by themselves, 2 neutral ones and 53 with their own targeting code leave him alone, 10 did not hunt within 10 seconds (the creeper by design), 7 disappeared early. Monsters with their own code still fight back when struck. A pack can add them with `also_attack` or the tag `bannerhost:attacks_soldiers`.

## Kills, bounties, loot and progression

Kill credit in most mods goes to the entity that dealt the blow. A soldier is not a player and not an owned pet, so its kills give the owner nothing by default.

| Pack mod | What a soldier's kill does | Evidence |
|---|---|---|
| Vanilla experience and player-only loot | Nothing drops unless a player hit the monster in the last 5 seconds | Read |
| Puffish Skills 0.19.2, base of the RPG skill trees | No skill experience. Only players and owned pets count | Read, same version |
| **Bountiful** 6.0.4 | By itself it completes kill bounties of every player within 12 blocks, whoever made the kill. **Kills by soldiers alone no longer count**, kills a player took part in do. Setting `bountiful_nearby_players` | Tested with the installed jar and a real bounty |
| **Dungeon Difficulty** 3.8.0 | The pack's settings match every living entity. It adds saved attribute modifiers, once for each dimension the creature is seen in. A soldier would keep extra health, armour and damage | Tested with the installed jar and the pack's settings: soldiers now refuse these modifiers |
| EntityLootDrops 2.9.5 | The pack's global list is empty | Pack settings |
| Weapon Leveling 3.2.0, Extra Bounties, Lootr | Not examined yet | |

Decisions that follow:

- Soldiers refuse these modifiers. Setting base attributes at recruitment is not enough, because the modifiers are separate and can also arrive later. The setting `refused_modifiers` can allow them.
- Bounty credit is withheld by one optional mixin on Bountiful's death handler, listed only for tested versions. It contains no Bountiful code and changes nothing else.
