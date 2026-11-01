# Track metadata dataset

Curated metadata for the music Spoticraft knows about: composer, album, year, the game version that added
each track, and Spoticraft's own tags.

- **License:** [CC0-1.0](LICENSE), public domain. Wikis, tools and other mods can reuse it without
  attribution.
- **Format:** JSON files validated against the JSON Schemas in [`schemas/`](schemas/)
  ([ADR-0007](../docs/adr/0007-store-user-data-in-json-and-queryable-data-in-sqlite.md)).
- **In the mod:** the build copies this folder, except this README, into `assets/spoticraft/dataset/`, so
  resource packs can override or extend it.

Contributions to this folder are released under CC0-1.0.

## Layout

| File | Content |
|---|---|
| `composers.json` | Every composer, with an ID and a name |
| `tags.json` | The closed list of tags a track can carry, each with a kind, a name and a description |
| `albums/<album-id>.json` | One album and its tracks. The file is named after the album's ID |

Albums and tracks refer to composers and tags by ID. IDs of composers, tags and albums use lowercase
letters, digits and single hyphens, such as `lena-raine`.

## Track IDs

A track is identified by the resource location of its sound file, without the `.ogg` extension
([ADR-0011](../docs/adr/0011-identify-tracks-by-their-sound-resource-location.md)). The file
`assets/minecraft/sounds/music/game/clark.ogg` is the track `minecraft:music/game/clark`, and the music
disc "cat" is `minecraft:records/cat`. Each track appears in exactly one album.

## What the dataset describes

- **Albums** are official releases: albums, EPs and singles. Each one takes the short name players know,
  such as `Volume Alpha` or `Caves & Cliffs`, and its sources link the release with its full name. Music
  that was never released outside the game goes in the `in-game-only` collection.
- **Track titles** are the names players know from the game, with the capitalization of the release:
  `Pigstep` for the mono mix on the disc, `Cat` for the disc "cat", `13` for "Thirteen". A title keeps the
  lowercase its composer chose, such as `otherside` or `komorebi`.
- **Game versions** name the release that first added the track to Java Edition, as the Minecraft Wiki
  names it, even when its file was renamed later.
- **Tags** come in two kinds. A `mood` tag says how a track feels, such as `calm` or `eerie`, and a track
  can carry several. A `collection` tag gathers a hand-picked set of tracks. Where a track plays in the
  game, and whether it comes from Minecraft or from a mod, is something Spoticraft reads from the game
  itself.

## Adding an album

1. Add any missing composer to `composers.json`. Use an existing tag or propose a new one in `tags.json`.
2. Create `albums/<album-id>.json`:

   ```json
   {
     "$schema": "../schemas/album.schema.json",
     "schemaVersion": 1,
     "id": "album-id",
     "title": "Album title",
     "year": 2011,
     "composers": ["composer-id"],
     "sources": ["https://link-to-the-album-release-page"],
     "tracks": [
       {
         "id": "minecraft:music/game/track_file",
         "title": "Track title",
         "gameVersion": "1.18",
         "tags": ["tag-id"]
       }
     ]
   }
   ```

   A track lists its own `composers` only when they differ from the album's, and its own `sources` when
   the album's pages do not cover it. `gameVersion` is the Java Edition version that added the track, as
   the Minecraft Wiki names it.
3. Run `./gradlew validateDataset`. It checks every file against its schema, unique IDs and references to
   composers and tags, and lists every problem it finds.

Editors that understand JSON Schema, such as IntelliJ IDEA and VS Code, read the `$schema` line and
complete and check the fields as you type.

## Extending it from a resource pack or a mod

Spoticraft reads the dataset every time the game loads its resources. A resource pack or a mod extends it
with files under `assets/spoticraft/dataset/`, laid out like this folder:

- `composers.json` and `tags.json` add their entries to the ones from the packs below them. An entry whose
  ID already exists replaces that entry.
- A file in `albums/` adds an album, or replaces the album with the same file name.

When a file cannot be read, Spoticraft skips it and loads the rest. The game log names the file, the pack
it came from and what is wrong with it.
