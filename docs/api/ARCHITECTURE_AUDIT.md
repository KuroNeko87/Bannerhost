# Architecture audit

Bannerhost 0.9.0 for Minecraft 1.21.1, revision 2befa2b, 2026-12-30. Uses of `Soldier` were read from the compiled classes, so none is missed because of `var`, inheritance or a method reference.

## In short

- Bannerhost has two halves. The **command side** (orders, squads, formations, patrols, roster, army screen) already works mostly with ids, positions and numbers. The **fighting side** (swings, bows, spells, equipment, classes) is a soldier through and through. The API needs only the first.
- 39 classes besides `Soldier` itself use `Soldier`. 23 of them should go on doing so. **13 need refactoring**, one needs an adapter, two are outside the API.
- The command side asks a soldier for about 25 things. An internal interface with these, which `Soldier` implements himself, separates the halves without changing what soldiers do.
- The hard part is not the types. It is that a soldier *obeys*: the roster owns his order and his owner, and his goals carry the order out. Another mod's soldier can refuse, has an owner of his own, and walks by his own goals.

## The layers

| Layer | Classes | Knows Soldier |
|---|---|---|
| Orders and squads as data | `Order`, `Squad`, `Formation`, `Places`, `Standing`, `Stance` | No |
| Who listens, and what they are told | `Command`, `Ranks`, `Duties`, `Flanks`, `Battles`, `CommandHornItem`, `MusterBannerItem` | Only as a list of members, except the horn |
| Memory | `HostStore`, `RosterEntry`, `Transaction` | Yes |
| Friend or foe | `Allegiance`, `AllegianceEvents` | As the condition for having an opinion |
| Screens | `CommandMenu`, `ArmyMenu`, their screens, `Net` | `CommandMenu` and the screens no, `ArmyMenu` a little |
| Carrying orders out | Eight goals inside `Soldier` | Private inner classes |
| Fighting, equipment, classes, trade | `combat`, `economy`, `compat`, `SoldierMenu`, `SoldierRenderer` | Fully, and rightly |

## The twelve questions

**1 to 3. Direct uses, `instanceof` and signatures.** [DEPENDENCY_MATRIX.csv](DEPENDENCY_MATRIX.csv). Together 18 `instanceof`, 66 casts (most made by the compiler for lists) and 132 methods with a soldier in their signature.

**4. Equipment.** On the command side in one place: `Ranks.role` looks at the weapon and the shield to choose the row. Everything else is on the fighting side.

**5. Ownership.** `Standing` lives in the roster. When a soldier loads, `HostStore.admit` puts the roster's `Standing` and `Order` into him, so the roster is always right. For another mod's unit this must be the other way round. `/bannerhost give` and `accept` change the owner directly.

**6. Death and recruitment.** `HostStore.left` knows `KILLED` = dead and `DISCARDED` = never existed. There is no revival. Paid purchases are repaired after a crash. All of this is tied to buying and stays with soldiers.

**7. Permanent membership.** Whoever is loaded is on the roster. There is no taking in or letting go, and no temporary member. A soldier without a roster entry gets one.

**8. Navigation.** `Command`, `Ranks`, `Duties` and `Flanks` never move anybody. They set an order, a place or a way round, and the soldier's goals walk. This is already delegated control, only without an interface. Three places measure free ground with the size of a soldier: `Ranks`, `Duties`, `Travel`.

**9. Combat.** `Duties` and `Battles` wait while somebody fights (`getTarget`, `waitingFor`, `focus`). `Flanks` needs "go to this side, then attack". Retreat makes archers cover the others, which only soldiers can do.

**10. Client.** The outline of those who listen is drawn by an override in `Soldier`. Other entities cannot be outlined that way. `ArmyMenu.Row` has the title as finished text, but its buttons assume a soldier. Animations and the renderer are soldier-only and may stay so.

**11. Saved data.** One file, `data/bannerhost.dat`. Squads keep the ids of nobody, membership is in the roster entries. A roster entry has a class name where a foreign unit has none. The file's version number is written but never read. Older versions ignore lists they do not know, and drop them when they save.

**12. Usable as they are.** `Order`, `Squad`, `Places`, `Standing`, `CommandMenu`, `CommandScreen`, `CommandHornItem`, and the messages `Marked`, `Wish`, `Quick` and `Horn`.

## Findings that shape the design

1. **Three orders are enough.** Players have a dozen commands, but a soldier only ever receives follow, guard this place, or attack this enemy, plus a place in the formation and "leave the fight first". Patrol, garrison, retreat, regroup and flank are made of these. A foreign unit has to understand three things, not twelve.
2. **Bannerhost today counts whoever hears an order as obeying.** `Command.attack` returns the number of listeners. With units that may refuse, answers have to be collected.
3. **Tamed creatures already have a side.** `Allegiance.side` reads the owner of any `OwnableEntity`. A foreign unit that has this Minecraft interface is an ally of its owner's soldiers even without the API.
4. **Minecraft's teams are not asked.** Two players in one scoreboard team are neutral to each other's soldiers unless `/bannerhost diplomacy` says otherwise. FTB Teams the same. An allegiance provider could close this. Whether Minecraft's own teams should count by default is a separate question.
5. **No chunks are kept awake for soldiers**, with two exceptions that stay soldier-only: a few seconds of portal ticket on a journey, and the repair of a paid recruit after a crash.

## Speed today

Baseline for all later comparisons: [audits/2026-12-30-baseline.md](audits/2026-12-30-baseline.md). Up to 200 soldiers cost 6 ms or less. **500 soldiers standing close together cost 22 ms, more than 250 fighting 250.** The cause was found: `Standing.side()` builds the text `player:<id>` anew at each question about friend or foe. It makes 82% of all memory used there and takes about a fifth of the time. Remembering the text is a change of a few lines ([API-I1](API_ISSUE_REGISTER.md)).
