# Phase 1: playable foundation

**State: built and tested on servers. One client test is open.**

## Gate from Phase 0: passed

| Item | Result |
|---|---|
| Client with Bannerhost alone, Forge 47.4.32, Java 17 | 35 of 35 |
| Client with the full test mod set, Forge 47.4.32, Java 17 | 96 of 96. Swings, fireball, beam, healing and Epic Knights armour checked in pictures |
| Gradle build and server suite, Forge 47.4.32, Java 17 | Passed, 31 of 31 |

## Built

| Part | What works |
|---|---|
| Recruitment | A muster banner recruits one militiaman for 2 gold nuggets. He is named and brings no equipment |
| Payment | Nuggets, ingots and blocks with change, items and experience levels. Other currencies can add their own type |
| Classes | Militia, Man at Arms, Spearman, Knight, Sellsword, Pikeman, with equipment rules by tag |
| Promotion | 100 experience and 3 or 4 nuggets. The soldier stays the same individual |
| Loadouts | Equipment sets bought for materials and a small fee, defined in data |
| Equipment screen | Real slots, a pack of 9, orders, offers and dismissal |
| Orders | Follow, guard, go there, through the screen, the command horn or `/bannerhost order` |
| Target limits | Separate for melee, ranged and magic. Long weapons take half a place, wide targets offer more, corridors fewer |
| Roster | One file per world with standing, orders, diplomacy and the purchase journal |
| Settings | `serverconfig/bannerhost-server.toml` in each world |

## Tests

| Run | Result |
|---|---|
| Phase 1 checks alone | 44 of 44, three runs |
| Everything, standalone | 75 checks. 74 passed in the full run; the last one, a timing fault in the test itself, passes since it was corrected |
| Everything, with the client test's mod set | 127 of 127 |
| With the pack's Dungeon Difficulty and its settings | A golem in the nether doubles its health, a soldier stays at 20 |
| Crash after a purchase, with nothing, only the player, only the world, or everything saved | 5 of 5 in each case. Gold, recruit, promotion and equipment always agree |
| 5,000 random clicks in the equipment screen | Nothing lost or doubled |

These server runs used Forge 47.4.28 and Java 21.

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

In the Phase 1 battles the target limits keep some soldiers out of the fight, so the last two rows are not a pure gain in speed.

## Open

- The soldier screen, the new item art and the orders on a real client.
- `/bannerhost commander`, `give` and `accept` have no automatic test yet.
- Monsters do not attack soldiers on their own. They fight back when struck.
- Soldiers without a place at a target wait where they are.
- The Sellsword's leap and armour-ignoring damage from the original are missing.
- Without Better Combat, two-handed weapons are not recognised as such.
- Bountiful still credits nearby players for soldiers' kills. This needs a small adapter.

## Not in Phase 1

Squads, formations, morale, the full management screens, currency mods, NPC factions, and dedicated modules for Epic Knights, Curios or further RPG class mods.
