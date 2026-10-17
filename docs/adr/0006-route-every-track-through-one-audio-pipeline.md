# ADR-0006: Route every track through one audio pipeline that feeds Minecraft's sound engine

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)

## Context — why a decision was needed

Minecraft only decodes OGG Vorbis, while Spoticraft must also play MP3, FLAC and WAV. It must also apply
volume normalization (v1) and an equalizer (v1.x). And it must still behave like native game audio:
honor the volume sliders, show subtitles and coexist with sound mods such as Sound Physics Remastered.
Every extra format adds a dependency and jar size, and native libraries add per-platform binaries to
build and maintain.

## Decision

- Spoticraft **decodes audio itself**, runs it through a **DSP chain** and hands the PCM to **Minecraft's
  sound engine as a custom stream**, played as a non-positional sound in the music category.
- **Every track**, vanilla included, goes through the same pipeline.
- Decoders are **pure-Java libraries bundled in the jar**, behind a `TrackDecoder` port. There are no
  native binaries.
- The DSP chain is a list of composable stages behind a port, so the equalizer (and anything later) is
  additive.

```
 Source ──► Decoder ──► raw PCM ──► Normalizer ──► Equalizer ──► MC audio stream ──► OpenAL ──► 🔊
 (file,     (infra)                 (infra/DSP)    (infra/DSP)   (common)            (Minecraft)
  vanilla…)
                └──────────────── runs on Spoticraft's audio thread ───────────────┘
```

## Why this option

- Feeding the game's own engine keeps the **native feel**: sliders, subtitles and sound-mod
  compatibility come for free.
- One pipeline means normalization and EQ behave **identically for vanilla and imported tracks**.
- Pure-Java decoders behave **the same on Windows, macOS and Linux**, add little jar size and leave no
  native code to maintain.

## Alternatives considered

- **Our own OpenAL sources via LWJGL, outside the sound system** — maximum control. Discarded because it
  loses the slider, subtitle and sound-mod integration we want.
- **A `javax.sound` player independent from the game** — fully isolated. Discarded because it integrates
  with nothing and may even use a different output device.
- **Bundled native FFmpeg** — decodes any format. Discarded because it adds tens of MB per platform and a
  native maintenance burden.
- **Optional user-installed FFmpeg for extra formats** — not needed for the four v1 formats. It stays
  open as a future extension.

## Consequences

- **Positive:** native-feeling playback; uniform DSP; portable decoding.
- **Negative / costs we accept:**
  - this code depends on Minecraft's sound-engine internals (stream interfaces, sound instances), which
    can change between versions and is covered only by manual checklists;
  - pure-Java decoding is slower than native, which is acceptable for music;
  - the format list is limited to what has good Java implementations.

## Revisit when

- A Minecraft update breaks the stream hook in a way that is hard to adapt.
- Users strongly demand formats without good pure-Java decoders (M4A/AAC, Opus).

## Open follow-ups

- A spike to confirm the stream hook on 26.3 for both loaders.
- Choosing the decoder libraries (license compatible with [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md),
  streaming decode, accurate seek).
