# Recruitment

A recruitment board lists people who look for service. Each has a name, a face, a class, maybe equipment, and a price. Whoever is hired starts out of sight, 10 to 17 blocks away, and walks to the board or to the player's rally point. If no such place can be reached, as in a closed room, the recruit starts in front of the board. If there is no room there either, nothing is charged.

A board starts full. Then one new person arrives at a time. When the board is full, the one who has waited longest leaves.

## For pack makers

| What | Where |
|---|---|
| Places on a board and time between arrivals | `recruitment` section of `serverconfig/bannerhost-server.toml`, or for one pool in its file |
| Kinds of recruits: class, equipment, price | `data/<namespace>/recruitment/*.json` |
| Who comes to which board, and how often | `data/<namespace>/recruitment_pool/*.json` |
| Materials of the crafted board | Item tags `bannerhost:recruitment_board/frame`, `notices` and `seal`. The recipe `bannerhost:recruitment_board` can also be replaced |
| Faces | Textures `soldier_0` to `soldier_15`, even numbers for men, odd ones for women |

A kind of recruit:

```json
{
  "schema": 1,
  "class": "bannerhost:militia",
  "equipment": ["bannerhost:iron_spear"],
  "costs": [
    { "type": "coins", "price": 9, "values": { "minecraft:gold_nugget": 1, "minecraft:gold_ingot": 9 } }
  ]
}
```

A pool. `places` and `minutes_per_recruit` are optional:

```json
{
  "schema": 1,
  "places": 3,
  "minutes_per_recruit": 30,
  "entries": [
    { "recruitment": "bannerhost:militia", "weight": 3 },
    { "recruitment": "bannerhost:spearman", "weight": 1 }
  ]
}
```

Entries whose class or equipment needs an absent mod are skipped. A price can also be made of `items` or `levels`.

Bannerhost has three pools: `common` for crafted boards, `spearmen` and `swordsmen`. A board with another pool, as a structure or a map would use it:

```
/give @s bannerhost:recruitment_board{BlockStateTag:{found:"true"},BlockEntityTag:{Pool:"bannerhost:spearmen"}}
```

`found` boards give no item when they are broken.

## Next: places in the world

Not built yet.

1. **Outposts** near roads and plains: a small covered yard with a `found` board and a specialised pool.
2. **Muster halls**, larger and rarer: a walled yard with a gate, from which recruits come out.

Later the system can grow by recruiters, training grounds, archery ranges, academies and larger barracks.
