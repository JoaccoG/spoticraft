# Spoticraft

[![CI](https://github.com/JoaccoG/spoticraft/actions/workflows/ci.yml/badge.svg)](https://github.com/JoaccoG/spoticraft/actions/workflows/ci.yml)
[![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-62B47A)](#platforms)
[![Fabric and NeoForge](https://img.shields.io/badge/loaders-Fabric%20%7C%20NeoForge-DBD0B4)](#platforms)
[![Java 25](https://img.shields.io/badge/Java-25-E76F00)](#building-from-source)
[![License: LGPL-3.0-or-later](https://img.shields.io/badge/license-LGPL--3.0--or--later-blue)](LICENSE)

A music player for Minecraft built around the game's own soundtrack.

> **Work in progress.** There is no release yet.

Minecraft only lets you set the music volume. Spoticraft turns the game's music into a library you can
browse and control. Sort every track by composer, album, year and tag. Build playlists. Choose what plays in
the Nether, at night or underwater. Block the tracks you never want to hear, and bring your own music into
the game.

## Planned for v1

- The full vanilla soundtrack, every music disc and the special music (menu, credits, the End)
- Music from other mods and resource packs, detected automatically
- Curated metadata for every track: composer, album, year and the game version that added it
- Search, tags, playlists, likes and a never-play list
- Context presets that choose the music for each situation
- Import of OGG, MP3, FLAC and WAV files
- Volume normalization across all tracks
- A full-screen player, an optional mini-player and now-playing toasts
- Listening history and basic statistics

The [product specification](docs/product/spec.md) has the full scope. The
[milestones](https://github.com/JoaccoG/spoticraft/milestones) track the work toward each release.

## Platforms

| Minecraft | Loaders | Java |
|---|---|---|
| 26.3 | Fabric (with Fabric API) and NeoForge | 25 |

Spoticraft runs on the client only. It works on vanilla servers and on any modded server.

## Building from source

You need JDK 25.

```sh
./gradlew build
```

The jars end up in `fabric/build/libs/` and `neoforge/build/libs/`.

## Documentation

- [Product specification](docs/product/spec.md)
- [Architecture decision records](docs/adr/README.md)
- [Contributing guide](CONTRIBUTING.md)

## Community

- Questions and ideas go to [Discussions](https://github.com/JoaccoG/spoticraft/discussions).
- Bugs, feature requests and metadata corrections go to the [issue tracker](https://github.com/JoaccoG/spoticraft/issues/new/choose).
- Vulnerabilities are reported privately, as the [security policy](SECURITY.md) explains.
- The [contributing guide](CONTRIBUTING.md) explains how to send code, metadata, art and translations.

## License

| Part | License |
|---|---|
| Source code | [LGPL-3.0-or-later](LICENSE) (with the [GPL-3.0](LICENSE.GPL) it builds on) |
| Track metadata in [`dataset/`](dataset/) | [CC0-1.0](dataset/LICENSE) |
| Original art in [`art/`](art/) | [CC-BY-4.0](art/LICENSE) |

Spoticraft is not affiliated with, endorsed by, or connected to Spotify AB or Mojang Studios.
