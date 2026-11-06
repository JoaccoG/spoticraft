# ADR-0006: Route every track through one audio pipeline that feeds Minecraft's sound engine

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)

## Why a decision was needed

Minecraft only decodes OGG Vorbis. Spoticraft must also play MP3, FLAC and WAV, and apply volume
normalization (v1) and an equalizer (v1.x). It must still behave like native game audio: honor the volume
sliders, show subtitles and coexist with sound mods such as Sound Physics Remastered.
Every extra format adds a dependency and jar size. Native libraries add per-platform binaries to build
and maintain.

## Decision

- Spoticraft **decodes audio itself**, runs it through a **DSP chain** and hands the PCM to **Minecraft's
  sound engine as a custom stream**. The stream plays as a non-positional sound in the music category.
- **Vanilla and imported tracks** go through the same pipeline.
- Decoders are **pure-Java libraries bundled in the jar** behind a `TrackDecoder` port. The jar carries
  no native binaries.
- The DSP chain is a list of composable stages behind a port. The equalizer and any later stage plug into
  it.

```
 Source ──► Decoder ──► raw PCM ──► Normalizer ──► Equalizer ──► MC audio stream ──► OpenAL ──► 🔊
 (file,     (infra)                 (infra/DSP)    (infra/DSP)   (common)            (Minecraft)
  vanilla…)
                └──────────────── runs on Spoticraft's audio thread ───────────────┘
```

## Why this option

- Feeding the game's own engine keeps the **native feel**. Sliders, subtitles and sound-mod compatibility
  come for free.
- One pipeline means normalization and EQ behave **identically for vanilla and imported tracks**.
- Pure-Java decoders behave **the same on Windows, macOS and Linux**. They add little jar size and leave
  us with no native code to maintain.

## Alternatives considered

- **Our own OpenAL sources through LWJGL, outside the sound system.** Maximum control. Discarded because
  it loses the slider, subtitle and sound-mod integration we want.
- **A `javax.sound` player independent from the game.** Fully isolated. Discarded because it integrates
  with nothing and may even use a different output device.
- **Bundled native FFmpeg.** Decodes any format. Discarded because it adds tens of MB per platform and a
  native maintenance burden.
- **Optional user-installed FFmpeg for extra formats.** The four v1 formats do not need it. It stays open
  as a future extension.

## Consequences

- **Positive:**
  - playback feels native to the game;
  - DSP behaves the same for every track;
  - decoding is portable.
- **Negative / costs we accept:**
  - this code depends on Minecraft's sound-engine internals (stream interfaces, sound instances). They can
    change between versions, and only manual checklists cover them;
  - pure-Java decoding is slower than native decoding, which is acceptable for music;
  - the format list is limited to what has good Java implementations.

## Revisit when

- A Minecraft update breaks the stream hook in a way that is hard to adapt.
- Users strongly demand formats that lack good pure-Java decoders, such as M4A/AAC or Opus.

## How it reaches the sound engine on 26.3

- **Stream hook.** The sound engine opens a sound file for every sound it plays. Each loader lets a sound
  hand over its own stream instead: Fabric API through `FabricSoundInstance.getAudioStream`, and NeoForge
  through `SoundInstance.getStream`. Neither loader needs a mixin for it.
- **Game music.** The game's own music stays quiet while a Spoticraft track plays. The game picks no
  music while the moment has none, so each loader reports no music for the moment: NeoForge through
  `SelectMusicEvent`, and Fabric through a mixin on `Minecraft.getSituationalMusic`.
- **Ogg Vorbis.** Every sound file of the game is Ogg Vorbis. Spoticraft decodes it with JOrbis, the
  library the game ships, so the jar carries no copy of it. The decoder keeps the file in memory, a few
  megabytes, so it knows the track's length from the last page and jumps close to a position by the
  page headers alone.
- **Pause and seek.** The sound engine reads a stream about four seconds ahead of what plays, so a
  change made to the stream would be heard seconds late. Pausing lets go of the stream and keeps the
  position, and resuming or seeking opens the track again from that position, which takes a moment.
  Pausing the sound in the engine instead would need an accessor into its private channels on each
  loader.
- **The end of a track.** For the same reason, a track is over once the engine lets go of its sound,
  a few seconds after its last sample was read. Spoticraft asks the engine about it on every client
  tick, and only then goes on to the next track.

## Open follow-ups

- Choosing the decoder libraries for MP3, FLAC and WAV, which arrive with file import. They need a
  license compatible with [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md), streaming
  decode and accurate seek.
