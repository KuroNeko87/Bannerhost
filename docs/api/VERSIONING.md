# Distribution, versions, license

## How others get it

| | |
|---|---|
| Source | A source set of its own, `src/api`, which cannot see the rest of Bannerhost. So nothing internal can slip into it |
| In the game | The API is inside the normal Bannerhost jar. Nobody installs anything else, and no class exists twice |
| For developers | `bannerhost-api` with classes, sources and Javadoc, to compile against only. `gradlew apiJar apiSourcesJar apiJavadoc` |
| Where | Proposed: a Maven repository as static files on GitHub Pages of the project. No account and no token needed, unlike GitHub Packages. JitPack would be the way with less work and less control |

A mod with optional support keeps its adapter in one class that is loaded only when Bannerhost is there. `RegisterUnitsEvent` arrives on the mod's own event bus.

## Versions

The API counts for itself: `BannerhostApi.GENERATION` and `LEVEL`. The file is called `bannerhost-api-1.21.1-<generation>.<level>`.

| Change | Rises | Allowed when stable |
|---|---|---|
| Something new: a type, a method in what Bannerhost implements, a method with a default in what mods implement, an ability, an order kind | `LEVEL` | In every Bannerhost version |
| Something is marked as deprecated | `LEVEL` | In every version |
| Something is removed, renamed or gets other parameters. A record gets a component. A method without default in what mods implement. The meaning changes so that a correct consumer would go wrong | `GENERATION`, and `LEVEL` begins at 1 | Only after the time below, and not in a third number of Bannerhost's version |
| A fault is corrected so that the documentation is right | Nothing | Always, with a note |

### Promises

- **Experimental**, marked `@ApiStatus.Experimental`: may change with every version, with a note in [API_CHANGELOG.md](API_CHANGELOG.md). Everything is experimental until a real mod uses it (API-7).
- **Stable**, without that mark: an adapter compiled against generation *g* and level *n* runs with every Bannerhost of generation *g* and level *n* or above, for the same Minecraft version. Without compiling it again.
- **Internal**, marked `@ApiStatus.Internal`, and everything outside `com.kuroneko87.bannerhost.api`: may change at any time.
- A consumer has to bear what it does not know: an order kind it has not heard of is refused, a `Release` or `UnitState` it has not heard of is treated like `NO_ORDER` or `TEMPORARILY_UNAVAILABLE`. New values can appear with a new level, so a `switch` over them needs a `default`.
- Another Minecraft version is another artifact. The same generation there means the same promises, not the same file.
- Adapter ids and the entries in saved worlds are kept over generations. Whoever changes his id loses the entries.

### Deprecation

Approved by the maintainer on 2026-12-31.

1. The old way is marked `@Deprecated(since = "<generation>.<level>", forRemoval = true)`, with the new way in its Javadoc and in the change log. It goes on working.
2. It stays for **at least two versions of Bannerhost and three months**, whichever is longer.
3. It goes with the next generation. The change log has a section on how to move over.

A fault that endangers worlds or servers can force a faster way. Then the change log says so at the top.

### How it is watched

`src/api/signatures.txt` lists everything a consumer can see. `gradlew check` compares it with the code and fails if they differ. Whoever changes the API on purpose reads this page, raises the number and runs `gradlew apiDump`. The difference in the commit shows what has changed.

A mod asks for what it needs in its `neoforge.mods.toml` by Bannerhost's version. [API_COMPATIBILITY_MATRIX.md](API_COMPATIBILITY_MATRIX.md) says which one has which level.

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
