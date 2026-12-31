# Status

**2026-12-31: API-1 is built and tested, with one criterion open. The core of API-2, the roster of foreign units with saving, came with it.** Branch `feature/public-command-api`. Nothing is merged or released, and nothing of it belongs to 1.0. The [architecture](ARCHITECTURE.md) was approved on 2026-12-30.

| | |
|---|---|
| Works | Adapters are registered, units taken in by the API, orders given, watched and taken back by the rules in [SAFETY.md](SAFETY.md), assignments saved with the world |
| Does not yet | The horn, squads' orders, formations and the army screen do not reach foreign units. Orders to them come from tests only. That is API-3 and API-5 |
| Open | Whether soldiers became slower by more than 5% cannot be told, see [the comparison](audits/2026-12-31-api1.md) |

Next: what is left of API-2 (mixed squads, the server killed at any moment, the version number of the save), then API-3.

Needed from the maintainer, before API-7: who the API is for, which decides [the license question](VERSIONING.md#license-a-decision-is-needed).
