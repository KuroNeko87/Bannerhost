<h1 align="center"><img src="docs/branding/logo.png" alt="Bannerhost" width="800"></h1>

Raise, equip and command a persistent host of soldiers under your banner. For Minecraft 1.20.1, Forge. New features go into the branch `main`, for 1.21.1 and NeoForge.

![Knights with shields in front, pikemen behind them and archers on the crest of the hill, at sunset](https://raw.githubusercontent.com/KuroNeko87/Bannerhost/main/docs/guide/img/army.jpg)

*An army in the version for 1.21.1.*

**Status: playable foundation finished (Phase 1), squads and formations in testing (Phase 2). Not meant for real worlds yet.**

- One configurable soldier type. Classes, equipment and spells come from data packs.
- Works alone. Better Combat, Spartan Weaponry and the RPG Series (Spell Engine) are optional.
- Soldiers use real equipment with the same numbers a player gets from it.
- Ownership, command, faction and diplomacy are separate, and one service decides friend or foe for every attack, spell and heal.

| Document | Contents |
|---|---|
| [PHASE0.md](docs/PHASE0.md) | What has been proven, and what has not |
| [DECISIONS.md](docs/DECISIONS.md) | Decisions and their reasons |
| [COMPATIBILITY.md](docs/COMPATIBILITY.md) | Epic Knights, bounties, loot and progression |
| [RECRUITMENT.md](docs/RECRUITMENT.md) | Boards, outposts and halls, and how packs change them |
| [PHASE1.md](docs/PHASE1.md) | The playable foundation |
| [PHASE2.md](docs/PHASE2.md) | Squads and formations, current phase |
| [THIRD_PARTY.md](docs/THIRD_PARTY.md) | Licenses, checksums and source revisions |

<p align="center"><img src="docs/branding/divider.png" alt="" width="800"></p>

## Playing

1. Find a recruitment outpost or a muster hall, or craft and place a **Recruitment Board**: planks, any banner, 2 paper and a gold ingot. A board lists people who look for service. Hire one, and he or she comes walking to you.
2. Right-click your soldier to give him equipment, orders and, after 100 experience, a promotion.
3. Craft a **Command Horn**. Use it to call soldiers to follow, sneak and use it to make them guard, use it on a block to send them there, or use it while looking at an enemy to attack. With the horn in hand, G opens the squads: up to 8, each with its own formation.
4. Monsters attack soldiers. Creepers do so only if `creepers_attack_soldiers` is on in `serverconfig/bannerhost-server.toml`.
5. Use a **Muster Banner** on the ground to name a rally point. Your soldiers nearby gather there, and so do new recruits. Sneak and use it to give the point up.

## Building

Java 17. Third-party jars are not included. Put these in `libs/`, then run `gradlew build`:

| File | Version |
|---|---|
| `spell_engine-forge-1.10.10+1.20.1.jar` | 1.10.10 |
| `spell_power-forge-1.6.1+1.20.1.jar` | 1.6.1 |
| `bettercombat-forge-1.9.0+1.20.1.jar` | 1.9.0 |
| `player-animation-lib-forge-1.0.2-rc1+1.20.jar` | 1.0.2-rc1 |
| `cloth-config-11.1.165-forge.jar` | 11.1.165 |

Verified with Gradle 8.8, Forge 47.4.32 and Java 17.

<p align="center"><img src="docs/branding/divider.png" alt="" width="800"></p>

## Credits

- Inspired by *Mine & Blade: Commander* by Nerd-Boy. All code and assets here are original.
- Bannerhost by KuroNeko87.
- Development of this mod was assisted by Claude AI.
- Logo and banners were made with AI image generation.

License: GPL-3.0-only. Other projects' licenses: [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md).
