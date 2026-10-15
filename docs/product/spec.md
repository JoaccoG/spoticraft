# Spoticraft — Product Specification

| | |
|---|---|
| **Status** | Draft — approved decisions, open questions listed at the end |
| **Last updated** | 2026-10-15 |
| **Target** | Minecraft Java Edition 26.3 · Fabric + NeoForge |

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
