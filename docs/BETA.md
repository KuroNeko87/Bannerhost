# Beta 0.9

No new features. This version is about armies that last: real players, long-lived worlds, and mods that come and go.

## What was found and corrected

| Fault | In versions | Now |
|---|---|---|
| Loading a chunk or a world healed every soldier whose class adds health. A knight with 17 health came back with 25.5. Recruits lost some instead | All before 0.9 | Health is kept as it was saved |
| Things of a removed mod in a soldier's **pack** were lost for good. So was a vanilla item that carried something of such a mod. What he wore or held was always kept | All before 0.9 | Kept as they are, and given back when the mod returns |
| Trinkets were lost when Curios was removed | 0.8 | The same |
| A soldier given to another player went on following his old owner | All before 0.9 | He stands guard where he is |

## Real players

A dedicated server and two real games on one computer, joined over the network, with real key presses and mouse clicks. 28 of 28:

- Hiring from a board, and the other player sees the recruit
- One soldier's equipment is open for one player at a time
- G, and Alt with the number of a squad, while the hand keeps the horn
- Lending a squad with two clicks, taking command of it, following over 25 blocks, into the Nether and back
- The owner leaves and returns. Meanwhile the other player still commands what he was lent
- `/bannerhost give` and `accept` without operator rights. Nobody can give what is not his or accept what was not offered
- Rights taken back

Several people on one server over the internet have not played it yet.

## Worlds of earlier versions

Real worlds, made by 0.4.0, 0.5.0, 0.6.2, 0.7.1, 0.8.1 and 0.9.2, each with up to 13 soldiers of all classes. Every soldier is there once with his name, face, class, experience, service, health, equipment with damage and enchantments, pack, order, squad and commanders. Squads, rally point and board are the same too. The worlds are in `src/servertest/worlds`.

**Rule from here on:** whoever changes how soldiers are saved raises `Soldier.FORMAT`, reads all older formats, and adds a world of the last release to these tests.

## Mods that come and go

A world with seven soldiers full of modded weapons, armour, trinkets and items in their packs was opened without some mods, saved, and opened with all of them again:

| Removed | While it is away | When it is back |
|---|---|---|
| The RPG Series and Spell Engine | Mages act as militia, paladins as men at arms, rangers as archers | Everything as before |
| Better Combat | Ordinary swings | The same |
| Curios | No trinkets | The same |
| Numismatic Overhaul | Prices in gold only | The same |
| Epic Knights | Its equipment is missing | The same |
| Spartan Weaponry | Its weapons are missing | The same |
| All of them | Bannerhost alone | The same |

A soldier who dies or is dismissed while a mod is away cannot drop what this game does not know.

## Speed

Whole server tick, average of 400 ticks, one computer with two processor cores, Bannerhost alone:

| Soldiers | Standing | Marching | Fighting as many again | Zombies against iron golems, same numbers |
|---|---|---|---|---|
| 10 | 0.9 ms | 1.3 ms | 1.9 ms | 1.8 ms |
| 25 | 1.0 ms | 1.1 ms | 2.2 ms | 2.1 ms |
| 50 | 1.3 ms | 1.5 ms | 3.2 ms | 3.3 ms |
| 100 | 1.9 ms | 2.3 ms | 5.6 ms | 6.0 ms |
| 200 | 3.2 ms | 4.0 ms | 9.9 ms | 10.9 ms |

An empty world took 0.5 ms. The goal of 100 fighting within 8 ms is met. A tick may take 50 ms.

## Large crowds, 0.9.2

At every question about friend or foe a soldier built the same text anew. In a crowd that was most of the work. Now he remembers it. Average of 300 ticks each, before and after on the same computer, one after the other:

| In formation, standing | 100 | 200 | 500 |
|---|---|---|---|
| 0.9.1 | 3.2 ms | 7.4 ms | 28.0 ms |
| 0.9.2 | 3.0 ms | 6.3 ms | 18.4 ms |
| Memory used for each tick, 0.9.1 | 1.2 MB | 3.6 MB | 17.4 MB |
| 0.9.2 | 0.5 MB | 1.2 MB | 3.1 MB |

Repeated runs differ by up to 15%, so the gain below 200 is within the noise, except for the memory. With 500, single ticks still take about 100 ms, mostly for finding ways and for Minecraft's own collisions. A further change, sharing the question among neighbours, brought nothing measurable and was left out.

## The pack

Tested beside the 1.21.1 pack as it was on 2026-12-30, results in [PHASE2.md](PHASE2.md). The suite says nothing about FTB claims: what a claim allows soldiers has not been tried. Bannerhost does not ask FTB Teams, or Minecraft's own teams, who is friends with whom. Allies are decided by owner, faction and `/bannerhost diplomacy`.

## Known limits

- Soldiers keep no chunks loaded. A patrol or garrison far from everybody pauses.
- Epic Knights' heavy crossbow is not supported.
- Spells outside the [list](INTEGRATIONS.md#spells-that-have-been-cast-by-soldiers) are not used by any class.
- In narrow country a flank attack may not get round, and the wing attacks from where it is after 20 seconds.
- The balance has not been judged in a long game yet.
