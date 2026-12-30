# Phase 1: playable foundation

**State: closed on 2026-12-28. Built, played by hand and run in an isolated copy of the full modpack. What is missing or unproven is listed under Open.**

## Gate from Phase 0: passed

| Item | Result |
|---|---|
| Client with Bannerhost alone, Forge 47.4.32, Java 17 | 35 of 35 |
| Client with the full test mod set, Forge 47.4.32, Java 17 | 96 of 96. Swings, fireball, beam, healing and Epic Knights armour checked in pictures |
| Gradle build and server suite, Forge 47.4.32, Java 17 | Passed, 31 of 31 |

## Built

| Part | What works |
|---|---|
| Recruitment | A board lists named people with their own face, class, equipment and price. A recruit walks in from out of sight. See [RECRUITMENT.md](RECRUITMENT.md) |
| Outposts and muster halls | Generated on level, dry ground, each with its own kind of recruits |
| Rally point | The muster banner names a place where soldiers and new recruits gather |
| Looks | 16 original skins, kept for life |
| Payment | Nuggets, ingots and blocks with change, items and experience levels. Other currencies can add their own type |
| Classes | Militia, Man at Arms, Spearman, Knight, Sellsword, Pikeman, with equipment rules by tag |
| Promotion | 100 experience and 3 or 4 nuggets. The soldier stays the same individual |
| Loadouts | Equipment sets bought for materials and a small fee, defined in data |
| Equipment screen | Real slots, a pack of 9, orders, offers and dismissal |
| Orders | Follow, guard, go there, through the screen, the command horn or `/bannerhost order` |
| Target limits | Separate for melee, ranged and magic. Long weapons take half a place, wide targets offer more, corridors fewer |
| Monsters | Those that hunt players also hunt soldiers, ranked after all their other targets. See below |
| Roster | One file per world with standing, orders, diplomacy and the purchase journal |
| Other dimensions | Followers come with their leader. Guards stay. See below |
| Crowded targets | Soldiers without a place look for another enemy, help comrades or wait close by. See below |
| Settings | `config/bannerhost-server.toml`, a copy in the `serverconfig` folder of a world overrides it there |

## Tests

| Run | Result |
|---|---|
| Phase 1 checks alone | 44 of 44, three runs |
| Everything, standalone | 75 checks. 74 passed in the full run; the last one, a timing fault in the test itself, passes since it was corrected |
| Monster targeting alone | 28 of 28, four runs |
| Everything, standalone | 162 of 162 |
| Everything, with the client test's mod set, monster targeting and the client scenes included, rehearsed on a server | 171 of 171 |
| Monsters of Dwarfs' Tyranny 1.0.9 from the pack | 5 of 6 types hunt soldiers. The jeweler does not |
| With the pack's Dungeon Difficulty and its settings | A golem in the nether doubles its health, a soldier stays at 20 |
| Crash after a purchase, with nothing, only the player, only the world, or everything saved | 5 of 5 in each case, repeated with the board. Gold, recruit, promotion and equipment always agree |
| Dimensions, crowded targets and kill bounties with the real Bountiful 6.0.4 | 26 of 26 |
| Crash after a journey, with nothing, only one of the two dimensions, or everything saved | The soldier exists exactly once in each case |
| With 78 mods of the pack that could be used here, flat world | 245 of 246. The last one was a fault of the test and is corrected. 1,166 weapons and 1,040 pieces of armour work, 159 of 160 kinds of weapon strike (the other is a toy that does no damage) |
| The same 78 mods after the full pack run, flat world | 248 of 248 |
| The same mods, generated world with a real nether | 11 of 11 |
| Recruitment board, pools and rally point, with all other Phase 1 checks | 67 of 67, three runs |
| Outposts and hall placed in several directions, one recruit hired at each | 16 of 16 |
| Generated in worlds with real terrain | 16 of 16 places in two seeds stand on supported, level ground with a whole board |
| Everything, with the client test's mod set and the client scenes, rehearsed on a server | 212 of 212 |
| Everything, standalone, after the full pack run | 164 of 164 |
| 5,000 random clicks in the equipment screen | Nothing lost or doubled |

These server runs used Forge 47.4.28 and Java 21.

On the project owner's machine, with Forge 47.4.32, Java 17 and a real client:

| Run | Result |
|---|---|
| Gradle build and server suite | 103 of 103 |
| Client with Bannerhost alone | 110 of 110 |
| Client with the full test mod set | 171 of 171 |

The pictures of these client runs showed one fault the checks had missed: the soldier screen always said "Militia". The class name now travels with the screen. This is tested on servers (45 of 45 Phase 1 checks, 17 of 17 client scenes) and not yet seen on a real client.

### The full modpack

An isolated copy of the Adventure Edition, 428 mods, Forge 47.4.32, Java 17, real client. No crash and no Bannerhost error in the logs.

| Run | Result |
|---|---|
| Gradle build and server suite | 160 passed, 3 failed |
| Flat world, all weapons, armour, monsters and scenes | 242 passed, 5 failed |
| Generated world with the pack's terrain and a real nether | 10 passed, 1 failed |

| Failure | Cause | Now |
|---|---|---|
| Recruits missing, 121 of 286 kinds of weapon without a judgement | The test began before the new place was active, so its soldiers did not move yet | Tests wait for the place. Bannerhost itself also puts recruits and travellers only where creatures are active |
| A recruit "behind the board" | The test stopped watching while he was still walking round it | Test corrected |
| A class fallback loop "not refused" | Reloading data takes about 22 seconds with this pack, the test waited 10 | Test corrected |
| An iron sword gives 6.48 attack instead of 6 | Some pack mod adds 8 percent. Which one is not known | The test now names the source |
| One of 552 ground blocks under a hall has nothing below it | A small gap at the edge of the terrain | Accepted, only looks |

