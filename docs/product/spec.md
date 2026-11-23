# Spoticraft product specification

| | |
|---|---|
| **Status** | Draft. Decisions are approved. Open questions are listed in §9. |
| **Last updated** | 2026-11-22 |
| **Target** | Minecraft Java Edition 26.3 · Fabric + NeoForge |
| **Related** | [Architecture Decision Records](../adr/README.md) |

> Spoticraft is not affiliated with, endorsed by, or connected to Spotify AB or Mojang Studios.

---

## 1. Vision

Minecraft's music is one of the most loved parts of the game. Yet the game only lets players choose its
volume and, indirectly, how often it plays. **Spoticraft turns Minecraft into a music player that
feels like a modern streaming app. It is built first and foremost around Minecraft's own music.**

Players can browse, search and organize every track by composer, album, year and tags; build
playlists; block the tracks they never want to hear; and bring their own music into the game.

The first release is a player the listener drives. Spoticraft plays what the player picks, and the
game's own music keeps playing as in vanilla whenever the player picks nothing. Deciding what plays in
each situation of the game comes after the first release.

### 1.1 Positioning

Existing mods each cover a slice of this space:

| Area | Existing mods | Gap Spoticraft fills |
|---|---|---|
| Vanilla soundtrack as a player | Soundtrack Player | Lacks rich metadata and context rules |
| Import own songs | Overtune, CustomMusic+, Music Interface | Centered on imported music, with limited library features |
| Control vanilla music | Music Track Skip, Simple Music Control, Playlist | Lacks a library, search and context playlists |
| Custom discs in the world | Etched, AudioPlayer | Focused on world content, which Spoticraft never adds |

No mod combines **a full library (vanilla + other mods + resource packs + imported), a
Spotify-grade UI, contextual playlists and an extension API**. That combination is Spoticraft's identity,
and the first release starts with the library and the UI.

### 1.2 Principles

1. **Minecraft's music first.** Every feature must make listening to the game's own music better
   before it serves imported music.
2. **Comfortable to navigate and use.** UX quality is a feature in its own right.
3. **Feels like part of the game.** A "modern vanilla" aesthetic that pairs Minecraft's font and textures
   with a modern layout.
4. **Never touches the world.** Spoticraft never adds items, blocks or entities and never changes
   gameplay.
5. **Respects the player.** Zero telemetry. Everything stays local. Integrations are opt-in.
6. **Built for the community.** Open source, documented, extensible and friendly to contributors.

### 1.3 Brand

- The name **Spoticraft** is kept as a community name.
- The visual identity (logo, colors, UI) is **original**. Streaming apps inspire its spirit. It never
  copies Spotify's trademarks, color scheme, layout or iconography.

## 2. Target audience

- Players who love Minecraft's soundtrack (single-player and multiplayer).
- Modpack players who want control over the music their pack adds.
- Content creators who want predictable, curated music while recording.
- Server owners. They become an audience when the server component arrives (see §6).

## 3. Scope and runtime

- **Client-side only** for the first releases. Spoticraft works on vanilla servers and on any modded
  server.
- A server component will be added **when a feature requires it**. This is a question of sequencing. The
  design already allows it.
- Supports **Minecraft 26.3** on **Fabric and NeoForge**. Backports are evaluated once the mod is
  mature.

## 4. Features

Legend for the **Release** column:

- **v1**: the first stable release.
- **v1.x**: the minor releases after it.
- **Later**: planned for a future release that has no date yet.

### 4.1 Music system takeover

| Feature | Release |
|---|---|
| Spoticraft replaces the vanilla situational music system | v1 |
| Configurable silence between tracks for each situation or biome: none (continuous), short, like vanilla, custom range | v1 |
| Volume normalization so imported and vanilla tracks play at a consistent loudness | v1 |
| Equalizer with presets and adjustable bands | v1.x |
| Crossfade | Not planned |

### 4.2 Library (catalog)

| Feature | Release |
|---|---|
| Full vanilla soundtrack + all music discs | v1 |
| Menu, credits, End, underwater and other special music | v1 |
| Music registered by other installed mods, auto-detected | v1 |
| Music added or replaced by active resource packs | v1 |
| Curated metadata dataset shipped with the mod: composer, album, year, game version added, Spoticraft tags | v1 |
| User-defined tags and local metadata overrides | v1 |
| Browse by composer, album, year, tag, source | v1 |
| Search (fuzzy) with filters | v1 |
| Original cover art for vanilla albums and collections. Official album art is never used. | v1 (minimum set) |

### 4.3 Import

| Feature | Release |
|---|---|
| Formats: OGG, MP3, FLAC, WAV | v1 |
| Watched folders that are read in place and never copied | v1 |
| Single files imported by copying them into the Spoticraft library | v1 |
| Read embedded tags (ID3, Vorbis comments) and embedded cover art | v1 |
| Direct URL import (link to an audio file) | Open question (Q2) |
| Optional integration with a yt-dlp that the **user installs**. The mod never bundles or downloads it. | Later |
| Noteblock versions: play `.mid` / `.nbs` with noteblock sounds | Later |
| Experimental audio → noteblock conversion | Later |

### 4.4 Playback

| Feature | Release |
|---|---|
| Play/pause, next/previous, seek, shuffle, repeat (off/one/all) | v1 |
| Queue and "Up next", reorderable | v1 |
| Respects Minecraft's volume sliders and subtitles | v1 |

### 4.5 Situations (what plays where)

The automatic music follows the rules of vanilla Minecraft, and the player sees them and can adjust a few of them.

