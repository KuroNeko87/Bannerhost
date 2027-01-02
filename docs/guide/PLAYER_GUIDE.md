# Player guide

Bannerhost gives you soldiers who stay with you: people with names, whom you hire, equip, promote and lead.

## Installing

1. Install [NeoForge](https://neoforged.net) for **Minecraft 1.21.1**, version 21.1.200 or later. Bannerhost needs no other mod.
2. Put the Bannerhost file, `bannerhost-1.21.1-<version>.jar`, into the `mods` folder of the game. In a launcher such as Prism, CurseForge or Modrinth, that is the folder of the instance.
3. Playing on a server: the same file goes into the `mods` folder of the server **and** of every player.
4. Start the game. **Mods** in the main menu lists Bannerhost.

Bannerhost can join a world that exists already. Outposts and muster halls then appear only where nobody has been before, so craft a recruitment board or explore. Make a backup first.

**Updating:** close the game, replace the old file, never keep two. **Removing:** soldiers, boards and everything else of Bannerhost disappear from the world.

## Your first soldier

![The recruitment board](img/board.png) ![Who looks for service](img/board-screen.png)

1. **Find or build a recruitment board.** Outposts and muster halls stand in the biomes where villages do, outposts in forests too. Or craft a board from planks, any banner, 2 paper and a gold ingot.
2. **Hire somebody.** The board shows who is looking for service, what he can do and what he costs, mostly gold nuggets. He starts out of sight and walks to you.
3. **Give him equipment.** Right-click him. Weapons and armour from your inventory or from other mods work, as far as his class may use them. He fights with the same numbers you would.
4. **Craft a Command Horn.** Two leather, two gold nuggets and a gold ingot. Use it, and he follows you.

| | Recipe |
|---|---|
| Recruitment Board | `plank banner plank` / `paper gold ingot paper` / `plank – plank` |
| Command Horn | `gold nugget – –` / `leather gold ingot –` / `– leather gold nugget` |
| Muster Banner | Any banner, paper, ink sac, in any order |
| Stone Spear, Iron Spear | One stone or iron ingot on two sticks, from corner to corner |
| Iron Pike | `– iron iron` / `– stick iron` / `stick stick –` |
| Iron Halberd | `iron iron iron` / `iron stick –` / `stick – –` |

With Overgeared, spear, pike and halberd get forged heads instead.

## The horn

| Do this with the horn in hand | Order |
|---|---|
| Use | Follow me |
| Sneak and use | Guard here |
| Use on a block | Go there |
| Use while looking at an enemy | Attack it |
| Use on your own soldier | Pick him for the next order, or let him go |
| **Alt and 1 to 8** | Select a squad, or let it go |
| **G** | Squad screen |

Who obeys: those you selected or picked. With nobody selected, everybody within 15 blocks. A squad hears you as a whole if one of its soldiers does. All keys can be changed in the controls.

## Squads

Up to 8 per player. Pick soldiers, open the squad screen and press **+** behind a number. With nobody picked, everybody in earshot without a squad joins.

![The squad screen](img/squad-screen.png)

![A square, outlined while its commander holds the horn](img/square.png)

| Formation | For |
|---|---|
| Line | Open battle. Shields in front, spears behind them, archers last |
| Column | Roads, bridges, caves |
| Wedge | Breaking into a group |
| Square | Being surrounded. Archers and healers stand inside |
| Loose | Creepers and arrows |
| None | Everybody finds his own place |

**Engage** lets them leave the ranks for enemies nearby. **Hold** keeps them in line, and they fight only what comes close.

| Order on the screen | What happens |
|---|---|
| Retreat | They stop fighting and fall back to the rally point or to you. Archers cover them |
| Regroup | They stop chasing and go back to their places. Rallies those who flee |
| Flank | They go round the enemy you look at and strike from the side. With several squads the first attacks from the front |
| Patrol | They walk a route. Look at a place and press **Add point** for each one, then **Patrol** |
| Garrison | They keep posts all around a place |

A strike from behind at an enemy who is busy with somebody else does 25% more damage.

## The Muster Banner

Use it on the ground to name a rally point. Soldiers within 48 blocks come to it, new recruits walk there, and it is where a retreat ends. Sneak and use it to give the point up.

## Classes and ranks

![A soldier's own screen, with equipment, pack and offers](img/soldier-screen.png)

A soldier earns experience by fighting. After 40 a recruit can be promoted on his screen for a little gold, later steps need 100 or 150. All steps, recruits and equipment with their prices are in the [price list](PRICES.md).

![Recruit becomes Militia or Hunter. Militia: Man at Arms, then Knight or Sellsword, and Spearman, then Pikeman or Halberdier. Hunter: Archer, then Marksman, and Crossbowman, then Arbalestier](img/class-tree.png)

With Wizards, Paladins & Priests and Archers there are also mages, healers, paladins and rangers. Every class is explained in [CLASSES.md](../CLASSES.md).

Long service makes a **Veteran** and then an **Elite**. They cost nothing. They keep their nerve and their place in the ranks better.

## Morale

Comrades, a leader, a place in the ranks and victories give courage. Many enemies, wounds and the death of comrades take it. A soldier whose courage breaks runs. **Regroup** or the Muster Banner calls him back.

You do not have to look after it. Three habits help: do not send one man alone against ten, stay near your army, and share a meal (sneak and use food on a soldier, which also heals him).

## Your army far away

The army screen (**Army** on the squad screen) lists everybody, also those asleep in distant chunks or other dimensions, with health, order and place. Here you name squads and lend them to friends, see [ARMY.md](../ARMY.md#sharing-command).

![Everybody, wherever they are](img/army-screen.png) ![One squad, its name and who may lead it](img/army-squad.png)

- Soldiers who follow you come along through portals if they are close.
- They do not keep chunks loaded. A garrison far from every player sleeps, and nothing happens to it.
- They heal by themselves after 20 seconds without a fight.
- Who dies is dead, and drops his equipment and what he carried.

## Advancements

Press L. The page of Bannerhost opens with the first board you read, and leads on from there. The last goal is **The Full Host**: an Elite of each of the six final classes, all alive at once. [All of them](../ADVANCEMENTS.md).

## If something does not work

| | |
|---|---|
| "Nobody hears you" | Come within 15 blocks, or select the squad on the screen. Somebody else's soldiers need his permission |
| He will not take a weapon | His class may not use it. The class shows on his screen |
| He does not walk back to his post | He has fled from there and enemies are still near. Regroup |
| Soldiers attack a friend's soldiers, or do not attack an enemy's | Players are at peace until an operator says otherwise: `/bannerhost faction <player> set red`, the other one `blue`, then `/bannerhost diplomacy red blue enemy`, `neutral` or `ally` |
| Creepers ignore soldiers | On purpose. `creepers_attack_soldiers` in the [settings](SETTINGS.md) |
