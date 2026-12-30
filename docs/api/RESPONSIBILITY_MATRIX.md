# Who decides what

Exactly one side decides about each thing. "Mod" is the mod that owns the unit.

| Matter | Bannerhost soldier | Foreign unit | The other side's part |
|---|---|---|---|
| Whether it exists, its body | Bannerhost | Mod | Bannerhost never creates, copies or removes it |
| UUID of the person | Bannerhost | Mod | Bannerhost remembers it |
| Which body counts | Bannerhost | Mod, `bodyOf` | Bannerhost commands that one and no other |
| Owner | Bannerhost | Mod | Bannerhost reads it. A new owner ends the assignment |
| Who may command it | Owner, commanders, squad rights | Mod **and** Bannerhost, both must agree | Asked at each order |
| Being on the roster | Always | Bannerhost, within `eligible` | |
| Squad, squad rights, names, route | Bannerhost | Bannerhost | Not told to the mod |
| Which order counts | Bannerhost | Bannerhost proposes, the mod accepts | The mod may refuse, pause, give up or take command back, with a reason |
| Where the place in the ranks is | Bannerhost | Bannerhost | The mod gives role and room |
| Walking | Bannerhost | Mod, or the walker if the mod asks for it | Never both |
| Choosing enemies | Bannerhost | Mod | ATTACK proposes one enemy |
| Blows, shots, spells, damage | Bannerhost | Mod | |
| Friend or foe between Bannerhost and others | Bannerhost and providers together | The same | The most peaceful answer, then vetoes |
| Friend or foe among the mod's own creatures | | Mod | Bannerhost is silent |
| Equipment, ammunition, food | Bannerhost | Mod | Hunger appears as "suspended" |
| Experience, rank, class | Bannerhost | Mod | At most shown |
| Morale | Bannerhost | Nobody, until API-6 | |
| Death, revival, packing up | Bannerhost | Mod | Bannerhost asks `whereabouts` and keeps the place in the squad |
| Hiring and paying | Bannerhost | Mod | |
| Journeys to other dimensions | Bannerhost | Mod | A follower left behind guards |
| Screen for equipment | Bannerhost | Mod, opened from the army screen in API-5 | |

What both could want at the same time is settled by [whose word counts](ARCHITECTURE.md#whose-word-counts).
