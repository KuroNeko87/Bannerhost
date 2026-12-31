# Roadmap to 1.0

Approved on 2026-12-29. The scope of 1.0 is frozen: new ideas go to the list at the end, not into a milestone.

**Goal of 1.0:** a complete, polished way to recruit, promote and command soldiers, alone or in a modpack, without micromanagement. A world started with the beta keeps working.

A milestone is finished when all its criteria are met and recorded, with the test that shows it. Automatic tests run during development. The maintainer plays once per milestone, not after every change.

## 0.5 Tactics

State: built, all automatic criteria met on 2026-12-29. Open: playing by hand.

| Criterion | Shown by |
|---|---|
| Militia can become archers, archers longbowmen or crossbowmen. All three can be equipped, and archers hired | Server tests, client pictures |
| Bow and crossbow skill is set in the class files: damage, drawing time, spread, range | Server tests at several distances |
| On a retreat archers and casters cover the others and then follow | Server tests |
| A squad can attack from the side, several squads from several sides at the same moment | Server tests |
| All earlier tests still pass | Complete suite |

## 0.6 The class tree, ranks and morale

State: built, finished on 2026-12-29. Flight and rallying confirmed by hand in the full 1.21.1 pack.

| Criterion | Shown by |
|---|---|
| A path leads from the Recruit to every class. Infantry and ranged branches, heavy and assault infantry, pikes and halberds with roles of their own | Server tests, [CLASSES.md](CLASSES.md) |
| Veteran and Elite ranks, earned by lifetime service that promotions do not spend | Server tests |
| Soldiers of earlier versions keep identity, class, equipment and experience | Server test with the old save format |
| Ranks mainly improve morale, discipline, cohesion and proficiency | Data |
| Boards offer recruits, muster halls sometimes trained men and veterans | Server tests |
| Soldiers have morale that depends on comrades, enemies, losses, wounds, rank and their commander. They waver, break, flee and can be rallied | Server tests, [MORALE.md](MORALE.md) |
| Every influence and threshold can be set, and morale can be switched off | Data, server tests with changed settings |
| The Sellsword's leap and his blows that ignore armour | Server tests |
| Every rule of the original is listed as kept, changed or left out, with the reason | [ORIGINAL.md](ORIGINAL.md) |
| A victory has its horn call | Server and client tests |

## 0.7 Army management

State: built, all automatic criteria met on 2026-12-29. The squad screen was seen by hand in the full pack, and the way on to 0.8 approved.

| Criterion | Shown by |
|---|---|
| A roster screen shows every soldier with class, health, squad, order and place, and gives access to equipment and promotion | Client pictures, server tests |
| Squads are persistent control groups with names and quick keys | Server tests over a restart |
| Squads patrol a route and garrison a place without being told again, also after a restart and after their chunks were unloaded | Server tests |
| Other players can be given command of single squads, with rights that the owner chooses and can take back | Server tests with several players |
| All of it works without a command line | Play by hand, [ARMY.md](ARMY.md) |

## 0.8 Integrations

State: built, all automatic criteria met on 2026-12-30. Open: playing by hand in the full pack.

| Criterion | Shown by |
|---|---|
| Battlemages, healers and paladins of the RPG Series can be recruited and promoted, fight with their spells, and fall back to an ordinary class when the mods are missing | Tests with and without the mods, in the full pack |
| Every spell that a delivered class uses has been cast by a soldier in a test. Other spells stay candidates | [List of tested spells](INTEGRATIONS.md#spells-that-have-been-cast-by-soldiers) |
| Other mods extend the class tree by branches in data files that only load with the mod: Epic Knights and Spartan Weaponry for equipment, the RPG Series for magic, healing and further shooting | Tests with and without the mods |
| Curios on soldiers count and survive saving | Server tests |
| One currency mod can pay for recruits, promotions and equipment | Transaction and crash tests |
| Two-handed weapons are recognised without Better Combat | Server tests |
| Recruitment pools, prices, equipment rules and tactics can be changed in data or settings, and each has an example | [Example datapack](examples/README.md), loaded in a test |

## 0.9 Beta

State: built, all automatic criteria met on 2026-12-30, see [BETA.md](BETA.md). The automatic run in the full pack on a real computer is done, and 0.9.1 corrects what it found. Open: several people playing together, and the balance of a longer game.

No new features.

| Criterion | Shown by |
|---|---|
| Two or more real players on a dedicated server: hiring, transfer of ownership, command rights, squads, travel | Play by hand |
| Soldiers from worlds of 0.4 and later load without loss. From here on every change of the save format comes with a migration and a test | Saved worlds of earlier versions |
| Each supported mod can be added and removed without losing soldiers | Server tests |
| Complete suite alone, with the supported mods, and in the full pack | Test reports |
| 10, 25, 50, 100 and 200 soldiers measured standing, marching and fighting. 100 fighting within 8 ms is the goal, not a condition | Published figures |
| Balance judged after a longer game in the pack | Play by hand |

## 1.0 Release

| Criterion | Shown by |
|---|---|
| Wiki with player guide, class and equipment reference, settings, and a guide for modpack makers. **Written in [guide](guide/PLAYER_GUIDE.md) on 2026-12-30**, pictures and the wiki itself are missing | Published pages |
| No known fault that loses soldiers, equipment or worlds. All other known faults are listed | Issue list |
| License questions settled, sources and credits complete | [LICENSING.md](LICENSING.md), [THIRD_PARTY.md](THIRD_PARTY.md) |
| Release pages, change log and jar built from a tagged revision | Release |

Confirmed on 2026-12-30: the scope stays as it is. Priorities up to the release are speed and stability, several real players, safe worlds, compatibility, guides and wiki, and one last run of all tests on the release candidate. The API for other mods is made on a branch of its own and is no part of 1.0.

## After 1.0

Wages, food upkeep and further supply systems are planned for 1.1. Later: cavalry, for example as a branch from Man at Arms, siege warfare, NPC kingdoms and armies, Iron's Spells, Ars Nouveau and other magic mods, further currency mods, recruiters, training grounds, archery ranges and academies.
