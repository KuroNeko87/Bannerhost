# Issues

| | What | Where | State |
|---|---|---|---|
| API-I1 | `Standing.side()` built a text at each question about friend or foe | `allegiance/Standing` | **Corrected in 0.9.2.** [Measured](audits/2026-12-30-crowds.md) |
| API-I2 | `Command.attack` and others report listeners, not those who obey | `host/Command` | Harmless with soldiers. API-3 |
| API-I3 | Free ground is measured with a soldier's size | `Ranks`, `Duties` | API-3 |
| API-I4 | The version number in `bannerhost.dat` is written but not read | `host/HostStore` | API-2 |
| API-I5 | Minecraft's teams and FTB Teams are not asked about friends | `allegiance/Allegiance` | Question for the maintainer, not needed for the API |
| API-I6 | What FTB claims do to soldiers has not been tried | | Open |
| API-I7 | With 500 soldiers single ticks still take about 100 ms, mostly path finding and Minecraft's own collisions | | Known limit. Above the 200 that 1.0 aims at |
| API-I8 | An example mod's soldier taken in at the moment he appeared was offered his order twice, which took him from his mod's own command. Sold at that moment, he was not let go | Prototype | Corrected. Both cases are tested, and have to be again in API-2 |
| API-I9 | Soldiers may be about 4 to 6% slower on the branch. Five runs of each version, but runs of the same version differ by up to 14% | `Member` | Open. Nothing in the changed code explains it. To be measured again before a merge |
| API-I10 | A dismissal, a failed offer and the ready-made walker each left units in the wrong state for a moment or longer. Another adapter took over from a broken one | `foreign` | Corrected before the first commit, each has a test |
