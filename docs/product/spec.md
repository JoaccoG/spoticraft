# Spoticraft — Product Specification

| | |
|---|---|
| **Status** | Draft — approved decisions, open questions listed at the end |
| **Last updated** | 2026-10-17 |
| **Target** | Minecraft Java Edition 26.3 · Fabric + NeoForge |
| **Related** | [Architecture Decision Records](../adr/README.md) |

> Spoticraft is not affiliated with, endorsed by, or connected to Spotify AB or Mojang Studios.

---

## 1. Vision

Minecraft's music is one of the most loved parts of the game, yet the game only lets players choose its
volume and, indirectly, how often it plays. **Spoticraft turns Minecraft into a music player that
feels like a modern streaming app — built first and foremost around Minecraft's own music.**

Players can browse, search and organize every track by composer, album, year and tags; build
playlists; decide what plays in which situation (the Nether, night, combat, underwater…); block the
tracks they never want to hear; and bring their own music into the game.

### 1.1 Positioning

Existing mods each cover a slice of this space:

| Area | Existing mods | Gap Spoticraft fills |
|---|---|---|
| Vanilla soundtrack as a player | Soundtrack Player | No rich metadata, no context rules |
| Import own songs | Overtune, CustomMusic+, Music Interface | Not centered on Minecraft's music; limited library features |
| Control vanilla music | Music Track Skip, Simple Music Control, Playlist | No library, search or context playlists |
| Custom discs in the world | Etched, AudioPlayer | World-content focus; Spoticraft never adds world content |

No mod combines **a full library (vanilla + other mods + resource packs + imported), contextual
playlists, a Spotify-grade UI, and an extension API**. That combination is Spoticraft's identity.

### 1.2 Principles

1. **Minecraft's music first.** Every feature must make listening to the game's own music better
   before it serves imported music.
2. **Comfortable to navigate and use.** UX quality is a feature, not polish.
3. **Feels like part of the game.** "Modern vanilla" aesthetic: Minecraft's font and textures, modern
   layout.
4. **Never touches the world.** No items, blocks, entities or gameplay changes — ever.
5. **Respects the player.** Zero telemetry, everything local, opt-in integrations.
6. **Built for the community.** Open source, documented, contributor-friendly, extensible.

### 1.3 Brand

- The name **Spoticraft** is kept as a community name.
- The visual identity (logo, colors, UI) is **original** — inspired by streaming apps in spirit, never
  copying Spotify's trademarks, color scheme, layout or iconography.

## 2. Target audience

- Players who love Minecraft's soundtrack (single-player and multiplayer).
- Modpack players who want control over the music their pack adds.
- Content creators who want predictable, curated music while recording.
- Server owners — later, once a server component exists (see §6).

## 3. Scope and runtime

- **Client-side only** for the first releases. Works on any server, including vanilla servers.
- A server component will be added **when a feature requires it** — this is a sequencing decision, not
  a limitation of the design.
- Supports **Minecraft 26.3** on **Fabric and NeoForge**. Backports are evaluated once the mod is
  mature.

## 4. Features

Legend for the **Release** column: **v1** = first stable release, **v1.x** = following minor
releases, **Later** = roadmap, not yet scheduled.

### 4.1 Music system takeover

| Feature | Release |
|---|---|
| Spoticraft replaces the vanilla situational music system | v1 |
| Configurable silence between tracks per playlist/context: none (continuous), short, vanilla-like, custom range | v1 |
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
| Original cover art for vanilla albums/collections (no official album art) | v1 (minimum set) |

### 4.3 Import

| Feature | Release |
|---|---|
| Formats: OGG, MP3, FLAC, WAV | v1 |
| Watched folders — read in place, never duplicated | v1 |
| Single-file import — copied into the Spoticraft library | v1 |
| Read embedded tags (ID3, Vorbis comments) and embedded cover art | v1 |
| Direct URL import (link to an audio file) | Open question (Q2) |
| Optional integration with a **user-installed** yt-dlp (never bundled or downloaded by the mod) | Later |
| Noteblock versions: play `.mid` / `.nbs` with noteblock sounds | Later |
| Experimental audio → noteblock conversion | Later |

