# Who a unit is, and what can happen to it

A unit is a **person**. An entity is only the **body** it has at the moment. A person keeps one UUID for life. Bodies come and go: some mods make a new entity when a soldier is unpacked from an item or called back by a priest.

The rules here were tried in a prototype with a foreign example entity, 59 tests, in `src/servertest`: `UnitLedger`, `Mercenary`, `IdentityTests`. The mod itself does not contain it yet. Two things here are only designed: asking the mod again whether the owner may still command (question 7), and units that are never saved because they are temporary.

## What is remembered

| | Changes | Decided by |
|---|---|---|
| Adapter id, such as `ancientwarfare:combat` | Never | Mod |
| **Unit UUID**, the person | Never | Mod, or Bannerhost if the mod has none |
| Entity UUID, the body | With each new body | Minecraft |
| Incarnation, a number that rises whenever the person leaves a body | By one | Bannerhost |
| Owner | When the mod says so | Mod |
| State | See below | Both |
| Squad, order, last place | | Bannerhost |
| How often packed and revived | Only rises | Bannerhost |

Adapter id and unit UUID together are the key. Two mods can never collide.

Experience, level, equipment and food stay with the mod. It saves them next to the unit UUID, so both always travel together, and anything of its own can be kept under the same UUID.

**The ticket.** Unit UUID and incarnation together are the `UnitTicket`. The mod saves it wherever the person is: in the entity, the item, the list of the fallen. That is all it has to do for its identity.

## States

| State | Has a body | Under command | Keeps the squad | Keeps the order |
|---|---|---|---|---|
| ACTIVE | Loaded | Yes | Yes | Yes |
| UNLOADED | Asleep in a chunk | Gets orders, follows them when it wakes | Yes | Yes |
| PACKED | No | No | Yes | No |
| AWAITING_REVIVAL | No | No | Yes | No |
| TEMPORARILY_UNAVAILABLE | Not known | No | Yes | Only if the mod is missing |
| DISMISSED | Maybe | No | No | No |
| PERMANENTLY_DEAD | No | No | No | No |

A suspended soldier needs no place in the ranks, no patrol waits for him, and he counts towards the limit of soldiers. The entry of a dead person stays, so that no copy of him can come back.

## From one state to another

| What happens | From | To |
|---|---|---|
| Taken in | Not on the roster, DISMISSED | ACTIVE |
| Chunk sleeps, journey to another dimension | ACTIVE | UNLOADED |
| Chunk wakes | UNLOADED | ACTIVE |
| `suspend(PACKED)` | ACTIVE | PACKED |
| `suspend(AWAITING_REVIVAL)` | ACTIVE | AWAITING_REVIVAL |
| Called off: the entity is still alive one tick later | Suspended | ACTIVE |
| A new body with a valid ticket | Suspended | ACTIVE |
| Killed without `suspend` | ACTIVE | PERMANENTLY_DEAD |
| Removed without a word | ACTIVE | TEMPORARILY_UNAVAILABLE |
| Its place is awake, but it is not there | UNLOADED | TEMPORARILY_UNAVAILABLE |
| `lost` | Suspended | PERMANENTLY_DEAD |
| Let go by the owner | Any | DISMISSED |
| Mod or adapter missing or switched off | Any but the last two | Shown as TEMPORARILY_UNAVAILABLE. What is saved stays as it is |

## Coming back

Bannerhost asks these questions in this order, **once the entity is really in the world**, not when it is announced: Minecraft may still turn it away.

1. Is the person known? If not, nothing happens. The owner may take it in.
2. Is another body active? Then this one is a **DUPLICATE**.
3. Dead or dismissed? Refused.
4. Is the ticket older than the newest one? Then it is **STALE**: a used or copied contract.
5. Is the last known body asleep somewhere? **UNCERTAIN**. Asked again when that place is awake. No chunk is loaded for it.
6. Does it have an owner, and is it still military? If not, NOT_ELIGIBLE.
7. **Is it the same owner?** Then it is back in its squad, if that owner may still command it. **If not, it starts with nothing**, see below.

A refused entity stays in the world and stays the mod's. It is only not under command. Bannerhost never removes it. The mod hears the reason through `refused`. If it forgets the ticket, the entity is a new person and can be taken in as such.

`examine` gives the same answer beforehand, so that a mod can refuse to use up the contract.

## A new owner

Whether by contract, by gift or by a priest of somebody else:

- Goes: squad, order, last known place, and with the squad all rights that the old owner had lent to others.
- The entity is told to let go (`release`, NEW_OWNER) before the new owner can order anything.
- Stays: the person, how often packed and revived, and everything the mod keeps.
- Whoever gets a soldier back also starts with nothing. The old squad is not remembered.

## Crashes

Bannerhost writes the roster **at once** when somebody is suspended or comes back. Chunks, players and town halls are saved by Minecraft at other times. After a crash each of them may be a step behind. All combinations were tried, in both orders:

| After | Old body | Contract or entry | Result |
|---|---|---|---|
| Packing or death | Still there | There or not | One of them, whoever is first. The other is found out |
| | Gone | There | Comes back normally |
| | Gone | Not there | The mod has lost him. Stays suspended, the owner can dismiss him |
| Unpacking | New one there | There or not | One, as above |
| | Not there | Still there | Comes back once the place where he should be was awake |
| | Not there | Used up | Unavailable, the owner can dismiss him |

If the only thing left is older by **two** changes or more, it cannot be told from a copy. Then he is a soldier without his old place, and the owner takes him in as somebody new.

## Which UUID should a mod use

A UUID of the person's own, saved with his data, and a **new entity UUID** for each body.

Giving the new entity the UUID of the old one works too and was tested, but has a price, because Minecraft allows each entity UUID only once in a world:

- Revived while the old body is still falling over (about a second), the new one is turned away.
- A second soldier from a copied contract is turned away as well. The contract is used up, and nobody appears.
- If the first one is asleep in a chunk at that moment, both exist until the chunk wakes. Then one of them disappears with all he carries. This follows from Minecraft's code and was not tried.

## Bannerhost's own soldiers

They keep what they have: `soldierId` in the soldier and in the roster, a second copy set aside, dead for good. Nothing changes for them.

## Old and abandoned entries

A contract in a chest may lie there for years, so nothing expires by itself. The owner sees packed and fallen soldiers on the army screen and can dismiss them. A setting for servers, to dismiss entries after so many days, is planned for API-2 and off by default.
