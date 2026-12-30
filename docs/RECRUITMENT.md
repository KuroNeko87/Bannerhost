# Recruitment

A recruitment board lists people who look for service. Each has a name, a face, a class, maybe equipment, and a price. Whoever is hired starts out of sight, 10 to 17 blocks away, and walks to the board or to the player's rally point. At a place found in the world, people come out of its buildings if they can. If no such place can be reached, as in a closed room, the recruit starts in front of the board. If there is no room there either, nothing is charged.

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

Entries whose class or equipment needs an absent mod are skipped. A price can also be made of `items`, `levels` or, with Numismatic Overhaul, `numismatic`. With `sell_equipment = false` recruits bring `basic_equipment` instead of `equipment`, see [INTEGRATIONS.md](INTEGRATIONS.md#packs-balanced-around-forging). A complete working datapack is in [examples](examples/README.md).

Boards mostly offer recruits. A muster hall sometimes has trained soldiers, and rarely a veteran at a high price.

Bannerhost has five pools: `common` for crafted boards, `spearmen`, `swordsmen`, `archers` and `muster_hall`. A board with another pool, as a structure or a map would use it:

```
/give @s bannerhost:recruitment_board[block_state={found:"true"},block_entity_data={id:"bannerhost:recruitment_board",Pool:"bannerhost:spearmen"}]
```

`found` boards give no item when they are broken.

## Places in the world

| Place | Look | Board |
|---|---|---|
| Recruitment outpost, common | A small fenced yard with a striped canopy, dummies and targets. Red for spearmen, blue for swordsmen, green for archers | 4 places, pool `spearmen`, `swordsmen` or `archers` |
| Muster hall, rare | A walled yard with a gatehouse and a timber-framed house | 6 places, pool `muster_hall`. Recruits come out of the house |

They appear in newly generated chunks, in the biomes where villages of plains, savanna, taiga and snow can stand, and outposts also in forests. They keep away from villages, water and steep slopes. `/locate structure bannerhost:muster_hall` finds one.

Everything about them is data under `data/bannerhost/worldgen` and `data/bannerhost/structure`: biomes by tag (`bannerhost:has_structure/...`), spacing in the structure sets, buildings in the template pools. The structure type `bannerhost:level_ground` places one building from a pool where the terrain differs by at most `max_height_difference` blocks, and fills holes under its floor. Packs and add-ons can use it for buildings of their own.

Later the system can grow by recruiters, training grounds, archery ranges, academies and larger barracks.
