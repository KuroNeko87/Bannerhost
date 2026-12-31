# Settings

Everything is in `config/bannerhost-server.toml` on the server, or on your own computer for singleplayer. A copy in the `serverconfig` folder of a world counts for that world alone. Changes work without a restart. Prices, classes, ranks, morale and recruits are data, see the [guide for modpack makers](MODPACK_GUIDE.md).

## `army`

| Setting | Default | Range | |
|---|---|---|---|
| `max_soldiers_per_player` | 100 | 0 to 10000 | Living soldiers one player may own. |
| `horn_range` | 15 | 1 to 128 | How close a soldier must be to obey the command horn, in blocks. |
| `horn_audible_distance` | 64 | 8 to 256 | How far players hear a horn call, in blocks. Only the sound: horn_range decides which soldiers obey. |
| `sell_equipment` | true |  | Whether equipment can be bought on the screen of a soldier. When false nothing is sold, and whoever is hired brings stone weapons and leather at best, so that players have to make the equipment of their army. For packs that are balanced around crafting it. |
| `numismatic_bronze_per_nugget` | 50 | 0 to 10000 | With Numismatic Overhaul: how many bronze coins one gold nugget of a price is worth. Such prices can then be paid either way. 0 means only in gold. |
| `patrol_rest_seconds` | 5 | 0 to 3600 | How long a patrol rests at each point of its route, in seconds. |
| `garrison_radius` | 10 | 3 to 32 | How far from its middle the posts of a garrison are, in blocks. |
| `garrison_rounds_seconds` | 45 | 0 to 36000 | About how often two soldiers of a garrison change places, in seconds. 0 means never. |
| `rally_range` | 48 | 8 to 128 | How far away soldiers answer the muster banner, and how far from its rally point a board may be for new recruits to go there. |
| `chase_distance` | 24 | 4 to 128 | How far a soldier under orders chases an enemy, measured from its post or leader. |
| `heal_out_of_combat` | true |  | Soldiers recover 1 health every 3 seconds after 20 seconds without combat. |
| `followers_change_dimension` | true |  | Soldiers who follow a player go with him into other dimensions. Those who cannot come stand guard where they are. |
| `follower_travel_range` | 24 | 4 to 64 | How close to the player a follower must have been when he left. |
| `forbidden_dimensions` | empty | list | Dimensions that followers do not enter, for example "minecraft:the_end". |

## `recruitment`

| Setting | Default | Range | |
|---|---|---|---|
| `places_per_board` | 4 | 1 to 6 | How many people look for service at one recruitment board. A recruitment pool in a data pack can say otherwise. Prices, classes and equipment are data too. |
| `minutes_per_recruit` | 20 | 1 to 10000 | Minutes until the next one arrives at a board. When it is full, the one who has waited longest leaves. A pool can say otherwise. |

## `combat`

| Setting | Default | Range | |
|---|---|---|---|
| `melee_attackers_per_target` | 4 | 1 to 100 | Soldiers fighting one target hand to hand. Wide targets allow more, cramped ones fewer. Long weapons count half. |
| `ranged_attackers_per_target` | 8 | 1 to 100 | Archers shooting at one target. |
| `casters_per_target` | 3 | 1 to 100 | Casters attacking one target. |
| `damage_immunity` | FOLLOW_WEAPON_MOD |  | Invulnerability after a hit, only for hits by soldiers. FOLLOW_WEAPON_MOD does what Better Combat is set to, and vanilla behaviour without it. |
| `boss_damage_multiplier` | 1.0 | 0 to 100 | Damage of soldiers against entities in the tag bannerhost:bosses. |
| `crowd_damage_falloff` | 0.0 | 0 to 1 | Damage lost for each further soldier on the same target. 0.05 means 5% less each, never below 25%. |
| `extra_damage_from_behind` | 0.25 | 0 to 10 | Extra damage when a soldier strikes from behind at an enemy who is busy with somebody else. 0.25 means 25% more. 0 switches it off. |
| `cover_seconds` | 8 | 0 to 60 | On a retreat archers and casters stand and shoot until the others have passed them, at most this many seconds. 0 means everybody falls back at once. |
| `refused_modifiers` | `dungeon_difficulty:` | list | Attribute modifiers whose name starts with one of these are removed from soldiers. Without this, Dungeon Difficulty would strengthen them for good. |

## `morale`

How brave soldiers are. The weights are data: data/bannerhost/morale/default.json. Ranks are in data/bannerhost/military_rank.

| Setting | Default | Range | |
|---|---|---|---|
| `enabled` | true |  | Soldiers have morale. Without it they fight to the end, neither better nor worse for what happens around them. |
| `soldiers_flee` | true |  | Soldiers whose morale breaks run from the fight until they are rallied or safe. |
| `experience_from_one_enemy` | 20 | 0 to 1000000 | The most experience one soldier can gain from one enemy of ordinary health. Enemies with more health give up to four times that. 0 means no limit. |
| `victory_kills` | 8 | 0 to 10000 | The horn announces a victory when a player's soldiers have killed at least this many enemies in one fight and lost fewer than half as many. 0 switches it off. |

## `monsters`

Whether monsters attack soldiers that did nothing to them.

| Setting | Default | Range | |
|---|---|---|---|
| `attack_soldiers` | true |  | Monsters that hunt players also hunt soldiers, after everything else they hunt. |
| `creepers_attack_soldiers` | false |  | Creepers too. Off by default, because they would blow up guarded buildings. |
| `also_attack` | empty | list | Entity types or #tags that hunt soldiers although they would not by themselves, for example monsters with their own targeting code. Applies to monsters loaded afterwards. Creatures with a brain instead of goals cannot be added. The tag bannerhost:attacks_soldiers does the same. |
| `never_attack` | empty | list | Entity types or #tags that never hunt soldiers. Stronger than also_attack. The tag bannerhost:ignores_soldiers does the same. |

## `kill_rewards`

What an owner gets for a kill made by a soldier. The owner must be online.

| Setting | Default | Range | |
|---|---|---|---|
| `player_only_loot` | false |  | Loot that normally needs a player kill. |
| `experience` | false |  | Experience orbs. |
| `kill_credit` | false |  | Advancements and statistics. |
| `bountiful_nearby_players` | false |  | Bountiful only: a kill by soldiers alone counts for the bounties of every player nearby, as Bountiful does it by itself. A kill that a player took part in always counts. |
