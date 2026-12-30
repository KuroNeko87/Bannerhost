# Risks

| | Risk | How likely | How bad | Against it | Seen by |
|---|---|---|---|---|---|
| R1 | Soldiers behave differently after `Member` | Medium | High | One class at a time, complete suite, no change of order or timing | 386 tests, old worlds |
| R2 | A unit stands around after Bannerhost lets go | High with careless adapters | High | `release` is the adapter's duty, the walker does it by itself, a test kit checks it | API-3 test: every way of letting go, then it must live its own life |
| R3 | Two goals pull at one unit | Medium | High | Bannerhost adds goals only through the walker, and only if asked | API-3 |
| R4 | The same person twice after revival or copying | High | Medium | Only the body that the mod names is commanded | Prototype |
| R15 | A sold soldier still obeys or betrays his old owner | Medium | High | The assignment ends, owner asked at each order | Prototype |
| R16 | A mod names the wrong body, or forgets to notice a copy | Medium | Low | One is commanded in any case. The rest is its affair | Prototype |
| R17 | Two mods pull at one soldier by turns | High without rules | High | `REVOKED`: duties never ask for command again | Prototype |
| R18 | Bridge and one of the two mods get out of step | Medium | Medium | Only public classes. The bridge names the versions it was tested with and stays off with others | API-7 |
| R5 | An order used to hurt protected creatures or players | Medium | High | Allegiance and vetoes before every ATTACK and again at the blow of a soldier. A foreign unit's own blows are its mod's duty | API-4 |
| R6 | Mods disagree about friend or foe | High | Medium | The most peaceful answer, `/bannerhost why` | API-4 |
| R7 | Players command what is not theirs, or with forged messages | Medium | High | All rights are checked on the server for each order, messages carry only ids | API-4 |
| R8 | An error in an adapter stops the server | High | High | Calls are guarded. After an error the unit is released and the adapter named once in the log. After several it is switched off until restart | API-1 |
| R9 | Slower with many units | Medium | Medium | Baseline, nothing looked up in each tick, `offer` once, `check` once a second, `place` four times a second at most | API-3, API-8 |
| R10 | Units lost from the roster when a mod is removed for a while | Medium | High | "Unavailable" keeps the entry as it is | API-2 |
| R11 | The API is wrong because no real mod uses it yet | High | Medium | Everything is experimental until a real consumer works. The stand-in follows real rules | API-7 |
| R12 | The license keeps other mods away | High | High for the purpose | Decision needed, see [VERSIONING.md](VERSIONING.md) | |
| R13 | The API delays 1.0 | Medium | Medium | Own branch, own milestones | |
| R14 | Large or flying units in narrow ranks | Medium | Low | They tell how much room they need. The widest sets the distance for its squad | API-3 |
