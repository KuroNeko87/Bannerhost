# Changes of the API

Nothing published yet.

- 2026-12-30: first draft of the contracts, generation 1, level 1.
- 2026-12-30: `UnitTicket`, `PersistentIdentity`, `Suspension`, `Refusal`, `suspend`, `examine`. `UnitAdapter.unitId` removed, states named anew.
- 2026-12-30, second version: `PersonSource` with `personOf`, `bodyOf`, `whereabouts`. `REVOKED`. `UnitAbilities`. `orders` and `mayCommand` for each unit and player. Gone: `UnitTicket`, `PersistentIdentity`, `Suspension`, `Refusal`, `Fate`, `suspend`, `examine`, `lost`.
- 2026-12-30, API-1, still generation 1, level 1, because nothing has been published: `CommandSeat`, `MilitaryOrder.again`, `BannerhostApi.dismiss`. `UnitAdapter.release` and the walker's `release` name the order. `RegisterUnitsEvent` in its final form, `allegiance` left out until API-4. Everything marked as experimental.
- 2026-12-31, API-2 and API-3: no change to the interfaces. The walker holds a mob in its place and takes the last steps straight.
- 2026-12-31, API-4 to API-6, still 1.1: `AllegianceProvider`, `Relationship`, `RegisterUnitsEvent.allegiance`, `BannerhostApi.relationship` and `mayHarm`. `UnitScreen`. `MoraleMember`. `UnitEvent` with `Joined`, `Left`, `OrderChanged`. Two more `UnitAbilities`.
- 2026-12-31, **1.2**, with Bannerhost 1.1.0-alpha.2: `BannerhostApi.serves`, and `AllegianceProvider.serves` with a default. The bridge to Ancient Warfare is a consumer from outside, so levels count from here on.
