# Units of other mods in a modpack

A creature can serve in Bannerhost's army only if its mod, or a mod in between, has made an adapter for it. A pack cannot change that. It can restrict what an adapter allows.

The log names all adapters at the start: `Units of other mods: [some_mod:guard, ...]`.

## Settings

`config/bannerhost-server.toml`, section `other_mods`. They work at once.

| Setting | |
|---|---|
| `disabled_adapters` | `["some_mod:guard"]`. These units cannot serve. Those who did are let go and keep their places for later |
| `only_by_hand` | Units that would join their owner's army by themselves wait for the horn |
| `refused_orders` | `["some_mod:guard attack"]`. Orders are `follow`, `guard`, `attack` |
| `count_towards_limit` | Whether they count towards `max_soldiers_per_player`. Off as delivered |

## Datapack

`data/<your namespace>/unit_profile/<name>.json`, [schema](../schema/unit_profile.schema.json):

```json
{
  "schema": 1,
  "adapter": "some_mod:guard",
  "orders": ["follow", "guard"],
  "role": "shield",
  "room": 2
}
```

Everything but `schema` and `adapter` can be left out. If several files, or the settings, speak about the same adapter, every restriction counts. A file with a mistake is named in the log and ignored.

## Friend or foe

Other mods may have a say about who is a friend, for example by their factions or claims. The most peaceful answer counts, and a protection beats everything. `/bannerhost why <from> <to>`, for operators, lists every answer.