### 4.4 Playback

| Feature | Release |
|---|---|
| Play/pause, next/previous, seek, shuffle, repeat (off/one/all) | v1 |
| Queue and "Up next", reorderable | v1 |
| Respects Minecraft's volume sliders and subtitles | v1 |

### 4.5 Contexts (situational playlists)

| Feature | Release |
|---|---|
| Presets ("Nether", "Night", "Combat", "Underwater", "Boss fight"…) assignable to a playlist in one click | v1 |
| Presets are data (JSON rules), not code | v1 |
| Advanced rule editor: combinable conditions (AND/OR), priorities | v1.x |
| Conditions: biome, dimension, time of day, weather, combat, underwater, altitude, boss nearby, … | v1 (preset set) / v1.x (full editor) |

### 4.6 Personal library

| Feature | Release |
|---|---|
| Playlists (create, edit, reorder) | v1 |
| "Liked" tracks | v1 |
| "Never play" — blocked everywhere, in every context and playlist | v1 |
| History and recently played | v1 |
| Basic listening statistics | v1 |
| Playlist folders | v1.x |
| "Wrapped"-style yearly summary, shareable | Later |
| Share playlists as a file or a paste-able code; missing imported tracks shown as "unavailable" | Open question (Q3) |
| Library stored globally (shared across launcher instances), with optional per-instance library | v1 |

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
- Community translations through a translation platform (Crowdin or Weblate — see Q5).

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
- **Listen together**: a shared, synchronized session (straightforward for vanilla tracks; imported
  tracks require the server to distribute audio — bandwidth, moderation and copyright to be designed).
- **See what others are playing** (opt-in), in the player list or name tag.

## 7. Constraints

- **Legal**: no redistribution of copyrighted audio or official album art. Vanilla audio is referenced
  from the game's own assets. YouTube downloading violates YouTube's Terms of Service; responsibility
  for any yt-dlp usage stays with the user, and the mod never bundles it.
- **Platform**: Minecraft 26.3 requires Java 25 and ships unobfuscated.
- **Performance**: decoding and DSP run off the main and render threads; the UI must stay smooth with
  libraries of ~10,000 tracks.
- **Privacy**: no network calls except those the user explicitly enables (e.g. URL import, Discord RP).

## 8. Project

- Maintainer-led (single maintainer), open to contributors from day one.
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
| Q6 | Which presets make the v1 set? | Proposal to be drafted. |
| Q7 | Who produces the original cover art? | Community contribution, CC-BY-4.0. |

## 10. Conventions to document

Agreed conventions that belong in `CONTRIBUTING.md` and the developer guide. They are parked here until
those documents exist.

| Convention | Target document |
|---|---|
| Everything in the repository is in English: code, comments, commits, issues, PRs, docs. Other languages exist only in the mod's translations. | `CONTRIBUTING.md` |
| Documentation lives in three places: repository files (`README.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, issue/PR templates), a **MkDocs Material** site on **GitHub Pages** built from `docs/` (user guide, developer guide, architecture, later the API reference), and the ADRs. | Developer guide |
| Mod ID: `spoticraft`. | Developer guide — conventions |
| Base Java package: `io.github.joaccog.spoticraft`, with subpackages mirroring modules and bounded contexts (e.g. `io.github.joaccog.spoticraft.core.playback`). Moving to a GitHub organization later implies a package rename, so decide before publishing the API. | Developer guide — conventions |
| Development environment: JDK 25 (Eclipse Temurin), IntelliJ IDEA with the Minecraft Development plugin. Gradle runs through the wrapper; no global install needed. | `CONTRIBUTING.md` — getting started |
| Commit format (Conventional Commits, scopes per bounded context), DCO sign-off (`git commit -s`). | `CONTRIBUTING.md` |
