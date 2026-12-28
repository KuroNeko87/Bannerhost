# Third-party licenses and attribution

Bannerhost is GPL-3.0-only. It ships **none** of the files listed here. Optional mods are installed by the player and called through their public classes.

*Mine & Blade: Commander* by Nerd-Boy is the original gameplay inspiration. No code, textures, models, sounds or text were taken from it.

This is a record of what each project states, not legal advice.

## Tested versions

These are the versions for 1.20.1. Those for 1.21.1 are in [PORT_1_21_1.md](PORT_1_21_1.md).

License as stated in the tested jar, unless noted.

| Mod | Version | License | How Bannerhost uses it |
|---|---|---|---|
| Better Combat | 1.9.0 | GPL-3.0 | Weapon definitions and settings are read through its classes; its animations are played from the installed mod |
| Spell Engine | 1.10.10 | GPL-3.0 | Targeting, delivery and effects are called directly |
| Spell Power | 1.6.1 | GPL-3.0 in the jar, LGPL-3.0 in the source LICENSE file | Spell strength of a soldier |
| Spartan Weaponry | 3.2.1 | Apache-2.0 | Test equipment only, no code link |
| playerAnimator | 1.0.2-rc1 | MIT | Applies animations to the soldier model |
| Cloth Config | 11.1.136 (the pack has 11.1.165) | LGPL-3.0 | Required by others |
| Curios | 5.14.1 | LGPL-3.0-or-later | Present in tests, not used yet |
| More RPG Library | 2.7.3 | MIT | Present in tests, not used yet |
| Numismatic Overhaul | 2.0.2 (Forge port) | MIT | Present in tests. API inspected in the jar; the source revision is the Fabric original |
| Epic Knights | 10.15 | All Rights Reserved | Test equipment only, no code link |
| Epic Knights Addon, Antique Legacy, Slavic Armory | 2.6, 1.13, 2.1 | All Rights Reserved | Test equipment only |
| Epic Knights Dark Ages | 1.1 | MIT | Test equipment only |
| EpicKnight Open Helms | 1.3 | Not specified in the jar | Test equipment only |
| Swappable Helms | 1.0 | All Rights Reserved | Present in tests |
| Bountiful | 6.0.4 | GPL-3.0 | One optional mixin on its death handler, only on this version. No code copied |
| Kambrik, Kotlin for Forge | 6.1.1, 4.13.0 | GPL-3.0 for Kambrik, not stated in the Kotlin for Forge jar | Required by Bountiful in tests |
| Architectury | 9.2.14 | LGPL-3.0 | Required by Epic Knights |

**Better Combat:** the jar and the LICENSE file at the revision below both say GPL version 3, which is compatible with GPL-3.0-only.

**Spell Engine:** the jar and the LICENCE file at the revision below both say GPL version 3.

**Spell Power:** the jar says GPL-3.0 and the source file says LGPL-3.0. Both are compatible with GPL-3.0-only.

## Checksums and source revisions

| Jar | SHA-256 | Source revision consulted |
|---|---|---|
| `Bountiful-6.0.4+1.20.1-forge.jar` | `ba171d8cf146faa138563b4b7114742e1589fc444fce7503a1779eb80a8a4765` | None, the jar itself was read |
| `Kambrik-6.1.1+1.20.1-forge.jar` | `37d0c2b03a1f3aacb30498d67c35adaca99dc9ecd30f66f383016f4cbc85be8e` | None |
| `kotlinforforge-4.13.0-all.jar` | `519df112f1341b6d715c53a86700ce9ae448b6ce48ca9f5b67c470344d9d3e5e` | None |
| `bettercombat-forge-1.9.0+1.20.1.jar` | `49c69dccf2c641246b4e3deca81ebac21f0ee119e81fc713b838b8e33569eea1` | `8814f0297bb8` |
| `spell_engine-forge-1.10.10+1.20.1.jar` | `db7996c0fca65d50c9392dbc514c4de8a7ecccd1d8582052849515b9e7c3a1f8` | `d38efdb802a5` |
| `spell_power-forge-1.6.1+1.20.1.jar` | `03dd31bebf21816a1199454b635e8713e78a5e3bb7ce817618db06aa198e8f48` | `699b374a9e4c` |
| `SpartanWeaponry-1.20.1-forge-3.2.1-all.jar` | `2736ac2dd52a7b3a188df454e61a4154cd36e273fa770f3ab89dcf6e732e88ad` | `e45342c53cd2` |
| `player-animation-lib-forge-1.0.2-rc1+1.20.jar` | `90d9965cb9efdbda29fdc5610be3914cf7008bf5c392ff34f7ab25f96a852691` | `8465079b1859` |
| `cloth-config-11.1.136-forge.jar` | `1e895e85cf5b1e1905ef3178ec155c8badfe22a1577b92c09143a5aa1f4ce0f2` | none |
| `curios-forge-5.14.1+1.20.1.jar` | `1e817919a35b37cf30524aaec73f0ca5130452f23f168f844854df282eb8e51f` | `a91da6ba2396` |
| `more_rpg_library-forge-2.7.3+1.20.1.jar` | `b0de77544a2e72991f0855375769859a52ccedf8f0f231c7af8feb8b3448b012` | `26d40423d82d` |
| `numismaticoverhaul-1.20.1-2.0.2.jar` | `c4ea475a3ed4be1725d1e3871a24565454cad8df1b88ac2aece0d1c9e1be12cd` | `bff95760b08d` |
| `Swappable Helms 1.0.jar` | `44bc365d8cf928e800aebdfa1c4d597c190da9024f083a56ce2c08bcf9d4bd49` | none |
| `architectury-9.2.14-forge.jar` | `218b471d0b8a1f6cda14cfc1beb9eeb0df54304500acc6c5613d9b88ec65d9af` | none |
| `epic-knights-1.20.1-forge-10.15.jar` | `5923859b45f6f0f8236f09980f1ead9b48ae9824872a429153d928fd10d5835d` | none |
| `epic-knights-addon-1.20.x-forge-2.6.jar` | `cbaf743ce72199d2007fc9d9199be28d2f805a81a837230cf0d6e8ce828cd193` | none |
| `epic-knights-antique-legacy-1.20.x-forge-1.13.jar` | `06bf57a754d93816382fd60a4b2030a84854518918a0553b3f7b38aae33f5def` | none |
| `epic-knights-dark-ages-1.20.x-forge-1.1.jar` | `227279de86f19e44be7a05f4ea187dd3b083d17e321179d3b8da224ed545c6ae` | none |
| `epic-knights-slavic-armory-1.20.x-forge-2.1.jar` | `f22f6f92475271f515b226f4496fffddacdd712a31f195413afa4b925a35c22d` | none |
| `epicknights_open_helms-1.3-forge-1.20.1.jar` | `52af6a987c7870ac252abf321a4955a40b50f64d2207fda42c76e11175bee6ca` | none |

The spell files used in the tests came from these source revisions. They are All Rights Reserved, were used locally only, and must never be committed here:

| Mod | Source revision |
|---|---|
| Wizards | `b7679eb3d81f` |
| Paladins | `f20e671d9ada` |

## Rules for contributors

- Never commit third-party jars, spell files, textures, models or sounds.
- Projects marked All Rights Reserved may be integrated with, never copied from. That covers Wizards, Paladins, Rogues, Archers, Runes, Jewelry, Arsenal, Armory, Relics, Epic Knights and Villager Recruits.
- Code may be adapted from a GPL-3.0-compatible project only with its copyright notice, a note in the file and an entry here. So far there is none.
- Data that fits another mod's format, such as our own `weapon_attributes`, is written by us.
