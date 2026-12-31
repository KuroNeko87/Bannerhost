# Status

**2026-12-31: API-4, API-5 and API-6 are built and tested. API-7 and API-8 are done as far as they can be done here.** Branch `feature/public-command-api`. Nothing is merged or released. The API and Ancient Warfare are no condition for Bannerhost 1.0.

| | |
|---|---|
| Works | Everything in the [guide for developers](guide/DEVELOPERS.md) and the [guide for packs](guide/PACKS.md) |
| First consumer | [A bridge to Ancient Warfare](https://github.com/KuroNeko87/bannerhost-ancientwarfare), a mod of its own, runs with both unmodified mods: roster, orders, formations, patrol and garrison, 75 of 75 checks. Experimental, not released. Orders needed no change of the API. Friend and foe needed one addition, `serves`, now in 1.2 |

## Open before a merge

| | Who |
|---|---|
| [Controlled speed comparison](../BENCHMARK.md), and 50 to 500 foreign units measured | Once, when the branch is about to be merged |
| A mod developer who follows the guide without looking into Bannerhost, and a pack maker who does the same | People who did not build it. **Neither has happened.** Part of making the API stable. It holds up nothing else |
| [The license question](VERSIONING.md#license-a-decision-is-needed) for mods whose license does not go with the GPL | The maintainer. Not urgent: Ancient Warfare is GPL-3.0-or-later and needs no decision |
| Taking the mark "experimental" away | The bridge gives orders since 2026-12-31. Still wanted: the two people above |
