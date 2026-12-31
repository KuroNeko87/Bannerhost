# Ancient Warfare 2

The first test of the API. Read only: branch `port/1.21.1`, revision 318e9b5, 2026-12-30. Nothing was changed there. **Nothing of this is built before the API itself is proven (API-7).**

## What it offers today

`HiredPeople` with its [contract](https://github.com/KuroNeko87/AncientWarfare2/blob/port/1.21.1/docs/hired-people.md) is the only class meant for others:

| The API needs | `HiredPeople` | |
|---|---|---|
| `personOf` | `personOf(Entity)` | Fits exactly |
| `bodyOf` | `find(server, person)` | Fits exactly, also with two bodies |
| `owner` | `ownerOf(Entity)` | Fits exactly |
| `mayCommand` | `mayCommand(Entity, Player)` | Fits exactly. Teams included |
| `whereabouts` | | Missing, optional. Without it the army screen says "not here" instead of "packed" or "waiting for a priest" |
| `eligible` | | **Missing:** whether somebody is a soldier. The entity type tells the kind, but that is not a promise to others |
| `orders`, `offer`, `check`, `release` | | **Missing:** a place for orders from outside |

Both contracts were written apart and agree on everything that matters: one UUID for life, a new entity UUID for each body, being the same person gives no right, rights are asked each time, nothing of the old owner stays, nobody is removed, no chunk is loaded.

Its backlog still lists a number `incarnation`, a call before `portrait()`, one before `mourn` and one in `forget()`. **None of these is needed any more.**

## What would be missing: a seat for orders

One small public class, for example `HiredOrders`, as useful to any other mod as to Bannerhost:

| | |
|---|---|
| `isSoldier(entity)`, `canAttack(entity)` | From kind and trade |
| `give(entity, order, …)` | Go and stay, follow, attack. Replaces the baton's order, following and written patrol for the time being. Answers: on it, own needs first, refused |
| `ask(entity, order)` | The same, or: another task by now, target dead |
| `place(entity, position)` | The place in the ranks |
| `clear(entity, order)` | He goes on with his own life, written patrol included. **Nothing if he has another order by now** |
| Time | An order nobody asks about for 100 ticks ends by itself. [Why](SAFETY.md#nobody-is-left-behind) |

The rules inside are Ancient Warfare's: food and hunger before the order, protected friends are never attacked, the baton empties the seat. Proposed: goal after fighting (priority 9), an order "at once" before it, not saved.

**It exists since 2026-12-31**, as `HiredOrders`, with these rules. [Four faults found with it](https://github.com/KuroNeko87/bannerhost-ancientwarfare/blob/main/docs/REQUEST_TO_ANCIENT_WARFARE.md) are repaired in 3.0.0-alpha.12.1.

## The bridge

A small mod of its own, `bannerhost_ancientwarfare`, needing both, with one adapter. Written against the public classes only. **Begun on 2026-12-31**, in a project of its own: version 0.2.0 gives orders with both unmodified mods, 75 of 75 checks as of 0.3.0, which adds friend and foe among players. Factions wait for a public question in Ancient Warfare.

Before that, the rules were tried with a stand-in: an example mod with the same rules for persons, contracts, copies, owners, teams, hunger, baton and town hall, see [API_TEST_MATRIX.md](API_TEST_MATRIX.md).

## What the finished integration should do

| Wanted | By |
|---|---|
| Assign soldiers to squads | API-2, works with `HiredPeople` as it is |
| Show them in the roster | API-5, works with `HiredPeople` as it is |
| Keep the assignment while they are away, and go on when they return | API-2, works with `HiredPeople` as it is |
| Military orders | API-3 and the seat |
| Formations and tactics | API-3 and the seat, for those who can |

Workers, couriers, traders, priests and bards are never taken in. Bannerhost does not send anybody to a work site and does not take anybody from one.

Decided by Ancient Warfare: soldiers of every trade march along, medics without attack, and a commanded soldier stays with his order during the town hall's alarm.
