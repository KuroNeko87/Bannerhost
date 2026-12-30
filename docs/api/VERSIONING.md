# Distribution, versions, license

## How others get it

| | |
|---|---|
| Source | A source set of its own, `src/api`, which cannot see the rest of Bannerhost. So nothing internal can slip into it |
| In the game | The API is inside the normal Bannerhost jar. Nobody installs anything else, and no class exists twice |
| For developers | `bannerhost-api` with classes, sources and Javadoc, to compile against only |
| Where | Proposed: a Maven repository as static files on GitHub Pages of the project. No account and no token needed, unlike GitHub Packages. JitPack would be the way with less work and less control |

A mod with optional support keeps its adapter in one class that is loaded only when Bannerhost is there. `RegisterUnitsEvent` arrives on the mod's own event bus.

## Versions

- The API counts for itself: `GENERATION` for changes that break consumers, `LEVEL` for additions. The file is called `bannerhost-api-1.21.1-<generation>.<level>`.
- **Experimental** until a real mod uses it: may change with every version, with a note in the change log.
- **Stable** afterwards: no method is removed or changed within a generation. What goes is marked for at least two Bannerhost versions first. New methods in interfaces that others implement always have a default.
- Everything outside `com.kuroneko87.bannerhost.api` is internal and may change at any time.

## License: a decision is needed

This is a developer's reading, not legal advice.

Bannerhost is under GPL-3.0-only. An adapter is compiled against Bannerhost's classes and runs together with it. The usual reading of the GPL, which its authors share, is that such a plug-in and the program form one work, and that the adapter then has to be under a compatible license when it is passed on. Mods under GPL-3.0, "GPL-3.0 or later", LGPL-3.0, MIT or Apache-2.0 can live with that. **Mods with all rights reserved, or under their own terms, probably cannot**, and there are many of them.

| | Option | Effect |
|---|---|---|
| A | Leave it | Safe for Bannerhost. Only mods with compatible licenses can write adapters. Enough for Ancient Warfare 2 |
| B | The API package under MIT or LGPL-3.0, the rest as it is | Others may use the interfaces. The question remains what their adapter and the GPL part are together in the game |
| C | An additional permission under section 7 of the GPL: whoever uses only the API package may choose the license of his mod freely | Answers the question directly. Changes to Bannerhost itself stay under the GPL |
| B and C | Both | The clearest for others |

If every mod is to be invited, C is what counts, and B makes it easier to explain. If it is only about Ancient Warfare 2 and other free mods, A is enough and can be changed later. A permission once given cannot be taken back for versions already published.

Only the copyright holder can grant it. It is the same kind of question as the one about Better Combat in [LICENSING.md](../LICENSING.md), and both could be settled in one text. **Nothing has been changed.**
