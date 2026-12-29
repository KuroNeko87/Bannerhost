# Morale

Every soldier has morale from -100 to 100. Part of it he carries with him. It changes with events and drifts back to rest, one point in 5 seconds. The other part is what is around him, looked at once a second. Nobody has to look after it: soldiers left alone are steady.

| Around him, within 16 blocks | |
|---|---|
| Each comrade | +3, at most +30 |
| Each enemy | -5, big ones up to four times that, creatures weaker than a zombie less, at most -80 |
| His owner or a commander | +10 |
| A place in the ranks | +5 |
| Below half health, below a quarter | -10, -40 |

| Event | |
|---|---|
| He kills an enemy, a comrade nearby does | +10, +3, less for creatures weaker than a zombie |
| A comrade dies nearby | -8 |
| His owner dies nearby | -30 |
| Rallied | +40, at most every 20 seconds |
| A victory | +15 |
| Food, for each point of hunger | +3 |
| Rotten flesh and other bad food | -30 |

Kills, food, rallies and victories lift him at most 25 above rest. Discipline makes every event that costs morale smaller, see [ranks](CLASSES.md#ranks). It does not make enemies fewer: an elite soldier alone against many stands while he is unhurt and runs when he is badly wounded.

| Mood | Morale | What it does |
|---|---|---|
| Eager | Above 50 | +1 damage, +1 armour, 5% faster, 1 more experience for each hit |
| Steady | | Nothing |
| Shaken | Below -30 | The same, less |
| Broken | -60 or lower with enemies near | He runs |

## Flight

A broken soldier drops what he was told and runs to the rally point, to the leader he follows, or away from the enemy, never through him. His orders are kept. Driven into a corner he fights.

He stops when no enemy has been near for 5 seconds, when his morale is above -25 again, or when he is rallied: by **Regroup** on the squad screen or by using the **Muster Banner**. The first call always stops him, and for 10 seconds he holds out whatever he faces. A second call within 20 seconds only helps if his morale allows it.

He remembers the place he ran from. While enemies are still there he does not walk back into it by himself, whatever his standing order is. He goes back when they are gone, after 5 minutes, or at once when he is rallied or gets a new order.

The owner is told when somebody runs, and the squad screen counts them.

## Food

Sneak and use food on a soldier. It heals him by its hunger points and cheers him up. It is never needed.

## Victory

When a player's soldiers have killed at least 8 enemies in one fight, small ones counting less, and lost fewer than half as many, the horn sounds a victory 5 seconds after the last enemy.

## Settings

`serverconfig/bannerhost-server.toml`, section `morale`: `enabled`, `soldiers_flee`, `victory_kills`. All numbers above are data, `data/bannerhost/morale/default.json`.
