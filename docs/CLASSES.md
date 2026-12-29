# Classes and promotions

```
Militia ─┬─ Man at Arms ─┬─ Knight
         │               └─ Sellsword
         ├─ Spearman ───── Pikeman
         └─ Archer ──────┬─ Longbowman
                         └─ Crossbowman
```

Every promotion needs 100 experience. The first step costs 3 gold nuggets, the second 4. A promoted soldier keeps his name, face and equipment. What the new class may not use goes into his pack.

| Class | Health | Weapon | Other |
|---|---|---|---|
| Militia | 20 | Anything | Learns faster: 5 experience for each hit instead of 3 |
| Man at Arms | 25 | Swords, axes, one-handed weapons | |
| Knight | 30 | Swords, axes, one-handed weapons | A quarter less damage from arrows |
| Sellsword | 30 | Swords, axes, one-handed weapons, also two at once. No shield | Faster. His leap and his blows through armour are still missing |
| Spearman | 25 | Spears and polearms | |
| Pikeman | 30 | Spears and polearms | A quarter less damage from arrows |
| Archer | 22 | Bows | Range 24, draws a little faster, shoots straighter |
| Longbowman | 25 | Bows | Range 32, half as much damage again |
| Crossbowman | 27 | Crossbows | Range 24, a fifth more damage, a little less damage from arrows |

A crossbow does half as much damage again as a bow and shoots more slowly. Measured on a target without armour: archer 4 damage for each hit, longbowman 5 to 6, crossbowman 7. The damage does not fall off with distance. Of 15 arrows archers and longbowmen hit 14 at 22 and 30 blocks. Arrows are free, weapons wear out.

## For pack makers

A class is a file `data/<namespace>/military_class/<name>.json`. Only `schema` is required:

```json
{
  "schema": 1,
  "tier": 3,
  "fallback": "bannerhost:archer",
  "required_mods": ["some_mod"],
  "attributes": { "minecraft:generic.max_health": 5 },
  "equipment": { "mainhand": { "allow": ["#bannerhost:bows"], "deny": [] } },
  "experience_per_hit": 3,
  "projectile_damage_taken": 1.0,
  "ranged": { "damage": 1.5, "draw_time": 0.9, "spread": 0.7, "range": 32 }
}
```

- `fallback` is the class he acts as while a required mod is missing. He gets his own class back when it returns.
- `attributes` are added to a player's values.
- `ranged`: `damage` and `draw_time` are factors, `spread` is the inaccuracy (0 is perfect, 2 is a militiaman), `range` is in blocks, 4 to 48. Beyond 24 blocks also raise `minecraft:generic.follow_range`, or he does not see his enemy.
- The tags `bannerhost:bows` and `bannerhost:crossbows` contain everything that takes the enchantments for bows and crossbows. Weapons with a shooting code of their own, like the heavy crossbow of Epic Knights, are not supported.
- Mods that give bows a value of their own keep it, and the skill counts on top. Tested with Ranged Weapon API and Weapon Leveling.

Promotions are in `promotion`, equipment for sale in `loadout`, recruits in `recruitment` and `recruitment_pool`. See [RECRUITMENT.md](RECRUITMENT.md). The soldier's screen shows six offers at a time and scrolls.
