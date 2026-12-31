# Better Combat on 1.21.1

**Decided by the maintainer on 2026-12-31:** Bannerhost keeps its optional interoperability with Better Combat as it is. Nothing of Better Combat's code or assets is copied, modified, embedded or redistributed. Users get Better Combat themselves, from its author. No licensing exception is granted, and the license of Bannerhost is unchanged: GPL-3.0-only.

The matter is closed. It is opened again only if a specific, demonstrable conflict is found, or if the developer of Better Combat objects.

What follows is how the matter looked on 2026-12-28 and why it was asked. It is a developer's reading, not legal advice.

## What the licenses say

| Mod | 1.20.1 | 1.21.1 and newer |
|---|---|---|
| Better Combat | GPL version 3, in the repository and in the jar | "All Rights Reserved" with a warranty disclaimer, in the repository and in the jar. No permission of any kind is written there |
| Spell Engine | GPL version 3 | GPL version 3 |
| Spell Power | LGPL version 3 | LGPL version 3 |

All three are by the same author.

## What Bannerhost does with it

- It contains no code, data or assets from Better Combat, and does not bundle it.
- One class, `compat/bettercombat/BetterCombatModule`, calls four classes of the installed mod. It runs only when the tested version is present. Everything else works without it.
- One class of the test suite does the same.

Calling classes of a mod whose license is not compatible with the GPL can be read as combining the two. A player who does so at home needs no permission from Bannerhost. The question matters for whoever passes on Bannerhost, or a modpack that contains both.

## Options that were considered

| | Option | Settles | Does not settle |
|---|---|---|---|
| A | An additional permission under section 7 of the GPL, for Bannerhost's own code only | Bannerhost's side | What the author of Better Combat allows, and the terms of other GPL mods such as Spell Engine |
| B | Written permission from the author of Better Combat to call its public classes | Better Combat's side, and he could speak for Spell Engine too | Bannerhost's side, so it goes together with A |
| C | No calls at all: read the installed `weapon_attributes` data files with our own code | Both sides, no exception needed | It is work, and weapons for which Better Combat only guesses its values would need a rule of our own |

Only the copyright holder of Bannerhost can grant A. It covers no code of others, so contributions would have to come under the same terms. Whoever receives Bannerhost may remove the permission from their copy, and all other rights and duties of the GPL stay as they are.

## Draft for option A, not adopted

> Additional permission under GNU GPL version 3 section 7
>
> If you modify Bannerhost, or any covered work, by linking or combining it with the Minecraft mod Better Combat (or a modified version of it), the copyright holders of Bannerhost grant you additional permission to convey the resulting work. This permission covers only calls from Bannerhost's optional Better Combat module to that mod. It does not permit including any part of Better Combat in Bannerhost, gives no rights to Better Combat itself, and does not change the terms of any other mod or library.

## Logo and banners

Set by the maintainer on 2026-12-31: the artwork in `docs/branding` is under GPL-3.0-only like everything else here. Nothing is reserved. Forks may use and change it under the same terms.

## Sources

The license files in the mod repositories (branches 1.20.1, 1.21.1 and master) and in the jars listed in [PORT_1_21_1.md](PORT_1_21_1.md).
