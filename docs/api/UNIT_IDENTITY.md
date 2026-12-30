# Persons and bodies

A unit is a **person**. An entity is only the **body** it has at the moment. The mod that owns the person knows both. Bannerhost remembers the person's UUID and asks.

## What a mod with such people has to offer

| | |
|---|---|
| `personOf(entity)` | One UUID for life: through packing, revival, a new owner, other dimensions |
| `bodyOf(server, person)` | The loaded body. If something has made a second one, the one that counts. Loads no chunk |
| `whereabouts(server, person)` | Optional: packed, waiting for revival, asleep, dead |

A new body should get a new entity UUID. Minecraft allows each only once: somebody revived while the old body is still falling would be turned away, and a copy would vanish together with its contract. Both were seen in tests.

## Rules for Bannerhost

1. The key is the adapter's id and the person's UUID. Persons of two mods never meet.
2. Somebody counts once he is really in the world, not at `EntityJoinLevelEvent`, which comes before Minecraft's own check.
3. The body that `bodyOf` names is commanded, and no other. Asked when somebody comes and once a second.
4. A body that is not named gets no orders and is left in peace.
5. Whoever comes with another owner than the one in the roster is taken off it at that moment.
6. No chunk is loaded to look for somebody.
7. Nothing is written into the entity, the item or the mod's lists.

## Copies

A copied contract is the mod's affair. Ancient Warfare makes somebody new out of it if the person has a body already. If a mod does not, two entities have one person, and still only one is commanded. So **no copy can put one person into the army twice**.

What Bannerhost cannot see: a copy that is opened while the original is packed or dead. For the mod this *is* the person, so for Bannerhost too. The first version of this design wanted to know better, with a number of its own in the contract. That would have been a second truth.

## Crashes

Roster, chunks, players and the mod's own list are saved at different moments. All 16 combinations of old and new were tried, with the body, the contract or both left over:

- Never more than one under command, and the squad is never lost.
- In 14 of 16 he is back in his squad by himself.
- In the other two only the contract is left, but the mod's list still knows the old body. The mod then makes a new person out of the contract. His old place stays empty until the owner dismisses it, and he is taken in again by hand. Ancient Warfare names this limit in its own contract.

## Bannerhost's own soldiers

They keep their own identity (`soldierId`), as before.
