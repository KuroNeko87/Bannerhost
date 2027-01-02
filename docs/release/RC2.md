# Release candidate 2

1.0.0-rc.2, built on 2026-12-31 for Minecraft 1.21.1 and NeoForge 21.1.269. Published on GitHub on 2027-01-01 as a test version. Replaced by [candidate 3](RC3.md). It replaces [candidate 1](RC1.md), in which an hour of war found two faults:

- Soldiers who had waited for a place at an enemy were never released from memory once their place in the world had been unloaded. After 38 minutes 667 of them were held.
- The roster kept the fallen and dismissed for ever, in the save file as well.

`bannerhost-1.21.1-1.0.0-rc.2.jar`, SHA-256 `2c5f2beeb6e1401cbef1b6edbdbbdcee9faed0a21556e6e6da511c526c147f89`

All of this with the very same file or its source, after the corrections:

| Check | Result |
|---|---|
| **An hour of real time with 100 soldiers of one player**, the finished file on a server | See below |
| Complete suite, Bannerhost alone | 387 of 387 |
| Complete suite beside the 1.21.1 pack, 104 mods | 511 of 511 |
| Beside the RPG Series, Better Combat, Curios, Numismatic Overhaul, Epic Knights and Spartan Weaponry | 86 of 86 |
| Worlds of 0.4.0, 0.5.0, 0.6.2, 0.7.1, 0.8.1 and 0.9.2 | 12 of 12 |
| Restart with squads, patrols and rights | 4 of 4 |
| Server killed while soldiers travel, four cases | 12 of 12 |
| Server killed while recruits, promotions and equipment are bought, four cases | 32 of 32 |
| Supported mods taken away and brought back | 36 of 36 |
| Two real games on a dedicated server | 31 of 31. Three were added after the candidate was built: both hire the same recruit in the same moment, and a march as the other player sees it |
| The same over a slow line: ping 250 to 350 ms, dropouts of 0.7 seconds | 31 of 31, twice. Soldiers on a march never jumped back on the other screen |
| Real client: screens, animations, horn calls | 23 of 23 |
| The guide's installation on an empty server with an ordinary world, nothing but this mod | Starts without errors, settings file where the guide says, outpost and hall found |

## The hour

Battles against 40 monsters, marches, formations, patrols, garrisons, journeys of 3,000 blocks and back, other players coming and going, casualties replaced by recruits. `gradlew runServer -PserverTest=endurance`.

| | Candidate 1, stopped after 38 minutes | Candidate 2, 60 minutes |
|---|---|---|
| Ticks a second | 19.99 | 20.00 |
| Tick, average and 99 of 100 | 3.3 ms, below 18 ms | 3.5 ms, below 17 ms |
| Memory after a collection | 213 MB, rising to 253 | 208 MB to 221, 212 at the end |
| Departed soldiers held in memory | 667 and rising | None, seen in a snapshot of the memory |
| Roster | 267 entries for 267 recruits | 194 for 365 |
| Lost on journeys | Nobody | Nobody. 10 journeys, 1,074 enemies slain |

In this run one of the test's six checks still counted its own guest players, whose connections the test had not closed. It is corrected, and a short run after that passes all six. An hour is not a week: a server that never restarts has not been tried.

## Not checked by a program

- How it looks and feels with two or more people: [MULTIPLAYER_TEST.md](MULTIPLAYER_TEST.md)
- The balance of a longer game, same page
- Installation by the guide alone, by somebody who has not seen the mod. The steps themselves work, except that NeoForge's own installer was not part of the test
