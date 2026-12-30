# Decisions about the API

**Proposed** on 2026-12-30 and not approved yet, unless something else is said. Decisions about Bannerhost itself are in [DECISIONS.md](../DECISIONS.md).

| | Decision | Instead of | Because |
|---|---|---|---|
| D1 | Adapters registered from outside are the normal way | Interfaces on the entity | Support stays optional, and a third mod can connect two others |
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
| D14 | A number that rises whenever a body is left, saved in the ticket | Only the UUID | A UUID alone cannot tell a used or copied contract from the real one |
| D15 | A refused entity stays, without command | Removing the second one | It belongs to another mod |
| D16 | A new owner starts with nothing, and so does the old one if he gets the soldier back. **Wanted by the maintainer**, the second half proposed | Remembering the squad for each owner | Nothing private can leak |
| D17 | A body counts once it is in the world, not at the event before | `EntityJoinLevelEvent` | Minecraft may still turn it away. The prototype first did it wrong, a test found it |
