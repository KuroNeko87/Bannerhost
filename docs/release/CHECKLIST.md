# From here to 1.0

The API for other mods and Ancient Warfare are not on this list and do not hold it up.

| | | State |
|---|---|---|
| Guides: player, prices, settings, modpacks | [guide](../guide/PLAYER_GUIDE.md) | Written, with pictures of the screens and of an army |
| Change log | [CHANGELOG.md](../../CHANGELOG.md) | Written |
| Text for the release pages | [PAGE.md](PAGE.md) | Draft |
| Several players | [MULTIPLAYER_TEST.md](MULTIPLAYER_TEST.md) | Two real games pass 31 checks, also over a slow and uneven line. Open: a look at it with two accounts |
| Balance of a longer game | The same page | Open |
| Better Combat and the GPL | [LICENSING.md](../LICENSING.md) | **Decided on 2026-12-31**: optional interoperability stays, no exception |
| Known faults listed on GitHub | | Open |
| Wiki | `python3 tools/wiki.py` makes 17 pages from the documents, links checked. `--publish` puts them online | Online |

## Release candidate

**[Candidate 3](RC3.md)** adds the advancements, a wish of the maintainer on 2027-01-02. [Candidate 2](RC2.md) passed steps 1 to 5 on 2026-12-31, candidate 1 failed at step 5. Step 6 is open: a program has followed the guide, a newcomer has not.

Only corrections after this point. Then once more, everything, with the very jar that is to be released:

1. Complete suite alone, then beside the supported mods, then beside the full pack
2. Worlds of 0.4.0 to 0.9.x (`old_read`), and mods taken away and brought back (`mods_*`)
3. Restarts and crashes (`persist_*`, `crash_*`, `travel_*`, `army_*`)
4. Two real games on a server (`net`), pictures of all screens
5. `max_soldiers_per_player` soldiers for an hour, memory watched
6. A new installation by the guide alone, by somebody who has not seen the mod

## Release

1. Version 1.0.0, change log with date, tag `v1.0.0`, jar built from the tag, its SHA-256 written down
2. Publish only after the maintainer's word: GitHub first, then the mod pages
