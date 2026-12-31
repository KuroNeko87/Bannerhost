# Decisions about the API

**Proposed** on 2026-12-30 and not approved yet, unless something else is said. Decisions about Bannerhost itself are in [DECISIONS.md](../DECISIONS.md).

| | Decision | Instead of | Because |
|---|---|---|---|
| D1 | Adapters registered from outside are the normal way, for Ancient Warfare in a **bridge mod of its own** (wanted by the maintainer) | Interfaces on the entity, or an adapter inside one of the two mods | Neither depends on the other, and a third mod can connect two others |
| D2 | A registration of our own with a permanent id | NeoForge's entity capabilities | Settings, saved worlds and messages need a name for each adapter, and it must be possible to switch one off. Capabilities have neither |
| D3 | Three orders for a unit | One for each command of the player | It is what soldiers get today, and leaves mods less to write |
| D4 | Kinds of orders are ids, and an adapter names those it knows | An enum | A new kind breaks nobody |
| D5 | The mod answers when asked, once a second | The mod reports by itself | A forgotten report would leave an order hanging for ever |
| D6 | Bannerhost offers the order again when a unit loads | Units save it | One truth about orders |
| D7 | The owner is read from the mod, never written | `/bannerhost give` for all | One truth about owners |
| D8 | The most peaceful answer counts | Priority of providers | The same result whatever loads first, and mistakes are harmless ones |
| D9 | `Soldier` implements the internal interface himself | A wrapper around soldiers | No cost, no second object |
| D10 | Units are taken in by hand unless the mod says otherwise | Always automatic | Nobody finds his guards marching off |
| D11 | No formations of one's own, no logistics, no broad events at first | Everything in the brief at once | No consumer asks for them yet. Room is left for them |
| D12 | Foreign units do not travel with their leader | Bannerhost moves them | Their mod knows what is lost on the way |
| D13 | One UUID for the person, apart from the entity's. **Wanted by the maintainer** | Only the entity's id | Ancient Warfare makes new entities, and other data of the person can be kept under the same UUID |
| ~~D14~~ | ~~A number that rises whenever a body is left, saved in the ticket~~ Replaced by D18 | | |
| D15 | A body that does not count stays, without command | Removing the second one | It belongs to another mod |
| D16 | A new owner ends the assignment. He takes the soldier in himself, and so does the old one if he gets him back. **First half wanted by the maintainer** | Staying on the roster under the new owner | Nothing private can leak, and nobody gets an entry he did not ask for |
| D17 | A body counts once it is in the world, not at the event before | `EntityJoinLevelEvent` | Minecraft may still turn it away. The prototype first did it wrong, a test found it |
| D18 | The mod alone knows who somebody is, which body counts and what became of him. Bannerhost asks and writes nothing. **Wanted by the maintainer** | A ticket of Bannerhost's own in the other mod's data (first version) | One truth. Ancient Warfare has it already |
| D19 | An assignment is paper, command is on loan | Membership gives command | A soldier can keep his place while his mod needs him |
| D20 | The mod can take command back (`REVOKED`), and only a player's order asks for it again | The latest order of any kind counts | A patrol would take him from his other task at each corner |
| D21 | Rights of both mods must agree, asked at each order | A lent squad is enough | **Wanted by the maintainer**: the mod's rights are respected |
| D22 | Bannerhost asks once a second, `changed` is only a hint | Events from the mod | A forgotten event does no harm |
| D23 | An adapter that fails three times is off until the next start | An error stops the server | Somebody else's mistake must not cost a world |
| D24 | Goals only through the walker, and only by the mod that owns the mob | A bridge puts goals into foreign mobs | **Wanted by the maintainer**: no touching of foreign AI |
| | **The second version of the architecture was approved by the maintainer on 2026-12-30**, with seven requirements for building it. D25 to D32 follow from them | | |
| D25 | Each offer has a new number. `release` names the order it means | `release(unit)` | An old message must not cancel a newer order |
| D26 | `CommandSeat` in the API | Each mod does it by itself | Three rules that are easy to get wrong are written and tested once. Nobody has to use it |
| D27 | Command runs out after 100 ticks without a question | Trust that `release` always comes | The only net that also holds if Bannerhost fails |
| D28 | A standing order needs its giver's right for as long as it stands | Asked only when it is given | A right taken back would go on working |
| D29 | An error is no answer. No sale, no death, no new owner follows from it | Null and errors alike | One mistake would have cost a squad its men. Found while reading the code again |
| D30 | A broken adapter keeps its type | The next one takes over | The settings decide, not an accident. A test's log showed it |
| D31 | Wrong thread: an exception | Moving the call to the server thread silently | The caller would believe it had happened |
| D32 | Friend or foe is not registered before API-4 | The event has it already without effect | Nothing public that does nothing |
| | **API-1 accepted and the deprecation policy approved by the maintainer on 2026-12-31** | | |
| D33 | The horn on one's own foreign unit takes it in, the next time it picks it. For its owner alone, everybody else's click stays with the mod | A command or a menu | Promised by `Enlistment.BY_HAND`, and it is how soldiers are picked |
| D34 | A duty stands on the owner's right | A duty needs nobody's right | A patrol would go on after the mod had forbidden command |
| D35 | Patrols count only those who really march | Everybody in the squad | One hungry or busy unit would hold up the squad for ever |
| D36 | "At once" ends on arrival or after 10 seconds, by the same order in calm | It lasts as long as the order | After a retreat they would never fight again |
| D37 | A foreign unit whose leader is gone for 3 seconds stands guard where it is | Bannerhost brings it along like a soldier | Its mod may do so itself, and only its mod may move it between worlds |
| D38 | The widest unit sets the distance for the whole formation | Each his own | Straight rows, and the arithmetic of formations stays as it is |
| D39 | Whoever serves in somebody's squad is on his side | Wait for API-4 | Soldiers would strike at a monster in their own ranks |
| | **API-2 and API-3 approved on 2026-12-31. API-4 to API-8 follow without further approval** | | |
| D40 | An error in a provider: no opinion about friendship, but harm is forbidden while it lasts | Ignored altogether | Better one blow too few |
| D41 | Bannerhost tells a unit what happens around it, and its mod decides what that does | Bannerhost keeps morale for foreign units | Their courage is theirs |
| D42 | Foreign comrades count for the courage of soldiers, and their deaths as well | Only soldiers count | They stand in the same line |
| D43 | Events come one tick later | At once | A listener may call the API without disturbing an order in progress |
| D44 | Profiles and settings only restrict | A pack can add orders or creatures | The mod alone knows what its unit can do |
| D45 | Foreign units do not count towards the limit of soldiers unless the server says so | They count | Changes nothing for existing worlds. Their own mod has limits of its own |
| D46 | `relationship` and `mayHarm` can be asked | Only Bannerhost asks | A mercenary in a squad has to know whom it spares |
| D47 | The branch with the API is called 1.1.0-alpha.1 | The same number as the release line | Two different mods with one number: the first consumer ran into it |
| D48 | `serves(entity)` names the player behind somebody, level 1.2 | Two entities are all a provider gets; `unit` also answers for Bannerhost's own | The first real provider could not tell whose soldier stood before it. An owner is enough, and says nothing about rights. Providers can name an owner as well: without that, a war between two players did not reach the people of another mod |
