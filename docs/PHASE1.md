# Phase 1: playable foundation

**State: waiting for the second half of the client test.** Everything else at the gate has passed.

## Gate

| Item | State |
|---|---|
| Client starts with Bannerhost alone | Passed, 35 of 35, Forge 47.4.32, Java 17 |
| Client starts with the optional mods and shows melee, projectile, beam and healing | To be run. The first attempt never started, because the launcher did not know the test instance yet |
| Gradle build with Forge 47.4.32 and Java 17 | Passed |
| Server regression suite on Forge 47.4.32 and Java 17 | Passed without optional mods, 31 of 31 |
| Server regression suite with the real Wizards, Paladins, Runes, Spartan and Epic Knights mods | Passed, 83 of 83, on Forge 47.4.28 and Java 21 |
| Optional mixin cannot affect standalone start | Passed on Forge 47.4.28 |
| Phase 0 regression tests kept | Yes, extended |

## Scope

| Part | Done when |
|---|---|
| Recruitment | A banner recruits one soldier, and the server decides price, payer and eligibility |
| Classes | The six original roles exist as data, use tags for equipment and work without other mods |
| Real equipment | A screen moves items between player and soldier without copying or losing any |
| Orders | Follow, guard here, go to, with permission checks and rate limits |
| Identity | Roster with one owner for each kind of data, and duplicate IDs handled |
| Ownership | Owner, commanders and faction are saved, and so is diplomacy |
| Payment | Items and experience as providers, with a journal that survives a crash |
| Target limits | Separate limits for melee, ranged and magic |
| Persistence | Forced stop during recruitment and promotion neither loses nor duplicates anything |

## Not in Phase 1

Squads, formations, morale, the full management screens, currency mods, NPC factions, and dedicated modules for Epic Knights, Curios or further RPG class mods. Their equipment works where it behaves like ordinary equipment.

## Order of work

1. Roster, identity and diplomacy saving
2. Payment with journal, then recruitment
3. Classes and promotion
4. Equipment screen
5. Orders and target limits
6. Forced-stop tests, then one client test
