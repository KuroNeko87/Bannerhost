# Managing an army

Nothing here needs a command line. The horn, the squad screen (G with the horn in hand) and the army screen are enough.

## Squads

- A squad is a number from 1 to 8 that soldiers belong to until you change it. It keeps its members, name, formation, order and duty through deaths, travel and restarts.
- With the horn in hand, **Alt and a number** selects a squad or lets it go. The keys can be changed in the controls.
- Pick soldiers with the horn and press **+** behind a squad on the squad screen, or move them one by one on the army screen, wherever they are.

## The army screen

Open it with **Army** on the squad screen, or give it a key of its own in the controls. It lists every soldier with squad, class, rank, health, morale, order, place and distance, also those who are asleep in a distant chunk or in another dimension.

- Choose a soldier for **Equipment**, which includes promotion and works up to 48 blocks away. **Pick** adds him to the next order. The arrows move him to another squad.
- Choose a squad by its number to name it and to share its command.

## Patrol

1. Select a squad.
2. Look at a place and press **Add point**. Repeat it for every point: at most 16, each at most 64 blocks from the one before.
3. Press **Patrol**. The squad walks from point to point in its formation, rests at each for 5 seconds, and starts again after the last one.

They fight what they meet and go on afterwards. Whoever was left behind joins in again. Any other order ends the patrol but keeps the route, so **Patrol** alone starts it again. **Add point** after a patrol begins a new route.

## Garrison

Look at a place and press **Garrison**. Every member takes a post of his own within 10 blocks of it, returns there after a fight, and now and then two of them change places. Soldiers who join the squad later get a post too. Any other order ends it. **Regroup** does not: it only rallies those who flee.

## Sleeping chunks

Soldiers keep no chunks loaded. A patrol or garrison whose chunks are asleep stands still and goes on when somebody comes near. A patrol leaves out points in sleeping chunks.

## Sharing command

The owner opens a squad on the army screen and sees the other players of the server. For each he can switch three rights on and off:

| Right | What it allows |
|---|---|
| Lead | Orders with a horn of his own, on the squad screen and in the world |
| Gear | Opening the equipment of these soldiers, and feeding them |
| Rank | Promoting them, at his own cost. Needs Gear too, which opens their screen |

He then finds **Other army** on his army screen. It switches between his own soldiers and those he was given, and his horn commands the ones he sees there. Only the owner can name squads, move soldiers between them, dismiss anybody or give rights.

When a right to lead is taken back, soldiers who follow that player stand guard where they are.

## Settings

`serverconfig/bannerhost-server.toml`: `patrol_rest_seconds`, `garrison_radius`, `garrison_rounds_seconds` (0 for no changes of place).
