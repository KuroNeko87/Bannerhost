# Classes and promotions

```
Recruit ─┬─ Militia ─┬─ Man at Arms ─┬─ Knight        heavy infantry
         │           │               └─ Sellsword     assault infantry
         │           └─ Spearman ────┬─ Pikeman       holds the line
         │                           └─ Halberdier    breaks the line
         └─ Hunter ──┬─ Archer ───────── Marksman
                     └─ Crossbowman ──── Arbalestier
```

The idea of a branching tree in which raw recruits specialize step by step comes from troop trees like those of *Mount & Blade: Warband* and its mods. The tree itself, its classes and their numbers are Bannerhost's own.

With the RPG Series there are further branches for mages, healers, paladins and rangers, see [INTEGRATIONS.md](INTEGRATIONS.md).

The step from Recruit needs 40 experience and 2 gold nuggets, the next 100 and 3, the last 100 and 4. A promoted soldier keeps his name, face, service and equipment. What the new class may not use goes into his pack.

| Class | Health | Weapon | Role |
|---|---|---|---|
| Recruit | 18 | Anything | Learns fast: 5 experience for each hit instead of 3. Shoots badly |
| Militia | 20 | Anything | Learns fast |
| Hunter | 20 | Anything | Learns fast, shoots better than militia, range 22 |
| Man at Arms | 25 | Swords, axes, one-handed weapons | |
| Knight | 30 | The same | A quarter less damage from arrows |
| Sellsword | 30 | The same, also two at once. No shield | Faster. Leaps at an enemy just out of reach. 2 points of each blow ignore armour |
| Spearman | 25 | Spears and polearms | |
| Pikeman | 30 | Spears and pikes, no halberds | While he keeps his place, an enemy who comes at him takes half as much again and is slowed for 2 seconds. A quarter less damage from arrows |
| Halberdier | 30 | Halberds and the like | Every third blow is heavy: half as much again, everybody in front of him, and it beats shields down. 1 point of each blow ignores armour |
| Archer | 22 | Bows | Range 24, draws faster, shoots straighter |
| Marksman | 25 | Bows | Range 32, half as much damage again |
| Crossbowman | 27 | Crossbows | Range 24, a fifth more damage, a little less from arrows |
| Arbalestier | 30 | Crossbows | Range 28, half as much damage again, a quarter less from arrows |

The Marksman's ID is still `bannerhost:longbowman`, so nothing changes for soldiers who have that class.

A crossbow does half as much damage again as a bow and shoots more slowly. Damage does not fall off with distance. Arrows are free, weapons wear out.

Spear, pike and halberd of Bannerhost have Better Combat definitions (`weapon_attributes`), carry the item tag `minecraft:swords` with all its enchantments, and `bannerhost:polearms`. The halberd is also in `bannerhost:halberds`.

## Ranks

Whatever his class, a soldier earns ranks by service. Service is all the experience he has ever gained. Promotions spend their price in experience, never service. What is left over stays. Ranks cost nothing and cannot be lost. One enemy of ordinary health gives a soldier at most 20 experience, a big one up to 80, a tiny slime 1 (`morale.experience_from_one_enemy`). They stand before the class: Marksman, Veteran Marksman, Elite Marksman.

| | Veteran | Elite |
|---|---|---|
| Service | 300 | 900 |
| Morale at rest | +10 | +20 |
| Morale lost by events, such as the death of a comrade | A quarter smaller | 45% smaller |
| Keeping formation | Returns to his place faster, and draws more courage from it | The same, twice as much |
| Fighting | 5% quicker, shots 5% closer together | 10% |

They get neither health nor damage.

Soldiers from versions before 0.6 are credited the experience that their class must have cost, and what they have now. A knight with 30 experience starts with 230 service.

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
  "ranged": { "damage": 1.5, "draw_time": 0.9, "spread": 0.7, "range": 32 },
  "abilities": {
    "armor_ignored": 2,
    "leap": { "from": 2.5, "to": 6, "cooldown": 80 },
    "brace": { "damage": 0.5, "slow_ticks": 40 },
    "heavy_blow": { "every": 3, "damage": 0.5 }
  }
}
```

- `fallback` is the class he acts as while a required mod is missing. He gets his own class back when it returns.
- `attributes` are added to a player's values.
- `ranged`: `damage` and `draw_time` are factors, `spread` is the inaccuracy (0 is perfect, 2 is a militiaman), `range` is in blocks, 4 to 48. Beyond 24 blocks also raise `minecraft:generic.follow_range`, or he does not see his enemy.
- `abilities`: any class may have any of them. `armor_ignored` is in points of damage, `leap` in blocks and ticks, the other damages are shares on top.
- The tags `bannerhost:bows` and `bannerhost:crossbows` contain everything that takes the enchantments for bows and crossbows. Weapons with a shooting code of their own, like the heavy crossbow of Epic Knights, are not supported.
- Mods that give bows a value of their own keep it, and the skill counts on top. Tested with Ranged Weapon API and Weapon Leveling.

A rank is a file `data/<namespace>/military_rank/<name>.json`. A soldier has the one with the highest `service` that he has reached:

```json
{ "schema": 1, "service": 300, "morale": 10, "discipline": 0.25, "cohesion": 0.25, "proficiency": 0.05 }
```

Its name is the translation `rank.<namespace>.<name>`, for example `"Veteran %s"`. A pack can add ranks, change the thresholds, or replace a file by one with a service nobody reaches.

A recruit on a board can have served already: `"service": 300` in his `recruitment` file.

If another mod or datapack breaks the tag `minecraft:swords` or `minecraft:axes`, every sword and axe still counts as one for these rules.

Promotions are in `promotion`, equipment for sale in `loadout`, recruits in `recruitment` and `recruitment_pool`. See [RECRUITMENT.md](RECRUITMENT.md). The soldier's screen shows six offers at a time and scrolls.
