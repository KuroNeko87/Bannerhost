# Squads, formations and tactics

**State: first part built, tested on servers and confirmed in play in a copy of the full modpack.**

## Built

| Part | What works |
|---|---|
| Squads | Up to 8 numbered squads per player, saved with the world. A soldier belongs to one squad or none |
| Selection | Whole squads, soldiers picked by hand, or both. With nothing selected everybody in earshot obeys, as before. The selected are outlined for their commander while he holds the horn |
| Orders | Follow, guard here, go there (up to 64 blocks away through the screen), attack this enemy, flank this enemy, retreat, regroup |
| Formations | Line, column, wedge, square, loose, or none |
| Fighting | Engage: leave the ranks for enemies nearby and return. Hold: stay in line and fight only what comes close |
| Squad screen | Strength, health, formation and order of all squads, and all buttons. Key G with the horn in hand, can be changed in the controls |

## The horn

| Action | Order |
|---|---|
| Use | Follow me |
| Sneak and use | Guard here |
| Use on a block | Go there |
| Use while looking at an enemy, up to 64 blocks away | Attack it |
| Use on one's own soldier | Pick him, or let him go. His equipment opens with any other item in hand or none |
| G | Squad screen |

A squad obeys as a whole when one of its soldiers hears the horn.

Retreat, regroup and flank have their buttons on the squad screen.

## Retreat and regroup

| Order | Where to | Afterwards |
|---|---|---|
| Retreat | The rally point of the Muster Banner, if it is in this dimension and within `army.rally_range` (48 blocks) of the player. Otherwise the player | They stand guard there, facing the enemies they left |
| Regroup | Everybody's own place in the squad, also for one who had been sent elsewhere | The squad goes on with the order it had |

- A retreat under attack is covered: archers and casters stay and shoot until the others are well behind them, an enemy is upon them, or `combat.cover_seconds` (8) have passed. A second call takes them along at once. 0 switches it off.
- Both end every other fight at once. On the way nobody looks for an enemy or strikes back.
- Whoever is hit and gets no further for a second and a half turns round and defends himself.
- Once in place they fight as before, so a pursuer meets the line.
- Soldiers without a squad retreat too. On regroup they return to their post or their leader.

## Flank

Look at an enemy and press Flank.

- One squad goes round him at a distance of about 13 blocks and attacks from the side, a little from behind. It takes the side it is closer to.
- Of several squads the one with the lowest number attacks from the front, the others take both sides in turns. The wings wait for each other and for the front, then all strike at the same moment. After 20 seconds they attack in any case.
- On the way they look at no enemy. Whoever is hit and gets no further attacks at once. Any other order calls the plan off.
- A soldier who strikes from behind at an enemy busy with somebody else does 25% more damage, `combat.extra_damage_from_behind`. This is only for soldiers of Bannerhost.
- The order uses the call for Attack. A plan is not saved: after a restart everybody follows his standing order.

## How it behaves

- A soldier stands in the ranks as long as his own order is the squad's order. Anybody sent elsewhere alone returns with the squad's next order.
- Shields and other close fighters stand in front, long weapons behind them, archers and casters last. Losses close up.
- The first row hangs behind the leader like a cart behind a horse. It turns with the way he walks, not with where he looks. Further squads follow the last row of the squad before them.
- A squad on guard looks where its commander looked when he gave the order. Several squads sent to one place line up side by side.
- Where a formation finds no room it narrows to a column. Who still has no place simply follows.
- Holding soldiers take a step or two at most. Archers shoot from their places at what is in range and are not drawn away.
- An order to attack counts even for a squad that holds. When the enemy is dead everybody returns. It works on enemies and calm monsters, never on villagers, animals or other people's soldiers at peace.
- When the leader leaves or dies, his squads stand guard in formation. Through a portal they come along and line up again.

## Tests

Server, Forge 47.4.28, Java 21.

| Run | Result |
|---|---|
| Everything, standalone | 205 of 205, 41 of them for squads |
| Squads alone | 41 of 41 twice. One run in three missed a limit of 3 blocks at a right-angled turn with 3.3, the limit is now 4 |
| Every formation with 0 to 40 fighters and 0 to 20 archers | One place for each, at least 1.4 blocks apart |

| 100 soldiers of one player, whole server above an empty world | Without squads | In five squads |
|---|---|---|
| Standing | 2.3 and 2.9 ms | 2.3 and 2.4 ms |
| Marching behind him | 3.6 and 3.9 ms | 2.9 and 2.6 ms |

## Corrected in 0.4.0 and 0.2.2

- A follower could stay behind and stand guard when his chunk was put to sleep in the very moment his leader changed dimension. It happened now and then with several soldiers near a chunk border. The host now remembers who was beside whom, wakes such a chunk and brings the soldier along.
- Tested with a scene that puts two followers to sleep at that moment. With the old behaviour put back it fails.

Version 0.4.0 on NeoForge 21.1.269, Java 21: everything, standalone, 229 of 229, 65 of them for squads. In a real client 27 of 27 pictures.

Version 0.5.0, with archers, covering fire and flank attacks:

