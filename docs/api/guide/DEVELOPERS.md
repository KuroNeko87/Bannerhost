# Putting your mod's units under Bannerhost's command

For Minecraft 1.21.1 and NeoForge. **Experimental:** not released, and it may change until a real mod uses it. The [example mod](../../../src/example/java/com/kuroneko87/bannerhost_example) does everything on this page and is tested with every change.

## The idea

Your units stay yours. You own them, save them, move them and decide what they are able to do. Bannerhost keeps a list of who serves in which squad, and **borrows command** while your mod agrees. You can take it back at any time.

## 1. Set up

Compile against `bannerhost-api-1.21.1-<version>.jar` only. Never put it into your own jar: it is part of Bannerhost.

```groovy
dependencies { compileOnly files('libs/bannerhost-api-1.21.1-1.2.jar') }
```

```toml
[[dependencies.your_mod]]
modId="bannerhost"
type="optional"
versionRange="[1.1.0-alpha.2,)"
ordering="AFTER"
side="BOTH"
```

Keep everything that names Bannerhost in classes that are only loaded if it is there:

```java
if (ModList.get().isLoaded("bannerhost")) ForBannerhost.register(modBus);
```

## 2. The least

A tame wolf that follows and keeps guard. Bannerhost's own walker does the walking:

```java
final class ForBannerhost {
    static void register(IEventBus bus) {
        bus.addListener((RegisterUnitsEvent e) -> e.unit(ResourceLocation.fromNamespaceAndPath("your_mod", "wolf"), EntityType.WOLF, new WolfGuard()));
    }
}

final class WolfGuard implements UnitAdapter<Wolf> {
    // Goal priority, speed, and what keeps him from obeying at the moment.
    private final BannerhostApi.Walker<Wolf> walk = BannerhostApi.get().walker(2, 1.1, w -> w.isOrderedToSit() ? Component.literal("sitting") : null);

    public boolean eligible(Wolf w) { return w.isTame() && !w.isBaby(); }
    public UUID owner(Wolf w) { return w.getOwnerUUID(); }
    public Set<ResourceLocation> orders(Wolf w) { return Set.of(MilitaryOrder.FOLLOW, MilitaryOrder.GUARD); }
    public OrderStatus offer(Wolf w, MilitaryOrder o) { return walk.offer(w, o); }
    public OrderStatus check(Wolf w, MilitaryOrder o) { return walk.check(w, o); }
    public void release(Wolf w, MilitaryOrder o, Release why) { walk.release(w, o); }
}
```

The id is saved in worlds. Never change it. The player takes the wolf in by using the Command Horn on it.

**The walker puts a goal into the mob.** Use it for your own mobs, or with the consent of the mod they belong to.

## 3. Your own goals

If your units have orders of their own already, do not use the walker. Keep one `CommandSeat` for each unit, and let your goals look at it:

```java
public OrderStatus offer(Guard g, MilitaryOrder o) {
    if (o.kind().equals(MilitaryOrder.ATTACK) && isFriend(g, o.target())) return OrderStatus.rejected(Component.translatable("your_mod.friend"));
    seat(g).take(o, g.level().getGameTime());   // from now on this order, in place of any other
    return OrderStatus.ACTIVE;
}
public OrderStatus check(Guard g, MilitaryOrder o) {
    if (!seat(g).renew(o, g.level().getGameTime())) return OrderStatus.revoked(Component.translatable("your_mod.other_task"));
    return g.isHungry() ? OrderStatus.suspended(Component.translatable("your_mod.hungry")) : OrderStatus.ACTIVE;
}
public void release(Guard g, MilitaryOrder o, Release why) { seat(g).leave(o); }
```

In the goal: `var order = seat(g).order(level.getGameTime());`. Null means: no order, live your own life.

**When your own command item is used, call `seat(g).clear()`.** Bannerhost notices within a second and does not ask again until its player gives a new order.

| Answer | When | What Bannerhost does |
|---|---|---|
| `ACTIVE` | He is on it | |
| `suspended(why)` | He has the order, but something comes first | Shows the reason, waits |
| `rejected(why)` | Not this order | He keeps the one before, the player reads why |
| `DONE` | The target is dead | Gives him the order before again |
| `failed(why)` | It cannot be done any more | The same |
| `revoked(why)` | He has another task now | Lets go, and asks again only for a player |

An `ATTACK` has a target, a `GUARD` a post, a `FOLLOW` a leader, who is a player. `AT_ONCE` means: leave the fight.

`CommandSeat` sees to three things: old messages never touch a newer order, everything can be said twice, and an order ends by itself if nobody asks about it for 5 seconds. If you do it yourself, read [SAFETY.md](../SAFETY.md).

## 4. Who may command

`owner` is asked at every order. `mayCommand(unit, player, lent)` as well: return true for the owner and for whomever your mod trusts, such as a team. `lent` says that Bannerhost's owner has lent the squad to this player. It is a hint, not a right: as delivered, only the owner may.

## 5. More, if you have it

Register what applies: `e.unit(id, type, a).person(a).formation(a).combat(a).screen(a).morale(a)`.

| Part | For |
|---|---|
| `PersonSource` | Units that are packed into items, revived or changed into another entity. You name the person by a UUID of yours that never changes, and the body that counts |
| `FormationMember` | A place in the ranks: your role, your width, and `place(...)`, which tells you where to stand. Never more than four times a second |
| `Combatant` | Whom it fights. Patrols then wait for the end of a fight |
| `UnitScreen` | Up to three lines on the army screen, and a button for a screen of yours |
| `MoraleMember` | You hear of deaths, victories and the call to rally, and can say that it runs |
| `Enlistment.AUTOMATIC` | Joins its owner's army by itself |
| `Enlistment.TEMPORARY` | For summoned creatures, never saved. Call `BannerhostApi.get().enlist(player, creature)` |

Without `PersonSource` the entity is the person, and its death is final.

## 6. Friend or foe

A mod with factions, teams or claims can have a say, with or without units:

```java
e.allegiance(ResourceLocation.fromNamespaceAndPath("your_mod", "factions"), new YourFactions());
```

`BannerhostApi.get().serves(entity)` says which player is behind somebody, also for Bannerhost's own soldiers. If your creatures belong to players, override `serves` and they share his friends and enemies, without being on a roster. For everything else there is `relationship`. Return null where you have no opinion. The most peaceful answer of all mods counts. `forbidsHarm` is a veto. Your units can ask `BannerhostApi.get().mayHarm(a, b)`.

## 7. Being told

`UnitEvent.Joined`, `Left` and `OrderChanged` come on NeoForge's event bus, one tick later. Nothing can be prevented there.

Call `BannerhostApi.get().changed(adapter, person)` when something about a unit has changed, such as its owner. It is a hint that saves up to a second, no duty.

## Rules

- Server thread only. Return at once, never load chunks.
- Do not save an order with your unit.
- An exception costs your units their orders. After three in a row the adapter is off until the next start, and the log says so.
- Orders and enum values you do not know can come with a later version. Refuse the first, and give every `switch` a `default`.

## To find mistakes

| | |
|---|---|
| `/bannerhost why <from> <to>` | Who is whose friend, and who says so |
| The army screen | State of a unit, and your reason for not obeying |
| The log | Adapters at the start, errors with your id |

[Versions and promises](../VERSIONING.md), including the license question for your mod.
