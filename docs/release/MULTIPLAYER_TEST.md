# Two accounts on one computer

Enough for 1.0. About 20 minutes. Two real games on a dedicated server already play through hiring, shared command, journeys, giving soldiers away and leaving (31 checks), also over a line with a ping of 250 to 350 ms and dropouts of 0.7 seconds. What is left is how it looks and feels.

1. An instance with NeoForge for 1.21.1 and `bannerhost`, nothing else, and a copy of it. The launcher does not start the same one twice.
2. Start the first with account A, the copy with account B. F3 and P in both, so that a game does not pause when the other window is in front.
3. A makes a creative world and opens it to LAN with commands allowed. B joins through the multiplayer screen.

| | Do this | Right if |
|---|---|---|
| 1 | A walks with ten soldiers in line through a gate and over a bridge. Watch B's window | They walk, they do not slide or jump |
| 2 | A places ten zombies with spawn eggs, B stands beside | The fight looks the same in both windows. Nobody hits B |
| 3 | A lends a squad to B on the army screen, B leads it away, A takes it back | It is clear on both screens what happened, without reading the guide |
| 4 | A leaves while soldiers follow him and comes back | Everybody is there |

If something is wrong, keep `latest.log` of both before the next start.

# Playing it with several people

For whoever has a group. 1.0 does not wait for it. About an hour with two to four people, of whom at least one is not on the server's own network. One of them has no operator rights.

## Preparation

1. The same pack and the same `bannerhost` jar on the server and for everybody. A new world, or a copy of one.
2. On the server: `config/bannerhost-server.toml` as delivered.
3. Everybody gets some gold, planks, a banner, paper, leather, a few weapons and armour.
4. Two of them call themselves A and B. Everybody else plays along with A or B.

Make a copy of `latest.log` from the server and from everybody who saw something wrong, right afterwards. The next start replaces it.

## The list

| | Do this | Right if |
|---|---|---|
| 1 | A and B stand at the same board and both click the same recruit | One gets him, the other keeps the gold |
| 2 | Each hires five and names a squad | Nobody sees or commands the other's soldiers |
| 3 | A opens a soldier's equipment, B tries the same one | B cannot |
| 4 | A marches with ten in line through a gate and over a bridge, B watches from the side | It looks right for B too. No jumping back and forth |
| 5 | Both armies fight the same crowd of monsters | Nobody hits the other's soldiers by accident. No more than a short jerk |
| 6 | An operator types `/bannerhost faction A set red`, `/bannerhost faction B set blue`, `/bannerhost diplomacy red blue enemy`. A small battle, then the last line with `neutral` | They fight, and stop |
| 7 | A gives B the right to lead a squad. B leads it away. A takes the right back | The squad stands guard where it is |
| 8 | A leaves the server while his soldiers follow him, and comes back after five minutes | They stand where he left them. Nothing is lost |
| 9 | A goes through a portal with ten followers, B stays | They come after him. B sees them leave |
| 10 | A dies with followers | They stand guard |
| 11 | A garrison is left behind, everybody walks 500 blocks away and returns | It is still complete |
| 12 | A gives a soldier to B with `/bannerhost give` | He obeys B only, with his equipment |
| 13 | The server is stopped and started | Squads, names, orders, health and equipment as before |
| 14 | The person with the slowest connection commands | Orders arrive. The answer above the hotbar appears within a second |

## To write down

- Number of players and soldiers, the server's hardware, and the tick time (`/neoforge tps`) while standing and in the biggest fight.
- What was confusing without an explanation. That is as valuable as a fault.
- For each fault: what was done, what happened, who saw it, and the time.

# Judging the balance

While playing an ordinary game, not in one session:

| Question | Worth noting |
|---|---|
| How long until the first recruit, the first promotion, the first veteran? | Too slow, right, too fast |
| Is there ever a reason not to have as many soldiers as possible? | |
| Is gold for soldiers ever short, or always plentiful? | |
| Do soldiers die too often, or never? | Which class, against what |
| Does a well led small squad beat a badly led big one? | |
| Do soldiers make your own fighting pointless? | |
| Is morale noticed, and does it feel fair? | |
| Which classes do you never choose? | |

Everything behind these questions is a number in the [settings](../guide/SETTINGS.md) or in [data](../guide/PRICES.md), and can be changed without new code.
