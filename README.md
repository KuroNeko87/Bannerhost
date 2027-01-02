<h1 align="center"><img src="docs/branding/logo.png" alt="Bannerhost" width="800"></h1>

Raise, equip and command a persistent host of soldiers under your banner. For Minecraft 1.21.1, NeoForge. The branch `1.20.1` has the version for Forge.

![Knights with shields in front, pikemen behind them and archers on the crest of the hill, at sunset](docs/guide/img/army.jpg)

**Status: release candidate for 1.0. Test versions are on the [releases page](https://github.com/KuroNeko87/Bannerhost/releases). Everything planned for 1.0 is in it and [tested](docs/release/RC3.md). Open are a look at it with two players and the balance of a longer game. Worlds of 0.4 and later keep working. Make a backup all the same.** The way to 1.0 is in the [roadmap](docs/ROADMAP.md).

- One configurable soldier type. Classes, equipment and spells come from data packs.
- Works alone. The RPG Series (mages, priests, paladins, rangers), Epic Knights, Spartan Weaponry, Better Combat, Curios and Numismatic Overhaul are optional.
- Soldiers use real equipment with the same numbers a player gets from it.
- Ownership, command, faction and diplomacy are separate, and one service decides friend or foe for every attack, spell and heal.

| Document | Contents |
|---|---|
| **[Player guide](docs/guide/PLAYER_GUIDE.md)** | Installing, and from the first recruit to an army |
| [Prices](docs/guide/PRICES.md) | Promotions, recruits and equipment |
| [Settings](docs/guide/SETTINGS.md) | Everything in the settings file |
| [Guide for modpack makers](docs/guide/MODPACK_GUIDE.md) | What to change where |
| [CHANGELOG.md](CHANGELOG.md) | What each version brought |
| [ROADMAP.md](docs/ROADMAP.md) | Milestones to 1.0 and when each is finished |
| [CLASSES.md](docs/CLASSES.md) | Classes, promotions, and how packs change them |
| [ADVANCEMENTS.md](docs/ADVANCEMENTS.md) | All advancements, and the triggers for your own |
| [MORALE.md](docs/MORALE.md) | Courage, flight, rallying, food and victory |
| [ARMY.md](docs/ARMY.md) | Squads, army screen, patrols, garrisons and shared command |
| [INTEGRATIONS.md](docs/INTEGRATIONS.md) | Magic, trinkets, money and equipment of other mods |
| [examples](docs/examples/README.md) | A datapack to start from |
| [BETA.md](docs/BETA.md) | What was tested for 0.9, speed, known limits |
| [ORIGINAL.md](docs/ORIGINAL.md) | Every rule of Mine & Blade: Commander and what became of it |
| [PHASE0.md](docs/PHASE0.md) | What has been proven, and what has not |
| [DECISIONS.md](docs/DECISIONS.md) | Decisions and their reasons |
| [COMPATIBILITY.md](docs/COMPATIBILITY.md) | Epic Knights, bounties, loot and progression |
| [RECRUITMENT.md](docs/RECRUITMENT.md) | Boards, outposts and halls, and how packs change them |
| [PHASE1.md](docs/PHASE1.md) | The playable foundation |
| [PORT_1_21_1.md](docs/PORT_1_21_1.md) | State of the 1.21.1 version |
| [SOUNDS.md](docs/SOUNDS.md) | Horn calls and rules for replacing them |
| [PHASE2.md](docs/PHASE2.md) | Squads, formations and tactics |
| [THIRD_PARTY.md](docs/THIRD_PARTY.md) | Licenses, checksums and source revisions |

<p align="center"><img src="docs/branding/divider.png" alt="" width="800"></p>

## Playing

1. Find a recruitment outpost or a muster hall, or craft and place a **Recruitment Board**: planks, any banner, 2 paper and a gold ingot. A board lists people who look for service. Hire one, and he or she comes walking to you.
2. Right-click your soldier to give him equipment, orders and, after 40 experience, a promotion.
3. Craft a **Command Horn**. Use it to call soldiers to follow, sneak and use it to make them guard, use it on a block to send them there, or use it while looking at an enemy to attack. With the horn in hand, G opens the squads: up to 8, each with its own formation, patrol or garrison. **Army** there lists all your soldiers.
4. Monsters attack soldiers. Creepers do so only if `creepers_attack_soldiers` is on in `config/bannerhost-server.toml`.
5. Use a **Muster Banner** on the ground to name a rally point. Your soldiers nearby gather there, and so do new recruits. Sneak and use it to give the point up.

## Building

Java 21. Third-party jars are not included. Put these in `libs/`, then run `gradlew build`:

| File | Version |
|---|---|
| `spell_engine-neoforge-1.10.9+1.21.1.jar` | 1.10.9 |
| `spell_power-neoforge-1.6.0+1.21.1.jar` | 1.6.0 |
| `bettercombat-neoforge-2.4.0+1.21.1.jar` | 2.4.0 |
| `player-animation-lib-forge-2.0.4+1.21.1.jar` | 2.0.4 |
| `cloth-config-15.0.166-neoforge.jar` | 15.0.166 |
| `curios-neoforge-9.6.1-1.21.1.jar` | 9.6.1 |
| `numismaticoverhaul-1.21.1-2.0.1.jar` | 2.0.1 |
| `owo-lib-neoforge-0.12.15.6-beta.1+1.21.jar` | 0.12.15.6-beta.1 |

`gradlew runServer -PserverTest` runs the regression suite.

<p align="center"><img src="docs/branding/divider.png" alt="" width="800"></p>

## Credits

- Inspired by *Mine & Blade: Commander* by Nerd-Boy. All code and assets here are original.
- Bannerhost by KuroNeko87.
- Development of this mod was assisted by Claude AI.
- Logo and banners were made with AI image generation.

License: GPL-3.0-only. Other projects' licenses: [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md).
