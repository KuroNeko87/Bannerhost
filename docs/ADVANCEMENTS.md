# Advancements

Bannerhost has a page of its own among the advancements (key L). It opens when you read a recruitment board for the first time.

Most of them look at the soldiers you have, wherever they are, loaded or not. It does not matter how you came to them, and worlds from older versions count at once.

![The page with its first and its later goals](guide/img/advancements.png)

## The army

| Name | For | Experience | ID |
|---|---|---|---|
| Bannerhost | Read the notices on a recruitment board |  | `root` |
| Help Wanted | Hire your first soldier |  | `first_soldier` |
| Sound the Horn | Give an order with the Command Horn |  | `first_order` |
| Rally Here | Set a rally point with the Muster Banner |  | `rally_point` |
| Dressed for the Job | Have a soldier with a weapon and a full set of armor |  | `dressed` |
| Learned a Trade | Promote a soldier |  | `promotion` |
| Top of the Trade | Have a soldier of a final class, like a Knight or a Marksman | 50 | `final_class` |
| Old Hand | Have a Veteran |  | `veteran` |
| Living Legend | Have an Elite | 100 | `elite` |
| The Full Host | Have an Elite Knight, Sellsword, Pikeman, Halberdier, Marksman and Arbalestier at once | 1000 | `full_host` |
| Band of Ten | Have 10 soldiers |  | `ten_soldiers` |
| A Proper Host | Have 50 soldiers | 250 | `fifty_soldiers` |
| Combined Arms | Have swords, polearms, bows and crossbows in one squad | 50 | `combined_arms` |

Classes and ranks are explained [here](CLASSES.md). The six soldiers of The Full Host need not be in one squad or in one place. They only have to be alive at the same time. Combined Arms needs a Man at Arms, a Spearman, an Archer and a Crossbowman, or what they can become.

## In battle

| Name | For | Experience | ID |
|---|---|---|---|
| The Day Is Ours | Let your soldiers win a battle |  | `victory` |
| Not One Lost | Win a battle against 20 enemies without losing a soldier | 250 | `no_losses` |
| Live to Fight Again | Retreat from an enemy, then win within five minutes | 50 | `retreat` |
| Hammer and Anvil | Win a battle with a flank attack | 50 | `flank` |
| Hold the Gate | Let a garrison win a battle while you are at least 48 blocks away | 50 | `garrison` |
| Hold the Line! | Call back a soldier who is running away | 50 | `stop_flight` |

A battle is won when your soldiers have killed at least `victory_kills` enemies in one fight, 8 as delivered, and lost fewer than half as many. Weak enemies count less. Your own kills do not count.

## Hidden

They show up only when you have them. Stop reading here if you would rather find out.

| Name | For | Experience | ID |
|---|---|---|---|
| Wrong Kind of Hospitality | Take a soldier to the Nether | 50 | `nether` |
| Too Many Chiefs | Give another player rights over one of your squads |  | `lend_squad` |
| They Had a Name | Lose a Veteran |  | `lost_veteran` |
| From Nobody to Knight | Make an Elite Knight of somebody who came to you as a Recruit | 250 | `nobody_to_knight` |

Somebody who was already more than a Recruit when this version came into your world is counted as hired in the class he had then.

## With the RPG Series

The first is there with Wizards, Paladins & Priests or Archers, the second needs all three.

| Name | For | Experience | ID |
|---|---|---|---|
| A Different Talent | Have a mage, a healer, a paladin or a ranger | 50 | `magic` |
| Circle of Masters | Have an Elite Archmage, Priest, Paladin and Ranger at once | 500 | `masters` |

## For modpack makers

They are ordinary advancements in `data/bannerhost/advancement`. A datapack replaces one with a file of the same name, and can add its own. A pack that allows fewer than 50 soldiers should change `fifty_soldiers`. To take one away, give it the criterion `minecraft:impossible` and no `display`.

Three triggers are there for quests and rewards of your own.

**`bannerhost:army`**, looked at every two seconds. All groups in `soldiers` must be there at the same time, with `same_squad` in one squad.

| In a group | Meaning | Left out |
|---|---|---|
| `class` | One class or a list | Any |
| `rank` | At least this rank | Any |
| `origin` | The class in which he was hired, or a list | Any |
| `dimension` | Where he is | Anywhere |
| `dressed` | Has a weapon and four pieces of armor. Only soldiers near a player are seen | No matter |
| `count` | How many | 1 |

```json
{ "trigger": "bannerhost:army", "conditions": { "soldiers": [ { "class": "bannerhost:knight", "rank": "bannerhost:veteran", "count": 5 } ], "same_squad": true } }
```

**`bannerhost:battle`**, when a battle has been won: `min_kills`, `max_losses`, `min_distance` (blocks between you and the nearest of those who fought), `garrison`, `after_retreat`, `with_flank_attack`.

**`bannerhost:deed`** with one `deed`:

| `deed` | Also |
|---|---|
| `read_board`, `rally_point`, `lend_squad` | |
| `order` | `order`: `follow`, `guard`, `go`, `attack`, `retreat`, `regroup`, `flank`, `garrison`, `patrol` |
| `promote` | `class`, the new one, and `rank` |
| `stop_flight`, `lose_soldier` | `class`, `rank` |
