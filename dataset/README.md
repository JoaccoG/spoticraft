# Track metadata dataset

Curated metadata for the music Spoticraft knows about: composer, album, year, the game version that added
each track, and Spoticraft's own tags.

- **License:** [CC0-1.0](LICENSE), public domain. Wikis, tools and other mods can reuse it without
  attribution.
- **Format:** JSON files validated against a JSON Schema
  ([ADR-0007](../docs/adr/0007-store-user-data-in-json-and-queryable-data-in-sqlite.md)). The schema and
  the track identifier scheme are still open.
- **In the mod:** the build copies this folder, except this README, into `assets/spoticraft/dataset/`, so
  resource packs can override or extend it.

Contributions to this folder are released under CC0-1.0.
