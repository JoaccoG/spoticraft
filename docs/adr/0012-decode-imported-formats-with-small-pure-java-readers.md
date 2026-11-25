# ADR-0012: Decode imported formats and read their tags with small pure-Java readers

- **Status:** Accepted
- **Date:** 2026-11-24
- **Related:** [ADR-0006](0006-route-every-track-through-one-audio-pipeline.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md),
  [ADR-0011](0011-identify-tracks-by-their-sound-resource-location.md)

## Why a decision was needed

[ADR-0006](0006-route-every-track-through-one-audio-pipeline.md) settled that Spoticraft decodes every
track itself with pure-Java libraries and left the libraries open. Imported music arrives as MP3, FLAC
and WAV as well as Ogg Vorbis. The library also shows what the files say about themselves: title,
artist, album, year and cover art.

The choice is constrained:

- the license must fit [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md);
- the code must run on Java 25 with `java.base` alone and stay away from the desktop modules of the JDK;
- decoding must stream so a long track never sits whole in memory;
- every library adds to the jar and to what we must keep working.

Pure-Java audio decoding is a quiet corner of the ecosystem. No MP3 decoder on Maven Central has seen a
release since 2024, and the FLAC decoders are older still.

## Decision

- **MP3** is decoded by **JLayer** (`javazoom:jlayer` 1.0.1, LGPL). Spoticraft uses only its frame
  decoder, which needs `java.base` alone. Each loader nests the library as its own jar, so a player can
  swap it as the LGPL allows.
- **FLAC** is decoded by **Project Nayuki's FLAC decoder** (LGPL-3.0-or-later). It is not published on
  Maven Central, so its decoder classes live in the repository under a package of their own with their
  license headers intact.
- **WAV** is read by a reader of our own. It handles PCM samples of 8, 16, 24 and 32 bits and 32-bit
  float samples.
- **Tags and cover art** are read by readers of our own: ID3v2 frames for MP3, Vorbis comments for Ogg
  and FLAC, and the `LIST/INFO` chunk for WAV. They read title, artist, album, year, track number and
  the front cover. Nothing else.

## Why this option

- JLayer is the best known pure-Java MP3 decoder and has years of use behind it. Its frame decoder has
  no dependency beyond `java.base`.
- Nayuki's decoder needs `java.base` alone and seeks to any sample. Its code is short and readable,
  which matters for code we now keep ourselves.
- WAV is a container around raw samples. A reader of our own is smaller than any library for it.
- The tag readers only need a handful of fields. Readers of our own stay a few hundred lines with no
  dependency, where a full tagging library brings in writing, many formats and about a megabyte of jar.

## Alternatives considered

- **JavaMP3** (`fr.delthas:javamp3`, MIT). Small with a simple stream API. Discarded because its
  repository is archived and it has far less use than JLayer.
- **jFLAC** (`org.jflac:jflac-codec`, LGPL). Published on Maven Central. Discarded because its core
  classes import `javax.sound` from the desktop modules.
- **`javax.sound` for WAV.** Built into the JDK. Discarded for the same reason.
- **jaudiotagger** for tags. Reads every tag of every format. Discarded because of its size and because
  it brings much more than we use.
- **Decoders of our own for every format.** No dependencies at all. Discarded because an MP3 decoder is
  a large and subtle piece of code to write and keep.

## Consequences

- **Positive:**
  - the four v1 formats decode with `java.base` alone;
  - the jar grows by a few hundred kilobytes;
  - the readers behind `TrackDecoder` and the tag port can each be replaced alone.
- **Negative / costs we accept:**
  - JLayer and Nayuki's decoder see no active development, so we fix what breaks in them ourselves;
  - the copied FLAC decoder is code we maintain, and its updates come in by hand;
  - the tag readers ignore rarer tags such as ID3v1, APE and MP4 atoms;
  - seeking in MP3 reads every frame header from the start up to the position because MP3 frames carry
    no index.

## Revisit when

- An actively maintained pure-Java decoder for MP3 or FLAC appears with a compatible license.
- Players report many files whose tags the readers miss.
- Users strongly demand formats such as M4A/AAC or Opus, which reopens
  [ADR-0006](0006-route-every-track-through-one-audio-pipeline.md).
