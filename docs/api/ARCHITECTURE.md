# Proposed architecture

Status: proposal. The contracts in [contracts](contracts) compile against Minecraft 1.21.1, and so do two sample consumers that use nothing else: a tamed wolf in 17 lines, and a stand-in for an Ancient Warfare soldier.

## The idea

Bannerhost says **what** is wanted. The mod that owns the unit does it **its own way**, and says how it is going. Nobody extends `Soldier`, nothing is registered twice, and what a mod leaves out is simply not offered to the player.

## The smallest API that works

| Type | Purpose | From |
|---|---|---|
| `RegisterUnitsEvent` | An adapter for an entity type, with a permanent id | API-1 |
| `UnitAdapter` | The only thing everybody writes: owner, whether it is military, `offer`, `check`, `release` | API-1 |
| `MilitaryOrder` | Follow, guard or attack, how urgent, who gave it | API-1 |
| `OrderStatus` | Active, suspended, done, rejected or failed. Suspended, rejected and failed need a reason the player can read | API-1 |
| `UnitView`, `UnitState` | What the roster knows, as a copy | API-1 |
| `Enlistment`, `Fate`, `Release` | Coming, dying, going | API-2 |
| `PersistentIdentity`, `UnitTicket`, `Suspension`, `Refusal` | Optional: the same person in a new entity | API-2 |
| `BannerhostApi` | Look up, take in, report a change. Also the ready-made walker | API-1 to 3 |
| `FormationMember` | Optional: a place in the ranks | API-3 |
| `Combatant` | Optional: whom it fights, so that patrols wait for it | API-3 |
| `AllegianceProvider`, `Relationship` | Optional, also for mods without units: factions, teams, claims | API-4 |

Left out on purpose until somebody needs them: morale (API-6), a row of one's own on the army screen (API-5), formations of one's own, food, ammunition and wages.

## An order from the horn to the unit

| Player's command | What a unit is offered |
|---|---|
| Follow | FOLLOW |
| Guard here, go there, rally | GUARD at a place |
| Attack | ATTACK. When it is done, the order before is offered again |
| Retreat | GUARD, at once. Foreign archers do not cover the others |
| Regroup | The last order again, at once |
| Patrol | GUARD at the next point, routine |
| Garrison | GUARD at a post, routine |
| Flank | GUARD beside the enemy, then ATTACK. Without ATTACK it stays out |
| Formation, hold | `place`, up to four times a second |

Before `offer`, Bannerhost has checked: rights, reach of the horn, allegiance and vetoes for ATTACK, and that the unit understands the order. The player reads how many obey and why the others do not.

## Two ways to obey

- **By itself.** The mod keeps the order in a field and lets a goal of its own act on it. Bannerhost touches neither its goals nor its navigation.
- **With the walker.** `BannerhostApi.walker` gives a mob with ordinary goals two more goals, for the order and the place in the ranks. They stop while it fights and vanish with `release`. For mobs with a `Brain` it does not work, such as villagers and piglins.

`release` is called when an order ends without another, the owner changes, the unit is discharged, its adapter is switched off, or the server stops. When a commander leaves the game his followers are offered GUARD where they are, like soldiers.

## Who a unit is

A person with one UUID for life, whatever happens to its entity. Mods in which a soldier can be packed or revived keep a small ticket with his data. States, transfers, copies and crashes: [UNIT_IDENTITY.md](UNIT_IDENTITY.md). For all other mods the entity's own UUID is enough, and they write nothing for it.

## Friend or foe

1. The same creature, or the same side by Bannerhost's own rules: **ally**. Final.
2. All who have an explicit opinion are asked: `/bannerhost diplomacy`, and each provider that speaks for one of the two. **The most peaceful answer counts.** So the result does not depend on the order in which mods load.
3. Nobody has an opinion: Bannerhost's rules of today.

Then, for harm only, every provider can forbid it. A veto beats everything, also an order and self-defence. Nobody can grant a permission.

Bannerhost has no say in fights between creatures that are not under its command. This stays as it is: an entity becomes its business only when it is a soldier or enlisted.

`/bannerhost why <entity> <entity>` will list each answer and who gave it.

## Inside Bannerhost

An internal interface `Member` has what the command side needs: id, side, order, entity, whether it is busy, role and size, `take(order)`, `place`, `leave`. `Soldier` implements it himself, so there is no wrapper and no extra object for each soldier. `Foreign` implements it around an adapter and an entity. `Command`, `Ranks`, `Duties`, `Flanks`, `Battles`, the banner and the army screen work with `Member`.

The adapter of an entity type is looked up once when an entity joins the world. Nothing is looked up in each tick.

## Datapacks and settings

Settings per adapter: on or off, how units are taken in, allowed orders, whether they count towards the limit of soldiers, which adapter wins if two want the same type. In API-6, files in `data/<namespace>/bannerhost/unit_profile/` narrow an adapter: role, room, orders. The folder is named in the singular as Minecraft 1.21 does it. A file can only take away or describe. It cannot make a creature obey that has no adapter.