One real fault showed in the report without failing a test: the creepie of Savage and Ravage, a small creeper, hunted soldiers although creepers are off. The tag `bannerhost:creepers` puts such monsters under the creeper setting.

These corrections are tested on servers. The full pack has not been run again with them. It is due at the next milestone.

What the run showed: 1,557 weapons give usable values and 1,498 pieces of armour can be worn and are drawn. All six outposts and halls examined stand with a whole board. A recruit followed his commander into the real nether. 50 idle soldiers add 0.8 ms per tick, 50 against 50 adds 4.8 ms, on top of the pack's own 21.3 ms.

### How the crash protection works

Minecraft writes players and chunks at different moments. Each purchase is therefore written to the host file at once, and the player's own data carries a mark. After a crash the player's file decides whether the price was paid. Then the soldier is brought into line: created, removed, promoted or put back.

Moving items by hand between player and soldier has the same small crash window as any chest in Minecraft.

### Speed

Whole server in milliseconds per tick, average, open ground.

| Scene | Phase 0 | Phase 1 |
|---|---|---|
| 100 soldiers idle | 6.1 | 5.2 |
| 100 soldiers marching | 7.0 | 6.7 |
| 100 against 100 | 12.6 | 11.3 |
| 200 against 200 | 18.9 | 16.8 |

With crowded targets handled and followers changing dimension: 100 idle 5.0, 100 marching 5.3, 100 against 100 8.9.

In the Phase 1 battles the target limits keep some soldiers out of the fight, so the last two rows are not a pure gain in speed.

## Followers and other dimensions

Whoever follows a player and was within 24 blocks when he left comes after him, one by one, however he travelled. The place must be solid, dry, away from lava and fire, and have a way to him.

| Situation | What happens |
|---|---|
| Guards and soldiers without orders | Stay where they are. No soldier walks through a portal by accident |
| Too far away, switched off, or a forbidden dimension | The follower stands guard where he is |
| No safe place within 13 seconds | The same |
| The leader dies or logs out | The same |
| A crash just after the journey | The soldier exists once, where he went, with his gear |

Settings in `army`: `followers_change_dimension`, `follower_travel_range`, `forbidden_dimensions`. While his leader is elsewhere a follower chases no further than `chase_distance` from where he last saw him.

## Crowded targets

A soldier who sees an enemy without a free place at it takes the first of these that fits:

1. Another enemy with a free place. One that attacks a comrade counts as nearer, most of all when the comrade is badly hurt.
2. A waiting place round the enemy: close behind the first line for swords and pikes, about 9 blocks away and with a clear shot for archers and casters. A place that becomes free is taken at once.
3. Where he stands, if his orders do not let him go there.

A soldier who cannot reach his enemy gives up the place after a few seconds and leaves that enemy alone for 5 seconds. Nobody changes a target he can fight. New waiting places are limited to 6 per tick for the whole server. `Soldier.standby` is where squads and formations will put their own positions.

## Monsters against soldiers

A monster that hunts players in the ordinary way gets one more target goal when it is loaded. The goal has the lowest rank and reuses the range, sight and conditions of the monster's own player goal. No existing goal is changed or removed.

| Creature | Behaviour toward a soldier who did nothing |
|---|---|
| Zombies, skeletons, illagers, slimes and similar | Attack. Players, villagers and golems they can see come first |
| Spiders | Attack in the dark only, as with players |
| Witches | Attack, through the tag `bannerhost:attacks_soldiers` |
| Creepers, and modded ones in the tag `bannerhost:creepers` | Ignore soldiers unless `creepers_attack_soldiers` is on |
| Endermen, zombified piglins, wolves, golems | Leave him alone. Soldiers no longer attack calm endermen or zombified piglins either |
| Monsters with their own targeting code, modded or not (shulker, phantom, guardian and others) | Left alone. The tag or `also_attack` can add them |
| Creatures with a brain instead of goals (piglin, hoglin, zoglin, warden) | Unchanged, and cannot be added by tag or setting |

Settings are in the section `monsters`: `attack_soldiers`, `creepers_attack_soldiers`, `also_attack` and `never_attack`. The lists take entity types and `#tags`. The tag `bannerhost:ignores_soldiers` and `never_attack` win over everything else.

A monster that hunts a soldier turns to a player or villager who comes into view. One that was struck by a soldier fights back as usual.

A monster whose own conditions can only judge players simply does not hunt soldiers.

Cost: 200 zombies take 5.4 ms per tick without the goal and 5.5 ms with it when there are no soldiers, and 7.2 and 7.3 ms with 100 soldiers out of reach. That is within the noise of the measurement (four runs each, balanced order).

## Open

- Playing by hand: the board, its screen, the skins and a promotion have been seen in a real game and work. Still to be judged: orders by horn, the rally point and the feel of a night fight.
- Ownership transfer between players (`/bannerhost give` and `accept`) was tested with two real games in 0.9, see [BETA.md](BETA.md). `/bannerhost commander` was not.
- 121 of the pack's 286 kinds of weapon have not been seen striking in the full pack. Their values are read correctly.
- In the full pack 53 kinds of monster have their own targeting code and ignore soldiers until struck, 9 more have our goal but did not hunt within 10 seconds, and 7 disappeared before they could be judged. See [COMPATIBILITY.md](COMPATIBILITY.md).
- Without Better Combat, two-handed weapons are not recognised as such.
- After a crash just after a journey, a player whose own file was not saved wakes up in the old dimension, while his soldiers are in the new one.

## Not in Phase 1

Squads, formations, morale, the full management screens, currency mods, NPC factions, and dedicated modules for Epic Knights, Curios or further RPG class mods.
