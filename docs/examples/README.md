# Examples

`town_guard` is a complete datapack. Copy the folder into `world/datapacks`, or load it with a pack loader. It is loaded by a real server in the test suite, so it works as it is.

| To change | Look at |
|---|---|
| A class: health, armour, what each hand and slot may hold, abilities | `data/town_guard/military_class/guard.json` |
| A caster, which spells and in which order, paid with runes from his own pack | `data/town_guard/military_class/pyromancer.json` |
| A promotion, its experience and a price in emeralds | `data/town_guard/promotion/militia_to_guard.json` |
| A price made of several parts: levels and gold | `data/town_guard/promotion/guard_to_pyromancer.json` |
| Equipment for sale, with a tag in the price | `data/town_guard/loadout/watchman.json` |
| A recruit who has served before | `data/town_guard/recruitment/guard.json` |
| Who comes to ordinary boards, how many and how often | `data/bannerhost/recruitment_pool/common.json` |
| A further rank above Elite | `data/town_guard/military_rank/captain.json` |
| Which weapons need both hands when Better Combat is missing | `data/bannerhost/tags/item/two_handed.json` |

A file with the same path as one of Bannerhost's own replaces it. Tags are added to unless they say `"replace": true`.

To take something out, replace it: a promotion with `"experience": 1000000`, a pool without the entry, a loadout with an empty list of `classes`.

## Tactics

These are in `config/bannerhost-server.toml`, which a pack ships like any other. A copy in the `serverconfig` folder of a world overrides it for that world.

```toml
[army]
	max_soldiers_per_player = 40
	horn_range = 24
	patrol_rest_seconds = 15
	numismatic_bronze_per_nugget = 80
	sell_equipment = false
```

How far a class shoots, how straight and how fast is in its `ranged` block, see [CLASSES.md](../CLASSES.md). Courage is in `data/bannerhost/morale/default.json`, see [MORALE.md](../MORALE.md).

## Names

Without a translation a class shows the name of its file. A resource pack adds a proper one: `class.town_guard.guard`, `loadout.town_guard.watchman`, `rank.town_guard.captain` (for example `"Captain %s"`).
