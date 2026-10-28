# ADR-0011: Identify tracks by their sound resource location

- **Status:** Accepted
- **Date:** 2026-10-26
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md),
  [ADR-0007](0007-store-user-data-in-json-and-queryable-data-in-sqlite.md)

## Why a decision was needed

Every part of Spoticraft refers to tracks: the dataset, playlists, likes, the never-play list, history,
context presets and the public API. They all need one identifier per track that:

- means the same thing for vanilla music, other mods, resource packs and imported files;
- survives game restarts, mod updates and moving files around;
- needs no curation, so music from a mod nobody has catalogued still gets an identifier.

Minecraft has two candidates. A **sound event**, such as `minecraft:music.overworld.forest`, is what the
game plays, but it is a playlist: in 26.3, 54 music events point to 93 sound files, and 46 of those files
belong to more than one event. A **sound file**, such as `minecraft:music/game/clark`, is one piece of
music.

## Decision

- A track from the game, a mod or a resource pack is identified by the **resource location of its sound
  file**, without the `.ogg` extension: `minecraft:music/game/clark`, `minecraft:records/cat`,
  `othermod:music/boss`.
- An imported file is identified by the **SHA-256 of its content**: `import:sha256/<64 hex digits>`.
- Identifiers are plain strings everywhere: in the dataset, in user data and in the API.
- The curated dataset is keyed by these identifiers and validated against JSON Schemas in the build:
  one file per album, plus registries of composers and tags that albums and tracks reference by ID.

## Why this option

- The resource location is the identifier Minecraft already uses, so a source reads it from the game with
  no mapping and no curation.
- A resource pack that replaces a file keeps its identifier, so the player's likes and playlists keep
  working with the new audio.
- One file played by many events stays one track, with one history and one set of likes.
- Hashing an imported file's content keeps its identifier when the player renames or moves it, and
  recognizes the same file imported twice.

## Alternatives considered

- **Sound events.** What the game plays. Discarded because an event groups many files and a file belongs
  to many events, so an event cannot identify a track.
- **Spoticraft's own slugs** (`c418/clark`). Readable and independent of Minecraft's paths. Discarded
  because every track would need a curated mapping, and music from uncatalogued mods would have no
  identifier.
- **The file path for imported tracks.** Simple to compute. Discarded because renaming or moving the file
  would turn it into a new track and orphan its history.

## Consequences

- **Positive:**
  - every source produces identifiers the same way, curated or not;
  - user data stays valid when a resource pack replaces vanilla audio;
  - the dataset can be checked mechanically for unique identifiers and valid references.
- **Negative / costs we accept:**
  - if Mojang renames or moves a sound file, its identifier changes and user data must be migrated;
  - importing a file reads it in full once to hash it;
  - identifiers are long, so the UI always shows titles.

## Revisit when

- A Minecraft update renames music files and the migration cost becomes noticeable.
- A source appears whose tracks have neither a resource location nor stable content, such as streams.
