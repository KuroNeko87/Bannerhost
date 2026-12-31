# Architecture of the public API, second version

Status: **proposal of 2026-12-30, waiting for approval.** API-1 has not begun. The first version was changed after the maintainer's direction and after reading the identity contract that Ancient Warfare 2 has by now. [What changed](#what-changed-since-the-first-version).

## What each side is for

**Bannerhost** is the mod for military command: recruiting soldiers, their classes, ranks and equipment, squads and formations, orders, tactics, morale, command rights, and compatibility with combat mods. It is complete without any other mod.

**Another mod with people** keeps those people: who they are, whose they are, what they carry and eat, how they live, die and come back.

The API is what lies between. It names no mod. Ancient Warfare 2 is its first test, not its measure.

## The three ideas

1. **An assignment is paper.** Taking somebody into a squad is a note in Bannerhost's roster: this person, this owner, squad 3. It changes nothing in him. It can wait for years.
2. **Command is on loan.** With an order, Bannerhost asks for command. The mod gives it and can take it back at any moment.
3. **The mod knows its people.** Who somebody is, which body counts, who owns him, whether he lives: Bannerhost asks and never decides, writes nothing into him, and never makes, copies, revives, moves or removes him.

## Ownership model

| Truth | Kept by | How the other side learns it |
|---|---|---|
| Who somebody is, a UUID for life | Mod | `personOf` |
| Which entity is his body now | Mod | `bodyOf` |
| Whether he sleeps, is packed, waits for a priest, is dead | Mod | `whereabouts` |
| Owner | Mod | `owner` |
| Whether a player may command him | **Both, and both must agree** | `mayCommand`, asked at each order |
| Whether he is a soldier, and what he can do | Mod | `eligible`, `orders`, registered parts |
| Squad, squad's name, route, lent rights | Bannerhost | Not told |
| Which order he should have | Bannerhost | `offer` |
| Whether he follows it | Mod | Answer to `offer` and `check` |

Bannerhost saves about a foreign soldier: person, adapter, owner at the time, squad, last order, whether command was taken back, and what it saw last, only for the army screen. The mod saves nothing about Bannerhost. So either can be removed without harm to the other.

## Life of an assignment

| What happens | Assignment | Order |
|---|---|---|
| Taken in by the owner | Begins | None |
| Chunk sleeps, server restarts | Stays | Stays, offered again when he wakes |
| Other dimension, by the mod's own means | Stays | Stays. Bannerhost does not send anybody through portals |
| Packed, or waiting for revival | Stays, off duty | Ends |
| Comes back in a new body, same owner | Goes on | None until the next |
| **New owner**, however it came about | **Ends at once**, with everything that belonged to the old owner. The new one takes him in himself | Ends, `release` |
| Bought back by the old owner | New one needed | None |
| Not a soldier at the moment | Stays, off duty | Offered again when he is one |
| Dead for good | Kept as a memory without a squad until dismissed | Ends |
| The mod cannot say | Stays, "not here" | Ends |
| Mod or adapter missing, or faulty | Stays exactly as saved | Rests |
| Dismissed by the owner | Ends. He himself is untouched | Ends, `release` |

If two bodies claim to be one person, the one that `bodyOf` names is commanded. If the mod changes its mind, command goes over. The other one gets nothing. More: [UNIT_IDENTITY.md](UNIT_IDENTITY.md).

## Whose word counts

One unit has one commander at a time. From strongest to weakest:

1. **Life and protection.** Death, packing, protected land, the mod's own friends. Never overruled.
2. **The mod's needs**, such as hunger. The order waits (`SUSPENDED`) and goes on by itself.
3. **The latest order of a player**, whichever mod he gave it with.
4. **Duties.** While Bannerhost holds command: its patrols and garrisons. Otherwise: whatever the mod has for him.

How command goes back and forth:

| Step | Who | Effect |
|---|---|---|
| Ask | Bannerhost, `offer` | Only after a player's order, or for a duty while command was not taken back |
| Give | Mod answers `ACTIVE` or `SUSPENDED` | Its own order ends |
| Refuse | `REJECTED` | Nothing changes, he keeps the order he had. The player reads why |
| Go on | `check`, once a second | |
| Take back | `REVOKED`, for example because the owner used the mod's own baton | Bannerhost stops at once, keeps the squad, and shows why. **Patrols, garrisons, waking up and restarts do not ask again. Only a player's order does** |
| Give back | Bannerhost, `release` | No order left, dismissed, new owner, switched off, server stops |
| Not possible any more | `FAILED` | The order before is offered again, or command given back |

No message can get lost, because the mod is asked. `changed` only saves the wait of up to a second. Rights do not wait at all: owner and `mayCommand` are asked at every order.

With an adapter that throws errors, its units lose their orders and keep their places. After three errors it is off until the next start, and named in the log.

## What a unit can do

Nobody has to support everything. Each ability is named by the mod, for each unit, and can change.

| Ability | Comes from | Without it |
|---|---|---|
| FOLLOW, GUARD, ATTACK | `orders(unit)` | The command is not offered. The player reads how many cannot |
| Place in the ranks | `FormationMember` | Goes to the squad's place, out of step |
| Report on its fight | `Combatant` | Patrols do not wait for it, and it does not count as busy |
| A person apart from the entity | `PersonSource` | The entity's UUID is the person, its death is death |
| Whereabouts | `PersonSource.whereabouts` | "Not here" instead of "packed" |
| Friends and enemies of its own | `AllegianceProvider` | Bannerhost's rules, by owner |

