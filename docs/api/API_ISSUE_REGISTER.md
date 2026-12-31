# Issues

| | What | Where | State |
|---|---|---|---|
| API-I1 | `Standing.side()` built a text at each question about friend or foe | `allegiance/Standing` | **Corrected in 0.9.2.** [Measured](audits/2026-12-30-crowds.md) |
| API-I2 | `Command.attack` and others report listeners, not those who obey | `host/Command` | **Corrected in API-3** |
| API-I3 | Free ground is measured with a soldier's size | `Ranks`, `Duties` | **Corrected in API-3.** Left: sent somewhere without a formation, big units stand a block apart like soldiers |
| API-I4 | The version number in `bannerhost.dat` is written but not read | `host/HostStore` | **Corrected in API-2.** A newer file is kept as `bannerhost.dat_newer`, and what is unknown is written back. This helps only from this version on: 0.9.2 and earlier drop foreign units from the file |
| API-I5 | Minecraft's teams and FTB Teams are not asked about friends | `allegiance/Allegiance` | Question for the maintainer, not needed for the API |
| API-I6 | What FTB claims do to soldiers has not been tried | | Open |
| API-I7 | With 500 soldiers single ticks still take about 100 ms, mostly path finding and Minecraft's own collisions | | Known limit. Above the 200 that 1.0 aims at |
| API-I8 | An example mod's soldier taken in at the moment he appeared was offered his order twice, which took him from his mod's own command. Sold at that moment, he was not let go | Prototype | Corrected. Both cases are tested, and have to be again in API-2 |
| API-I9 | Soldiers may be about 4 to 6% slower on the branch. Five runs of each version, but runs of the same version differ by up to 14% | `Member` | Inconclusive, not a confirmed regression. Measured again with [the new method](../BENCHMARK.md) before a merge |
| API-I10 | A dismissal, a failed offer and the ready-made walker each left units in the wrong state for a moment or longer. Another adapter took over from a broken one | `foreign` | Corrected before the first commit, each has a test |
| API-I11 | Between API-2 and API-5 a player cannot let go of a foreign unit without his own mod or a command | | **Corrected in API-5** |
| API-I12 | Foreign units do not count towards `max_soldiers_per_player` | `foreign` | **Corrected in API-5**: `count_towards_limit`, off as delivered |
| API-I13 | The ready-made walker left an iron golem 2.7 blocks short of his place now and then, because path finding was content | `foreign/March` | Corrected, found beside the pack |
| API-I14 | Outlines for foreign units need a mixin into the client. If another mod prevents it, only Bannerhost's soldiers are outlined | `client/mixin` | Accepted |
