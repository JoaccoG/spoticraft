# Architecture Decision Records

Why Spoticraft is built the way it is.

ADRs record **significant, hard-to-reverse technical decisions** that had real alternatives. They are
not the project's full documentation: product scope lives in the [product spec](../product/spec.md),
and contribution rules and conventions live in `CONTRIBUTING.md` and the developer guide.

## Process

- Copy [`template.md`](template.md) to `NNNN-decision-in-imperative-form.md`. `NNNN` is the next unused
  number. Numbers are never reused.
- Propose it through a pull request, like any other change.
- Accepted ADRs are immutable. To change a decision, write a new ADR that supersedes the old one, and
  set the old one's status to `Superseded by ADR-XXXX`.
- Every ADR states why the decision was needed, why the chosen option won, which alternatives were
  discarded and why, and when to revisit it.

## Index

| ADR | Decision | Status |
|---|---|---|
| [0001](0001-target-latest-minecraft-on-fabric-and-neoforge.md) | Target the latest Minecraft release on Fabric and NeoForge in Java | Accepted |
| [0002](0002-keep-domain-logic-in-a-minecraft-free-core.md) | Keep all domain logic in a Minecraft-free core | Accepted |
| [0003](0003-wire-dependencies-at-compile-time-with-dagger.md) | Wire dependencies at compile time with Dagger | Accepted |
| [0004](0004-decouple-contexts-through-a-typed-event-bus.md) | Decouple contexts through a typed event bus | Accepted |
| [0005](0005-render-the-ui-from-immutable-state.md) | Render the UI from immutable state with our own components | Accepted |
| [0006](0006-route-every-track-through-one-audio-pipeline.md) | Route every track through one audio pipeline that feeds Minecraft's sound engine | Accepted |
| [0007](0007-store-user-data-in-json-and-queryable-data-in-sqlite.md) | Store user-facing data in JSON, queryable data in SQLite, and ship curated metadata as data | Accepted |
| [0008](0008-enforce-quality-gates-in-the-build.md) | Enforce null safety, formatting and tests in the build | Accepted |
| [0009](0009-release-from-trunk-with-merge-commits-and-automated-publishing.md) | Release from trunk with merge commits and automated publishing | Accepted |
| [0010](0010-license-under-lgpl-and-never-bundle-downloaders.md) | License the code under LGPL-3.0, require DCO sign-off, and never bundle downloaders | Accepted |
| [0011](0011-identify-tracks-by-their-sound-resource-location.md) | Identify tracks by their sound resource location | Accepted |
| [0012](0012-decode-imported-formats-with-small-pure-java-readers.md) | Decode imported formats and read their tags with small pure-Java readers | Accepted |

## Open follow-ups

Smaller decisions that the ADRs above leave pending. Each one becomes an ADR, or an amendment, once it
is decided.

| Follow-up | From |
|---|---|
| Kotlin formatter for tooling | 0001 |
| Manual release checklist for `common` | 0008 |
| Renovate automerge policy | 0009 |
