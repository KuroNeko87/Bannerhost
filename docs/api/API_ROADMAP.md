# Milestones of the API

Each ends with: the complete suite of Bannerhost still passing, the tests of the milestone in [API_TEST_MATRIX.md](API_TEST_MATRIX.md), documents brought up to date, a tag on the branch. No milestone changes what soldiers do. None adds features to 1.0, which goes on by itself on the branch `1.21.1`.

## API-0 Audit and architecture

State: **approved on 2026-12-30** in its second version.

| Criterion | Shown by |
|---|---|
| Every use of `Soldier` is listed and classified | [DEPENDENCY_MATRIX.csv](DEPENDENCY_MATRIX.csv) |
| Proposed contracts compile, and a consumer can be written with them alone | [src/api](../../src/api/java/com/kuroneko87/bannerhost/api) |
| Baseline with 50, 100, 200 and 500 | [audits](audits) |
| Life, ownership, identity and whose word counts are tried out | Prototype with an example mod |
| Reviewed against the contract of Ancient Warfare 2 | [ANCIENT_WARFARE_INTEGRATION.md](ANCIENT_WARFARE_INTEGRATION.md) |

## API-1 Foundation

State: **accepted on 2026-12-31**. Speed is open and is measured before a merge.

| Criterion | Shown by |
|---|---|
| Source set `api` that cannot see Bannerhost's inside, and the artifact for developers | Build |
| `Soldier` is a `Member`. `Command`, `Ranks`, `Duties`, `Flanks` work with members. `Battles` is about morale only and stays with soldiers until API-6 | Complete suite, old worlds |
| Not slower than the baseline by more than 5% | [Controlled comparison](../BENCHMARK.md), before a merge |
| Registration of adapters, two for one type, errors inside an adapter | Tests |
| [Old messages, repetition, lost rights, errors in every method, threads](SAFETY.md), and quick changes between two mods' orders | Tests |
| Rules for versions, promises and deprecation, and a check that notices changes | [VERSIONING.md](VERSIONING.md), `apiCheck` |
| An example mod, compiled separately against the artifact, registers a guard | Build and test |

## API-2 Roster

State: built and tested on 2026-12-31.

| Criterion | Shown by |
|---|---|
| Take in and discharge by hand, automatically and temporarily | Tests |
| [Life of an assignment](ARCHITECTURE.md#life-of-an-assignment), line by line: absent and back, copies, new owners, mod missing and back, faulty adapter | The tests of the prototype, moved over to the real roster, with server restarts |
| Mixed squads. Old worlds load | Tests |
| Server killed at any moment: no unit twice, none forgotten that its mod still has | Crash tests |

## API-3 Orders and formations

State: built and tested on 2026-12-31. Pictures come with API-5, when there is something to see on the screens.

| Criterion | Shown by |
|---|---|
| Each command of the horn with soldiers and foreign units in one squad | Tests |
| [Whose word counts](ARCHITECTURE.md#whose-word-counts), line by line. Command taken back is not asked for again by duties, waking up or restarts | Tests with an example mod that has a command item of its own |
| Rejected, suspended, revoked and failed orders are shown with their reason. The number of those who obey is right | Tests |
| After every kind of letting go the unit lives its own life again | Tests, for the walker and for a mod with goals of its own |
| All five formations with units of different size | Tests, pictures |

## API-4 Friend or foe, and rights

State: built and tested on 2026-12-31. Spells go through the same question as arrows and blows, and the test beside the RPG Series passes unchanged. No spell has been cast at a unit with a provider of its own.

| Criterion | Shown by |
|---|---|
| Providers in any order give the same answer. A veto holds against orders and self-defence | Tests |
| Melee, arrows, areas, spells, healing and summons of soldiers respect it | Tests |
| Orders by strangers, forged messages, rights taken back. Lent squad without the mod's consent, and the other way round | Tests with two real games |
| `/bannerhost why` | Test |

## API-5 Screens

State: built and tested on 2026-12-31. [Line](img/mixed-line.png), [army screen](img/army-screen.png).

| Criterion | Shown by |
|---|---|
| Foreign units on the army screen with name, picture, mod, health, squad, order and state. Only buttons that work | Pictures, tests |
| The mod can add information and open its own screen | Example mod |
| Those who listen are outlined | Pictures |

## API-6 Optional

State: built and tested on 2026-12-31.

| Criterion | Shown by |
|---|---|
| Morale for units that want it | Example mod |
| Unit profiles from datapacks with schema and examples. Wrong files are named in the log and do no harm | Tests |
| Events after the fact: taken in, left, order changed. Never in each tick | Tests |

## API-7 Consumers

State on 2026-12-31: example mod, stand-in and the roster of the bridge are done. Orders through the bridge wait for Ancient Warfare. The two tests with other people have not been made.

| Criterion | Shown by |
|---|---|
| Example mod with five cases: simple guard, own fighting, summoned creature, morale, adapter for another mod | Build and tests |
| Stand-in for Ancient Warfare with hunger, baton, teams, town hall and revival | Tests |
| The bridge to Ancient Warfare, as a mod of its own: roster and absence with `HiredPeople` as it is, orders if it offers a seat for them by then | Tests with both mods |
| Developer test: an adapter written from the published documents alone, by somebody who does not look at Bannerhost's source | Report |
| Modpack test: the same with settings and datapacks | Report |

## API-8 Ready

State on 2026-12-31: suites done, documents reviewed. Speed is measured before the merge. The license question is open for mods that do not go with the GPL.

| Criterion | Shown by |
|---|---|
| Complete suite alone, beside the supported mods and beside the pack | Reports |
| 50 to 500 units, native, foreign and mixed, against the baseline | Table |
| Everything public is documented. What stays experimental is marked | Review |
| License settled | [VERSIONING.md](VERSIONING.md) |

The two tests of API-7 are only worth something with people who did not build it. Until such people are found they are done as well as possible and marked as "by the author".
