# Tests of the API

| Test | Milestone | State |
|---|---|---|
| Contracts compile against Minecraft 1.21.1 and NeoForge 21.1.269 | API-0 | Passed 2026-12-30 |
| Two consumers compile using only the contracts: a wolf, and a bridge between Bannerhost and Ancient Warfare | API-0 | Passed 2026-12-30. The bridge has not run, half of it does not exist |
| Life: packed, revived, revived at once, dead, a mod that cannot tell, died in the item, asleep | API-0 | Prototype, passed |
| Identity: copied contract, two bodies, the mod changes its mind, 16 combinations after a crash | API-0 | Prototype, passed |
| Rights: sold, bought back, given away under command, lent with and without the mod's consent, taking in | API-0 | Prototype, passed |
| Whose word counts: command taken back, not asked for again by patrols, time or restart, needs of his own, refused, attack and back | API-0 | Prototype, passed |
| Abilities: an order he cannot follow, a soldier who becomes a civilian and back, the simplest possible adapter | API-0 | Prototype, passed |
| Mods come and go: integration missing and back, Bannerhost missing, faulty adapter, strange data | API-0 | Prototype, passed |
| All of these together | API-0 | 65 of 65, five times in a row. One earlier run stood still while Minecraft made a chunk for the test site. Not seen again, cause unknown |
| A real restart of the server | API-0 | Prototype, 3 of 3 |
| Three rules broken on purpose: duties ask again, a lent squad is enough, the mod is not asked for the body | API-0 | Noticed each time. For the third a test had to be added first |
| Speed with 50 to 500 | API-0 | [Baseline](audits/2026-12-30-baseline.md), [after the correction for crowds](audits/2026-12-30-crowds.md) |
| Complete suite of Bannerhost as the starting point | API-0 | 0.9.2: 386 of 386 alone. Beside the pack see [PHASE2.md](../PHASE2.md) |
| Bannerhost's complete suite on the branch | API-1 | 386 of 386, again after API-3 |
| All tests of the prototype against the real roster, and the new ones below | API-1 | 131 of 131 |
| Old messages, a new order in the middle of an offer, a question, a release, a sale | API-1 | Passed |
| Taking in, dismissing and hints many times over | API-1 | Passed |
| Lent right taken back, unit moved, right refused by the mod, sale, while an order stands | API-1 | Passed |
| An adapter that fails in each of its methods, in all, once, or gives no answer. Bannerhost falls silent | API-1 | Passed |
| 300 random changes between the mod's own command item and Bannerhost, and 50 of each within one tick | API-1 | Passed |
| Wrong thread, two adapters for one type, double ids, ready-made walking | API-1 | Passed |
| A real restart of the server with the normal save file | API-1 | 3 of 3 |
| Four rules broken on purpose: old releases count, command never runs out, rights are asked only once, newer orders in the middle are overlooked | API-1 | Noticed each time, by 3 to 5 tests |
| Speed against the version before, five runs each | API-1 | [Not decided](audits/2026-12-31-api1.md) |
| Temporary units, duties that need the owner's right, a file from a newer version, unknown entries | API-2 | Passed |
| Server killed at a random moment, with saves whole and half done before it, the same world again each time | API-2 | Passed. 8 checks before the test was corrected, whose notes had outlived a deleted world, and 5 of 5 afterwards |
| Mixed squad of soldiers and mercenaries: joining, strength, one side, every order of the horn, all five formations, archers behind, on the march | API-3 | Passed |
| Attack and back into line. Retreat at once, and calm again in place. Regroup. Flank with somebody who cannot attack | API-3 | Passed |
| Patrol with one who has another task and one who is hungry: nobody waits, nobody is taken away. Garrison posts | API-3 | Passed |
| Those who do not obey are not counted, the reason is told, a sold one is out at once | API-3 | Passed |
| Iron golems with twice the room, moved by the ready-made walker, in all five formations | API-3 | Passed |
| A squad lent to a friend, with and without the mod's consent, and taken back | API-3 | Passed |
| The leader leaves the server or goes to another world | API-3 | Passed |
| Horn on one's own mercenary, on somebody else's, twice, and without the horn | API-3 | Passed |
| After every way of letting go: no order, no place, no path, no goal of Bannerhost's | API-3 | Passed |
| Two voices in all nine combinations and either order, treaty, veto against orders, targets, self-defence and damage from anywhere, a voice that fails | API-4 | 23 of 23, with `serves` since 1.2 |
| Two real games on a server: taken in by a real click, picked, lent with and without the mod's consent, consent withdrawn, let go on the screen | API-4, API-5 | 9 of 9. The ordinary test of two games: 28 of 28 |
| Army screen: mod, state, own lines and screen, packed ones, forged messages of strangers and of friends with a lent squad | API-5 | Passed |
| Settings: orders refused, limit | API-5 | Passed |
| Courage, events once each and afterwards, profiles from packs, a wrong file | API-6 | Passed |
| Summoned creature, treaties between mercenaries | API-7 | Passed |
| Mixed squads, all together | API-3 to 7 | 73 of 73 |
| The bridge with the real Ancient Warfare 3.0.0-alpha.12: who can serve, packed, new body, copy, sold with and without a contract, fallen, nothing written into his data | API-7 | 11 of 11 |
| Bridge 0.3.0 with Ancient Warfare 3.0.0-alpha.12.1 (`6ce133d`): follow, go, attack, retreat, regroup, patrol, garrison, formations, baton against horn, hunger, medic, refusals, packed, sold, fallen, restart with an order, friend and foe among players | API-7 | 75 of 75 |
| Beside the 1.21.1 pack: mixed squads 73, friend or foe 19, the rules 136, the integrations with magic, money, trinkets and equipment 87 | API-8 | All passed. A villager in a test had to become a pig, because a mod of the pack replaces villagers |
| Bannerhost's complete suite after API-3, after API-5 and after API-6 | API-8 | 386 of 386 each time |
| Everything else in [API_ROADMAP.md](API_ROADMAP.md) | API-7, API-8 | Not made |

## What has to be shown before a milestone counts

- Every line of [Life of an assignment](ARCHITECTURE.md#life-of-an-assignment) and [Whose word counts](ARCHITECTURE.md#whose-word-counts) has a test of its own, first with the prototype, then with the real roster.
- For each rule about rights, identity and taking back, the rule is broken on purpose once, and a test has to notice.
- Bannerhost's complete suite passes unchanged, without any other mod.
- Speed is compared with a run of the version before, on the same day and computer. More than 5% slower for soldiers needs a reason.
- What ran only in a prototype is called that.
