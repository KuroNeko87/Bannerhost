# Playing it with several people

The last test before 1.0 that no program can do. About an hour with two to four people, of whom at least one is not on the server's own network. One of them has no operator rights.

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