| Feature | Release |
|---|---|
| The automatic music plays where vanilla Minecraft plays it, with the same tracks and silences | v1 |
| A page lists each situation and biome with its tracks and silence, says these are the vanilla rules and marks what the player changed | v1 |
| Add a playlist to a situation or biome, to play next to its vanilla tracks | v1 |
| Replace the tracks of a situation or biome with a playlist | v1 |
| Leave a track out of one situation or biome while it still plays everywhere else | v1 |
| Presets of Spoticraft's own ("Caves", "Building", "Exploring", "Night"…) stored as JSON rules | Later |
| Advanced rule editor: combinable conditions (AND/OR), priorities | Later |

How vanilla Minecraft picks the music, in order:

1. A screen with music of its own plays it: the title screen and the end credits.
2. In the End, the dragon fight plays its music while the boss bar asks for it.
3. Otherwise the biome where the camera is decides. Each biome can have one music for survival, one for
   creative mode and one for under water:
   - under water, only oceans and rivers have music of their own;
   - in creative mode, the creative music plays in biomes with no music of their own;
   - everywhere else, the biome's own music plays, or the general Overworld music when it has none.
4. The Pale Garden has no music. The End and each Nether biome have their own.

The title screen, the credits, the End and the dragon fight cut the music already playing. The silence between tracks is
the one each music sets, capped by the game's "Music Frequency" option.

### 4.6 Personal library

| Feature | Release |
|---|---|
| Playlists (create, edit, reorder) | v1 |
| "Liked" tracks | v1 |
| A "never play" list that blocks tracks in every situation and playlist | v1 |
| History and recently played | v1 |
| Basic listening statistics | v1 |
| Playlist folders | v1.x |
| "Wrapped"-style yearly summary, shareable | Later |
| Share playlists as a file or a paste-able code. Imported tracks the receiver lacks show as "unavailable". | Open question (Q3) |
| Library stored globally and shared across launcher instances. A per-instance library is optional. | v1 |

### 4.7 User interface

| Feature | Release |
|---|---|
| Full-screen player: sidebar, library, search, queue, now playing | v1 |
| Opened via configurable keybind, pause-menu button and main-menu button | v1 |
| Optional HUD mini-player with configurable position | v1 |
| "Now playing" toast on track change | v1 |
| Settings inside the Spoticraft UI (also reachable from Mod Menu / NeoForge mod list) | v1 |
| Configurable keybinds (play/pause, next, previous, volume, like…) | v1 |
| OS media keys and media overlay (Windows SMTC, Linux MPRIS) | Open question (Q4) |
| Aesthetic: "modern vanilla" | v1 |

### 4.8 Integrations

| Feature | Release |
|---|---|
| Discord Rich Presence (opt-in) | Later |
| Explicit Sound Physics Remastered compatibility | Later |
| Public, versioned API for other mods (sources, metadata, context conditions, events) | Once the core is stable |
| Until then: integration through resource packs / data files | v1 |

### 4.9 Localization

- English and Spanish from day one.
- Community translations through Crowdin or Weblate (Q5).

## 5. Non-goals

- Adding items, blocks, entities or any world content.
- Streaming from Spotify or any commercial streaming service.
- Bundling or auto-downloading tools that download from YouTube or similar platforms.
- Telemetry or analytics of any kind.
- Supporting Minecraft versions other than the latest stable one before v1.

## 6. Future: server component (Later)

Candidate features once a server side exists:

- **Server-defined music**: playlists or zones (lobby, arena, spawn) that Spoticraft honors when the
  player allows it.
- **Listen together**: a shared, synchronized session. It is straightforward for vanilla tracks. Imported
  tracks require the server to distribute audio, and bandwidth, moderation and copyright still need a
  design.
- **See what others are playing**: an opt-in display in the player list or name tag.

## 7. Constraints

- **Legal**: Spoticraft never redistributes copyrighted audio or official album art. Vanilla audio is read
  from the game's own assets. Downloading from YouTube violates YouTube's Terms of Service. Any yt-dlp
  usage is the user's responsibility, and the mod never bundles it.
- **Platform**: Minecraft 26.3 requires Java 25 and ships unobfuscated.
- **Performance**: decoding and DSP run off the main and render threads. The UI must stay smooth with
  libraries of about 10,000 tracks.
- **Privacy**: Spoticraft makes network calls only for features the user enables, such as URL import or
  Discord Rich Presence.

## 8. Project

- Led by a single maintainer. Contributors are welcome from day one.
- Free and open source. Optional donation links (Ko-fi / GitHub Sponsors) and Modrinth rewards.
- Published on Modrinth, CurseForge and GitHub Releases.

## 9. Open questions

| # | Question | Notes |
|---|---|---|
| Q1 | How exactly do we detect "music" registered by other mods? | Candidates: sound events with `stream: true` in `sounds.json`, IDs under `music.*`, sounds played in the `MUSIC` source. Needs a spike. |
| Q2 | Does direct URL import ship in v1 or later? | Network access, caching and error UX. |
| Q3 | Does playlist sharing (file / code) ship in v1 or v1.x? | |
| Q4 | Do OS media keys (SMTC / MPRIS) ship in v1 or v1.x? | Requires native interop per OS. |
| Q5 | Crowdin or Weblate? | Both offer free plans for open source. |
| Q7 | Who produces the original cover art? | Community contributions under CC-BY-4.0. |
| Q8 | Does the base package move to a GitHub organization before the API is published? | Moving later means renaming `io.github.joaccog.spoticraft` in every API consumer. |
