# Phase 2: squads and formations

**State: first part built, tested on servers and confirmed in play in a copy of the full modpack.**

## Built

| Part | What works |
|---|---|
| Squads | Up to 8 numbered squads per player, saved with the world. A soldier belongs to one squad or none |
| Selection | Whole squads, soldiers picked by hand, or both. With nothing selected everybody in earshot obeys, as before. The selected are outlined for their commander while he holds the horn |
| Orders | Follow, guard here, go there (up to 64 blocks away through the screen), attack this enemy |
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

## Corrected in 0.2.3

- Soldiers who had waited for a place at an enemy stayed in the server's memory after their place in the world had been unloaded, until the next restart.
- The roster kept every fallen or dismissed soldier for ever. Now they leave it after a day of the game.
- Tested: 206 of 206. Found in an hour-long run of the 1.21.1 version.

## Corrected in 0.2.2

- A follower could stay behind and stand guard when his chunk was put to sleep in the very moment his leader changed dimension. It happened now and then with several soldiers near a chunk border. The host now remembers who was beside whom, wakes such a chunk and brings the soldier along.
- Tested: a scene that puts two followers to sleep at that moment, on both versions.

## Corrected in 0.2.1

- After a crash that hit just as a soldier had followed through a portal, he could be put back before the area was loaded, and was lost. The recovery now waits until both places are loaded, looks for safe ground, and keeps the area loaded until he has arrived.
- Followers no longer lose patience while the other dimension is still loading.
- Tested: all four travel and all four purchase crash cases pass.

## Open

- The automatic full pack run has not been repeated with squads and the corrections from the last run.
- Squads belong to the owner. Other commanders can still order soldiers one by one or all together, not as squads.
- Coordination between squads, such as flanking or covering fire, morale and formation bonuses are not built.
- The open points of [Phase 1](PHASE1.md) remain, among them the Sellsword's missing abilities and untested transfers of ownership in multiplayer.
