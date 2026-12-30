# Ancient Warfare 2

The first consumer the API is measured by. Read only: the port to 1.21.1 (branch `port/1.21.1`, revision 2c27dcb, 2026-12-30) and the original for Minecraft 1.12.2. Nothing was changed there, and Bannerhost gets no dependency on it.

## Where the port stands

On 1.21.1 player-owned soldiers exist: `HiredNpc` of the kind COMBAT, with contracts, orders, food, levels, town hall and priests. Work sites come next. By decision of its maintainer the port first reaches everything of 1.12.2, and Bannerhost stays out until then. Its backlog has the connection as X-01, waiting for this API.

So nothing here is urgent for the port. The one thing that was useful to it already, a UUID for the person, it has by now, see step 1.

## Today, without the API

By reading the code, not tried: `HiredNpc` has an owner of Ancient Warfare's own kind, and Bannerhost does not know it. Somebody's soldiers from both mods are neutral to each other: they do not fight, but do not protect or heal each other either.

## What the port does, and what follows

| Port | Consequence |
|---|---|
| Kinds: combat, worker, courier, trader, priest, bard. Soldier, archer, commander, medic and engineer are all COMBAT, told apart by the thing in their hand | `eligible` asks for COMBAT. Proposed: medics and engineers stay out |
| `packUp()` writes `portrait()` into a contract and removes the entity. `hire()` makes a new one | Same person, new body: `suspend` before `portrait()` |
| `dropAllDeathLoot` lets the town hall `mourn`, which stores a portrait. A priest hires a new entity from it, with half health and as his own owner's | The same. Without a town hall in reach he is dead for good |
| `portrait()` is everything saved except a list of things that belong to the place. **Levels and experience are in it** | A saved UUID travels along by itself |
| Whoever opens a contract becomes the owner. In creative mode it is not used up | A new owner starts with nothing. Copies are normal and must be found out |
| `obey(MOVE)` ends on arrival. `Obey` has priority 1, before food (5), hunger (6) and fighting (8) | Not suited for an order that lasts: he would neither eat nor fight. Bannerhost's orders need a goal of their own |
| `Access.mayCommand` and `relation(...)` know teams, and claims of other mods | `mayCommand` and `relationship` ask them |
| `canAttack` protects friends, and players where the land forbids fights | An ATTACK on them is rejected, whatever Bannerhost thinks |
| Another dimension: command and home are forgotten | Bannerhost does not send him there |

## What the port needs

**1. A UUID for the person. Done in the port since 2026-12-30** (9b3f35e), with the baton using it. What was asked for: A field `person` in `HiredNpc`:

- Made when he has none on entering the world. That covers new hires and soldiers of older worlds.
- Written in `addAdditionalSaveData`, read in `readAdditionalSaveData`. Contract and town hall get it through `portrait()`, next to levels and experience.
- The entity keeps its own UUID, new for each body. [Why](UNIT_IDENTITY.md#which-uuid-should-a-mod-use).
- **The baton gains at once:** its group (`BATON_GROUP`) remembers entity UUIDs and so forgets everybody who was packed or revived. With the person's UUID it can find them again, by a small index of those who are loaded, since Minecraft only looks up entity UUIDs.
- A copied contract makes two with one UUID. Without Bannerhost the port has to accept that, or notice it itself when both are loaded.

**2. For Bannerhost, later:**

| | Where |
|---|---|
| `incarnation`, a number beside `person`. The two are the ticket | The same two methods |
| `suspend(PACKED)` | `packUp()`, before `portrait()` |
| `suspend(AWAITING_REVIVAL)` | `dropAllDeathLoot`, if there is a hall, before `hall.mourn` |
| `lost` | `TownHallBlockEntity.forget()`, and in `mourn` for the oldest when the list is full |
| A field for the order and the place in the ranks. Not saved | `HiredNpc` |
| A goal that acts on it, at priority 9: after food, hunger and fighting, before the alarm. An order "at once" goes before fighting, at 1 | `HiredGoals` |
| The baton clears that field, and `follow` too | `obey`, `follow` |
| The adapter, loaded only when Bannerhost is there | A class of its own |

`contracts/examples/AwStyleAdapter.java` is such an adapter in 64 lines, with the entity reduced to the methods it needs. It compiles against the proposed API and has not run. What has run is the [identity](UNIT_IDENTITY.md), with an example entity that is packed, copied, sold, killed and revived by the same rules.

## Who does what

Recruiting, contracts, owner, inventory, equipment, food, levels, town hall, revival, factions, reputation, claims and civilians stay with Ancient Warfare. Bannerhost gives squads, formations, orders, patrols, garrisons, lent command and the army screen. Bannerhost's morale stays off.

For Ancient Warfare to decide, each with a proposal:

- Soldiers are taken in by hand, not automatically.
- Its written patrol order pauses while Bannerhost commands.
- A copied contract gives a new person, since it is made on purpose in creative mode.
- A commanded soldier stays at his post during the town hall's alarm.

Bannerhost is under GPL-3.0-only, the port under "GPL-3.0 or later". Their licenses do not stand in the way.
