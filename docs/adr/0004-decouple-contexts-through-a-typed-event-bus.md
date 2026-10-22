# ADR-0004: Decouple contexts through a typed event bus

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Why a decision was needed

Many parts of Spoticraft react to the same facts. When a track starts:

- Insights records history;
- a "Now playing" toast appears;
- Discord Rich Presence updates;
- OS media controls refresh.

If Playback called each of them directly, it would depend on all of them. Every new integration would
mean editing Playback.

## Decision

Bounded contexts publish **domain events** on an **in-process event bus**.

```
                          ┌──────────────────────────┐
  Playback ─────────────► │  EventBus                │
  TrackStarted(sweden)    └──┬──────┬──────┬──────┬──┘
                             ▼      ▼      ▼      ▼
                      Insights   Discord  Toast  OS media
                      (history)  RP              controls
```

- Events are **immutable records** in **sealed hierarchies** (for example, `PlaybackEvent permits
  TrackStarted, TrackFinished, …`). Subscribers can pattern-match on them exhaustively.
- Subscribers register **by event type**, and each one receives events on **its own executor**.
- Events meant for the future public API live in `api`. Internal events live in `core`.

## Why this option

- New integrations are **added as subscribers**. Publishers stay unchanged.
- Per-subscriber executors keep a slow subscriber (a SQLite write, Discord IPC) from **stalling the audio
  thread**.
- Sealed types make the full set of events explicit. The compiler flags any unhandled case.

## Alternatives considered

- **Synchronous delivery on the publisher's thread.** The easiest to reason about. Discarded because one
  slow subscriber would block the publisher. In Playback that means audio stutter.
- **Observer interfaces on each service.** Explicit and type-safe. Discarded because every subscriber
  couples to the publisher's interface. That recreates the dependency web the architecture avoids.
- **A third-party event library such as Guava EventBus.** Discarded because it adds a dependency and
  reflection-based dispatch. A small typed implementation covers our needs.

## Consequences

- **Positive:**
  - contexts stay decoupled;
  - integrations are cheap to add;
  - the event types document how the system behaves.
- **Negative / costs we accept:**
  - delivery is asynchronous, so ordering is guaranteed only per subscriber;
  - tracing a flow needs event logging, planned as a debug option;
  - events in `api` become a compatibility promise once published.

## Revisit when

- Ordering bugs between subscribers appear.
- Event volume, such as per-tick context events, causes measurable overhead.
