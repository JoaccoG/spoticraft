# ADR-0008: Enforce null safety, formatting and tests in the build

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md),
  [ADR-0009](0009-release-from-trunk-with-merge-commits-and-automated-publishing.md)

## Why a decision was needed

A community codebase receives code from people with different habits. Without automated gates, quality
depends on reviewers catching everything by hand. Java also lacks Kotlin's null safety
([ADR-0001](0001-target-latest-minecraft-on-fabric-and-neoforge.md)), and formatting debates waste review
time.

## Decision

| Gate | Tooling | Fails the build? |
|---|---|---|
| Null safety | **JSpecify** annotations (`@NullMarked` per package) + **NullAway** | Yes |
| Bug patterns | **Error Prone** | Yes |
| Formatting | **Spotless** + **Palantir Java Format** (120 columns) | Yes (`spotlessApply` fixes it) |
| Unit tests | **JUnit 6** + **AssertJ** on `core`. Mockito only when a fake is impractical | Yes |
| Integration tests | `infra` against real SQLite (temp dir), fixture audio files (golden files), JSON migrations | Yes |
| Architecture | **ArchUnit** boundary rules ([ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)) | Yes |

All gates run locally (`./gradlew check`) and in CI on every pull request.

**Nullness of Minecraft code.**

- NullAway runs in **JSpecify mode** on all our modules, including `common`.
- Unannotated Minecraft and loader code is treated **optimistically**. NullAway assumes it never returns
  null, which is its default behavior.
- The `common` adapters declare explicit `@Nullable` at the boundary wherever Minecraft can actually
  return null, and handle that case. Examples are the player and the level before a world loads.

## Why this option

- NullAway delivers most of Kotlin's null safety in Java, enforced at compile time.
- Auto-formatting removes style discussions entirely. Palantir's 120 columns suit long Minecraft names.
- The architecture puts most logic in `core` and `infra`, so plain JUnit tests cover the bulk of the
  code quickly.

## Alternatives considered

- **JSpecify as documentation only.** Discarded because annotations that nothing checks drift.
- **Skipping nullness tooling.** Discarded because it relies on discipline in a project with many
  contributors.
- **google-java-format.** The stricter Google style (100 columns, 2-space indentation). Discarded because
  it reads worse with long Minecraft identifiers.
- **Checkstyle rules with no auto-formatter.** Discarded because it pushes formatting work onto
  contributors.
- **Client GameTests in CI.** They launch Minecraft to test mixins and UI, and catch update regressions.
  Discarded for now because they are slow and complex. Manual release checklists cover `common`.
- **Mutation testing (PIT).** Measures how good the tests really are. Discarded for now. It can be added
  later as a nightly job.
- **Treating all Minecraft code as possibly null.** The safest option. Discarded because it floods
  `common` with checks and noise.
- **NullAway only on `api`/`core`/`infra`.** The simplest option. Discarded because it leaves `common`
  unchecked, and that is exactly where null-related crashes are most likely.

## Consequences

- **Positive:**
  - consistent code;
  - whole classes of bugs blocked before review;
  - fast feedback.
- **Negative / costs we accept:**
  - annotation noise at API boundaries;
  - longer compile times;
  - unannotated Minecraft code needs care at the `common` boundary;
  - mixins and sound-engine code are not tested automatically.

## Revisit when

- Regressions in `common` after Minecraft updates become frequent. Add client GameTests.
- The core stabilizes and test quality needs measuring. Add PIT.

## Open follow-ups

- A manual release checklist for `common`.