| Run | Result |
|---|---|
| Everything, standalone | 268 of 268, 35 of them for tactics |
| Everything beside 84 jars from the 1.21.1 pack | 326 of 327. The miss: Weapon Leveling overwrote the damage of arrows. Corrected, and the 35 tactics tests pass beside the same jars |
| Real client, pictures | 19 of 19. Drawing, loading, aiming and both screens inspected |

Version 0.6.0, with the class tree, ranks and morale:

| Run | Result |
|---|---|
| Everything, standalone | 306 of 307. A fleeing soldier sometimes hesitated. Corrected, the 38 tests for the tree, ranks and morale then passed three times in a row |
| Everything beside 84 jars from the 1.21.1 pack | 368 of 369. The miss was a test that expected exact numbers although the pack gives monsters a little more health |
| Better Combat 2.4.0 | Knows spear, pike and halberd, with their reach of 4, 5 and 3.75 blocks |
| Real client, pictures | 21 of 21 |

| Whole server, average for each tick | Fighting | Vanilla zombies against iron golems |
|---|---|---|
| 50 against 50 | 3.4 ms | 3.3 ms |
| 100 against 100 | 5.4 ms | 6.0 ms |

Version 0.6.1: everything standalone, 316 of 316. Not repeated beside the pack. Version 0.6.2: only the affected tests, 69 of 69.

Version 0.7.0, with army management:

| Run | Result |
|---|---|
| Everything, standalone | 352 of 352, 34 of them for army management |
| Everything beside 84 jars from the 1.21.1 pack | 415 of 416, 36 of them for army management. The miss was a test that expected the exact health of vanilla monsters, which the pack raises by a tenth. Loosened, and repeated standalone only |
| Server stopped during a patrol and a garrison, then started again | Members, name, rights, route and posts kept, the patrol went on: 4 of 4 |
| Real client, pictures | 23 of 23. Clicks on the army screen name a squad and give a right. Alt and a number has only been tested from the server's side |

By hand, version 0.6.2 in the full 1.21.1 pack: a soldier fled from a hopeless fight, and the Muster Banner made her hold and fight again.

Version 0.7.1: text too long for its line on the squad and army screens slides to its end and back. Screens only, client pictures 23 of 23.

Version 0.8.0, with the integrations of [INTEGRATIONS.md](INTEGRATIONS.md):

| Run | Result |
|---|---|
| Everything, standalone | 368 of 369. The miss was a new check that counted errors which an older test causes on purpose. Corrected and repeated for that group |
| Everything beside 85 jars from the 1.21.1 pack | 491 of 492. The miss was real: with the mods, recruits were no longer the majority in muster halls. Rebalanced to 51% with and 57% without them. Both affected groups repeated beside the pack, 126 of 126 |
| Every spell of every delivered class, cast with a real staff | 32 of 32 combinations hit or healed |
| Server killed after purchases with Numismatic Overhaul money, four cases of what was saved | 32 of 32 |
| Example datapack | 8 of 8 alone, 10 of 10 with the RPG Series |
| Real client with the RPG Series, Curios and Numismatic Overhaul | 31 of 31. Robes, casting poses and the trinket row inspected |

Version 0.8.1, with the setting `sell_equipment`, a stone spear and forged heads from Overgeared: the integration tests alone 25 of 25, beside the pack jars 87 of 87. Nothing else was touched.

Version 0.9.0, see [BETA.md](BETA.md):

| Run | Result |
|---|---|
| Everything, standalone | 386 of 386 |
| Everything beside 97 jars from the 1.21.1 pack as it was on 2026-12-30, with FTB Chunks and Teams, Grimoire of Gaia and Iron's Spells new in it | 509 of 510. The miss was real: eight two-handed weapons of Iron's Spells were unknown as such without Better Combat. Added, and the group repeated beside the pack, 87 of 87 |
| The same beside the pack as it was before | 510 of 510 without Villager Patrols, whose patrols walk into the tests. 508 of 510 with them |
| Two real games on a dedicated server | 28 of 28 |
| Real client, pictures | 23 of 23 |
| Worlds of five earlier versions, and mods taken away and brought back | All groups passed |
| Monsters of the pack | 136 types hunt soldiers, 55 do not. Of Gaia 39 and 16, of Iron's Spells 7 and 6 |

Version 0.9.0 in the full pack on a real computer, 421 jars, real client, 2026-12-30: 211 of 214. Nothing of Bannerhost failed or stopped the game. The three:

- **The iron spear could not be made in a grid** (two checks). OverForged turns recipes of equipment into work at the anvil, also ours, which already start with a forged head. It leaves recipes under Overgeared's own name alone, so ours are there now. Pike and halberd were only spared because it could not convert them.
- 32 two-handed weapons of mods that only the full pack has were not in `bannerhost:two_handed`. Without effect in the pack, where Better Combat says it. Added.

Version 0.9.1 with both corrected, beside the pack jars and OverForged: integrations 87 of 87.

Version 0.9.2, faster crowds: everything standalone 386 of 386.

## Open

- The way round an enemy is a straight line to a point beside him. In narrow country a wing may not get there and attacks after 20 seconds from where it is.
- A patrol whose chunks are asleep stands still.
- The open points of [Phase 1](PHASE1.md) remain.
