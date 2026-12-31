# Command on loan: the rules

What Bannerhost promises to a mod whose units it commands, and what the mod has to do. Each rule has tests, see [API_TEST_MATRIX.md](API_TEST_MATRIX.md).

## An old message never touches a newer order

- Every offer carries a new number, `MilitaryOrder.id`, also when the same order is offered again.
- `check` and `release` name the order they mean. **A mod whose unit has another order by now answers `REVOKED`, or does nothing.** `CommandSeat` does this for it.
- An accepted order replaces the one before. The earlier one is not released separately.
- A mod may call back in the middle of a question. If a newer order, a dismissal or a sale has happened meanwhile, the older answer no longer counts, and what was accepted with it is released.
- When somebody is dismissed or sold, he is taken off the roster first and released afterwards. So no order can slip in between.

## Everything may be said twice

| Call | Again |
|---|---|
| `enlist` | He keeps his squad and his order, the mod is offered nothing |
| `dismiss` | Nothing. Released once |
| `changed` | Looked at again. Called in the middle of a question, it is looked at in the next tick |
| `release` | May reach the mod more than once and for orders it never accepted. It must bear that |

## Lost rights end orders

- Owner and `mayCommand` are asked at each order, together with Bannerhost's own rights.
- Standing orders are looked at once a second. If whoever gave the order could not give it any more, it ends: a borrowed squad taken back, the unit moved to another squad, the mod says no. An order of the owner that lay below it goes on.
- A right that comes back does not bring an old order back.
- Of a player who is offline only Bannerhost's rights can be asked, because `mayCommand` needs the player.
- A new owner ends the assignment, at once after `changed`, otherwise within a second.

## Nobody is left behind

Three nets, one below the other:

1. An error in any method is caught. Whatever the failed call may have left in the unit is released. No answer about the owner is not a sale.
2. After three errors with less than a minute between them the adapter is off until the next start of the server. All its units are released, each by itself, and keep their places in their squads. No other adapter takes over the type. The log names it.
3. **Command runs out.** If nobody has asked about an order for 100 ticks (`CommandSeat.LEASE`), the mod ends it by itself. This also helps if `release` fails, or if Bannerhost itself does.

When the server stops, everything is released before the world is saved. A mod must not save the order with the unit.

An adapter can be switched off in `bannerhost-server.toml` with `disabled_adapters`. That works within five seconds and releases its units.

## Threads

Everything belongs to the server thread. `BannerhostApi` throws `IllegalStateException` on any other, except for `get()` and `walker()`. Adapters are called on the server thread only and have to return at once: no waiting, no loading of chunks. `RegisterUnitsEvent` comes on the main thread during common setup.

## Two adapters for one type

The one with the smaller id is used, whatever loads first. If it is switched off in the settings, the other one is.
