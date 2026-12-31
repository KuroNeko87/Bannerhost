# Public Military Command API

Lets other mods put their own soldiers, guards and creatures under Bannerhost's command, while those stay what they are. The design is approved, API-1 to API-3 are built, and nothing is released. Not for use yet. Work happens on the branch `feature/public-command-api` and does not touch the road to Bannerhost 1.0.

| Read | For |
|---|---|
| [ARCHITECTURE_AUDIT.md](ARCHITECTURE_AUDIT.md) | How Bannerhost is built today and what stands in the way |
| [DEPENDENCY_MATRIX.csv](DEPENDENCY_MATRIX.csv) | Every class that uses `Soldier`, with members, lines and what is to happen to it |
| [ARCHITECTURE.md](ARCHITECTURE.md) | The approved design |
| [SAFETY.md](SAFETY.md) | Rules for command on loan: old messages, repetition, rights, errors, threads |
| [src/api](../../src/api/java/com/kuroneko87/bannerhost/api) | The interfaces |
| [src/example](../../src/example/java/com/kuroneko87/bannerhost_example) | A mod that uses them: a mercenary with a mind of his own, and a wolf in 15 lines |
| [contracts](contracts) | Drafts for later milestones |
| [UNIT_IDENTITY.md](UNIT_IDENTITY.md) | One person, many bodies: packing, revival, new owners, copies, crashes |
| [RESPONSIBILITY_MATRIX.md](RESPONSIBILITY_MATRIX.md) | Who decides what |
| [ANCIENT_WARFARE_INTEGRATION.md](ANCIENT_WARFARE_INTEGRATION.md) | How Ancient Warfare 2 would use it |
| [MIGRATION_STRATEGY.md](MIGRATION_STRATEGY.md) | How to get there without breaking soldiers or worlds |
| [RISK_REGISTER.md](RISK_REGISTER.md) | What can go wrong |
| [VERSIONING.md](VERSIONING.md) | How others get the API, versions, license |
| [API_ROADMAP.md](API_ROADMAP.md) | Milestones and when each is finished |

Records: [status](API_PROJECT_STATUS.md), [decisions](API_DECISION_LOG.md), [issues](API_ISSUE_REGISTER.md), [tests](API_TEST_MATRIX.md), [changes](API_CHANGELOG.md), [compatibility](API_COMPATIBILITY_MATRIX.md), [audits](audits).

The guides for developers and modpack makers are written in the milestones that build what they describe.
