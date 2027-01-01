# Other mods

Bannerhost is complete without any of these. Each one is used when it is installed, and nothing about it is shown when it is not.

| Mod | What it adds | Tested version |
|---|---|---|
| Wizards | Apprentice, Battlemage, Archmage, with staffs and robes for sale | 3.1.3 |
| Paladins & Priests | Acolyte, Priest, Paladin, with their equipment | 3.1.3 |
| Archers | Ranger, with longbow and armour | 3.1.3 |
| Spell Engine, Spell Power | Needed by all of these, they cast the spells | 1.10.9, 1.6.0 |
| Curios | Places for a necklace, a ring, a belt and a charm | 9.6.1 |
| Numismatic Overhaul | Prices can be paid from the purse | 2.0.1 |
| Epic Knights | Six sets of equipment, and men at arms who come with it | 10.17 |
| Spartan Weaponry Unofficial | Six weapons for sale | 1.2.4 |
| Overgeared | Forged heads for Bannerhost's own polearms | 1.7.6 |
| Better Combat | Reach, swings and animations of all weapons | 2.4.0 |

Spell Engine, Better Combat, Curios and Numismatic Overhaul are used through their code, so only the versions in this list are switched on. With another version Bannerhost runs without them and says so in the log. `-Dbannerhost.allowUntested=true` skips that check at your own risk.

## Magic

![Recruit becomes Apprentice or Acolyte. Apprentice: Battlemage, then Archmage. Acolyte: Priest or Paladin. Man at Arms can also become Paladin, and Archer can become Ranger](guide/img/class-tree-magic.png)

Man at Arms and Archer come from the [first tree](CLASSES.md). Each branch is there only with its mod: mages with Wizards, healers and paladins with Paladins & Priests, rangers with Archers. The staffs, robes and armour in the picture are the work of these mods.

| Class | Health | Holds | Does |
|---|---|---|---|
| Apprentice | 20 | Wizard staffs and wands | One simple spell |
| Battlemage | 25 | The same | Bolts from a distance, a burst when enemies are close |
| Archmage | 25 | The same | Also meteor, frost lance and arcane beam |
| Acolyte | 20 | Holy staffs and wands | Heals whoever is worst off, strikes when nobody needs him |
| Priest | 25 | The same | Quick heals for the badly wounded, one for all when three are hurt |
| Paladin | 30 | Mace, hammer, claymore, sword | Fights hand to hand, calls judgement, saves a comrade below 40% health |
| Ranger | 25 | Bows | An archer who also lets arrows rain |

**The staff decides the magic.** A mage casts the school his equipment makes strongest: fire with a fire staff, frost with a frost staff. A plain wizard staff is good at all three, so he uses them all. Robes and trinkets with spell power count.

Spells cost nothing, like arrows. A pack can make soldiers pay with runes from their own pack: `"cast_cost": "soldier"`, see the pyromancer in [the example](examples/README.md).

A caster needs his staff. Without it he fights with what he has. He does not cast through a comrade.

If the mod is removed, a mage acts as militia, a paladin as a man at arms and a ranger as an archer. They remember what they were and are it again when the mod returns.

### Spells that have been cast by soldiers

Each of these was cast by a soldier of the delivered class with a real staff or bow, on a server beside 85 jars of the target pack, and hit or healed:

| Mod | Spells |
|---|---|
| Wizards | `fire_scorch`, `fire_blast`, `fireball`, `fire_breath`, `fire_meteor`, `frost_shard`, `frostbolt`, `frost_nova`, `frost_lance`, `arcane_bolt`, `arcane_blast`, `arcane_missile`, `arcane_explosion`, `arcane_beam`. `fire_slash` in a test class only |
| Paladins & Priests | `heal`, `flash_heal`, `circle_of_healing`, `holy_shock`, `judgement` |
| Archers | `rain_of_arrows`, `magic_arrow` |

**All other spells are candidates, not working integrations.** That includes the rest of these three mods, Elemental Wizards, Rogues & Warriors, Berserker, Forcemaster, Druids and Bards. Spells that summon, move the caster or strengthen the caster have not been tried.

### In a class file

```json
{ "id": "wizards:fire_blast", "use": "attack", "priority": 5, "strongest_school": true }
{ "id": "paladins:judgement", "use": "attack", "priority": 6, "keep_distance": false }
{ "id": "paladins:circle_of_healing", "use": "heal", "priority": 12, "ally_health_below": 0.75, "min_wounded": 3 }
```

- `priority`: the highest one that can be cast now wins. A blow counts as 0, a shot as -2.
- `strongest_school`: only while no other school of this class is stronger with what he wears.
- `keep_distance`: `false` for somebody who fights hand to hand and casts in passing. Otherwise he stays as far away as his spells reach.

## Trinkets

With Curios the soldier's screen has a further row. What fits, what it does and whether it drops is up to Curios and the item. Which places a soldier has is data: `data/bannerhost/curios/entities/soldier.json`. Add another file of that kind for more, up to nine are shown.

## Money

A price in gold can also be paid in the coins of Numismatic Overhaul: 50 bronze for each gold nugget. The purse is used first, then coins in the inventory with change, then gold. `numismatic_bronze_per_nugget` changes the rate, 0 switches it off.

A price can also be in this money alone: `{ "type": "numismatic", "bronze": 250 }`. Without the mod nobody can pay that.

## Packs balanced around forging

Buying armour for ingots and gold bypasses mods like Overgeared. `sell_equipment = false` in `config/bannerhost-server.toml` switches it off:

- The soldier's screen offers promotions only.
- Whoever is hired brings stone weapons and leather at best. Mages and priests bring a simple wand, archers a plain bow.
- Prices stay the same. What a trained man costs is his training.
- Soldiers who already have iron keep it.

Players then make the equipment themselves and put it on their soldiers. A pack simply ships that file.

What a recruit brings in that case is `basic_equipment` in his `recruitment` file. A file without it means the same either way.

With Overgeared installed, whatever the setting, the iron spear, pike and halberd of Bannerhost need forged heads: a spear head and two sticks, a spear head and three sticks, or a spear head, an axe head and two sticks. The recipes are called `overgeared:bannerhost/iron_spear` and so on, because OverForged would otherwise turn them into work at the anvil.

## Two-handed weapons

Better Combat knows which weapons need both hands. Without it the tag `bannerhost:two_handed` decides. It holds what Better Combat says about every weapon of Epic Knights and its add-ons, Spartan Weaponry and the RPG Series, and a test compares the two.

## Known limits

- **Weapon Leveling 3.2.0 removes the damage value of Ranged Weapon API from bows.** Archers' spells are calculated from it. Soldiers then use the damage of their own arrows. Bannerhost does nothing about it for players.
- Staffs of Elemental Wizards cannot be used, because none of these classes casts those schools.
- Epic Knights' heavy crossbow is not supported. Spartan's is.