| Player's command | Needs | Offered as |
|---|---|---|
| Follow | FOLLOW | FOLLOW |
| Guard here, go there, rally | GUARD | GUARD |
| Attack | ATTACK | ATTACK, afterwards the order before |
| Retreat, regroup | GUARD | GUARD, at once |
| Patrol, garrison | GUARD | GUARD from point to point, routine |
| Flank | GUARD and ATTACK | GUARD beside the enemy, then ATTACK. With GUARD alone it stays out |
| Formation, hold | `FormationMember` | `place` |

Morale, food, equipment, classes, promotion, trade and spells of foreign units are none of Bannerhost's business. Morale may become an ability in API-6 if a mod asks for it.

## The interfaces

As Java in [src/api](../../src/api/java/com/kuroneko87/bannerhost/api). What comes with API-4 is still a draft in [contracts](contracts). The rules about old messages, repetition, errors and threads are in [SAFETY.md](SAFETY.md).

| Type | Purpose | From |
|---|---|---|
| `RegisterUnitsEvent` | An adapter for an entity type, with a permanent id | API-1 |
| `UnitAdapter` | The only thing everybody writes: `eligible`, `owner`, `mayCommand`, `orders`, `offer`, `check`, `release` | API-1 |
| `MilitaryOrder`, `OrderStatus` | An order and its answer | API-1 |
| `CommandSeat` | Keeps one order in the unit and settles old messages, repetition and expiry | API-1 |
| `UnitView`, `UnitState`, `UnitAbilities` | What the roster knows, as a copy | API-1 |
| `BannerhostApi` | Look up, take in, hint at a change, ready-made walker | API-1 to 3 |
| `PersonSource`, `Enlistment`, `Release` | People and their lives | API-2 |
| `FormationMember`, `Combatant` | Optional abilities | API-3 |
| `AllegianceProvider`, `Relationship` | Factions, teams, claims, also of mods without units | API-4 |

**The walker** gives a mob one goal for walking. It is meant for the mod that owns the mob. A mod in between must not put goals into somebody else's mob without that mod's consent.

## Who depends on whom

```
   Bannerhost                         Ancient Warfare 2
   (contains its API)                 (contains HiredPeople)
          ^                                   ^
          |                                   |
          +------- bridge, a mod of its own --+
                   optional, needs both
```

Neither mod knows the other. The bridge has an id of its own, uses only the public classes of both, and is the only thing to change when one of them does. A mod that wants to can also register an adapter itself, in a class that is loaded only when Bannerhost is there.

## Friend or foe

1. The same creature, or the same side by Bannerhost's own rules: **ally**. Final.
2. All who have an explicit opinion are asked: `/bannerhost diplomacy`, and each provider that speaks for one of the two. **The most peaceful answer counts**, whatever loads first.
3. Nobody has an opinion: Bannerhost's rules of today.

For harm every provider also has a veto. It beats everything, also an order and self-defence. Nobody can grant a permission. Bannerhost has no say in fights between creatures that are not under its command. `/bannerhost why` will list the answers.

## Inside Bannerhost

An internal interface `Member` has what the command side needs. `Soldier` implements it himself, without a wrapper and without cost. `Foreign` implements it around an adapter. `Command`, `Ranks`, `Duties`, `Flanks`, `Battles`, the banner and the army screen work with `Member`. Bannerhost's own soldiers keep their identity, their saved data and their behaviour.

The adapter of an entity type is looked up when an entity joins the world. In each tick nothing is asked. `offer` once for each order, `check` and the owner once a second, `place` at most four times a second.

## Settings

For each adapter: on or off, how units are taken in, allowed orders, whether they count towards the limit of soldiers. Datapacks may narrow an adapter from API-6 on. Neither can make a creature obey that has no adapter.

## The ten requirements

| | Requirement | Where |
|---|---|---|
| 1 | Complete without Ancient Warfare | No dependency. The suite runs without it |
| 2 | Generic | No name of a mod in the API. Tested with two unlike consumers, a person with many bodies and a plain wolf |
| 3 | Documented interfaces, adapters, abilities | [The interfaces](#the-interfaces) |
| 4 | Units stay with their mod | [Ownership model](#ownership-model) |
| 5 | No touching of foreign data or AI | Nothing is written. Goals only through the walker, by the owning mod |
| 6 | The mod's own rights count | Both must agree, at each order |
| 7 | A person's UUID | `PersonSource` |
| 8 | Squads survive absence | [Life of an assignment](#life-of-an-assignment) |
| 9 | What is not supported does no harm | [What a unit can do](#what-a-unit-can-do) |
| 10 | Mods can come and go | Each saves only its own. Tested in both directions |

## What changed since the first version

| Before | Now | Why |
|---|---|---|
| A ticket with a rising number, written by Bannerhost into the other mod's data | Gone, with five types | A second authority on identity, and foreign data. Ancient Warfare already finds copies by itself |
| Bannerhost decided between two bodies and refused used contracts | The mod names the body | One truth |
| The mod had to announce packing and death beforehand | Bannerhost asks afterwards, and can live without an answer | An announcement can be forgotten |
| A lent squad was enough to command | The mod must agree as well | Its rights are its own |
| A sold soldier stayed on the roster under the new owner | The assignment ends | Nobody gets a roster entry he did not ask for |
| No way for the mod to take command back for good | `REVOKED` | Otherwise a patrol would take the soldier from his baton at each corner |
| Adapter inside Ancient Warfare | A bridge of its own | Neither depends on the other |
