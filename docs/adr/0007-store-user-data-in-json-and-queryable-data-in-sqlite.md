# ADR-0007: Store user-facing data in JSON, queryable data in SQLite, and ship curated metadata as data

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)

## Why a decision was needed

Spoticraft handles three kinds of data with very different needs:

1. **User-facing data**: configuration, playlists, user tags and context rules. It is small, and
   people want to read, back up and share it.
2. **Queryable data**: a library index of up to about 10,000 tracks, plus listening history and statistics.
   It is large, append-heavy and queried by many criteria.
3. **Curated track metadata**: composer, album, year, game version and tags. Minecraft only exposes
   sound event IDs and file paths. Browsing and search depend on this metadata.

The library is global across launcher instances. A per-instance library is optional.

## Decision

- **JSON files** for user-facing data. Each file carries a `schemaVersion` and is migrated forward on
  load.
- **SQLite** for the library index, history and statistics, with versioned schema migrations.
- A **curated metadata dataset** versioned in the repository as JSON. It is validated in CI against a
  **JSON Schema** (unique IDs, valid references) and extended by the community through data-only PRs.
  Players' own tags and overrides are stored in their library. The shipped dataset stays untouched.
- All persistence lives in `infra`, behind repository ports defined in `core`.

## Why this option

- Each kind of data gets the right tool. JSON gives **readability** where people touch the data. SQLite
  gives **query power** where the volume is large.
- SQLite's file format is famously stable across versions.
- A dataset that is just data lowers the barrier to contribute. Adding a composer or a tag needs no Java.

## Alternatives considered

- **JSON only.** Light and simple. Discarded because history and statistics would scale poorly with
  large libraries.
- **JSON + H2.** An embedded database written in pure Java. Discarded because H2 has broken on-disk
  compatibility between major versions in the past, which is risky for long-lived user data.
- **A shipped dataset that users cannot override.** Discarded because players couldn't personalize tags.
- **Game data only, with no curated dataset.** Discarded because browsing by composer, album or year
  would be impossible.

## Consequences

- **Positive:**
  - fast queries at scale;
  - portable user data;
  - data contributions are easy to make;
  - others can reuse the dataset (CC0, [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)).
- **Negative / costs we accept:**
  - the SQLite JDBC driver ships native binaries that add a few MB to the jar;
  - two persistence mechanisms, each with its own migrations;
  - the dataset needs curation on every Minecraft release that adds music.

## Revisit when

- Jar size becomes a real complaint. Reconsider a pure-Java store.
- Users need to sync libraries across machines.

## Open follow-ups

- The global data directory per OS, and how the per-instance override is selected.
- The dataset schema and a track identifier scheme that stays stable across Minecraft versions. Resolved
  in [ADR-0011](0011-identify-tracks-by-their-sound-resource-location.md).
