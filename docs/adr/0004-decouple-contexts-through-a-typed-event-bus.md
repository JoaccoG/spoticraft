# ADR-0004: Decouple contexts through a typed event bus

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Context — why a decision was needed

Many parts of Spoticraft react to the same facts. When a track starts:

- Insights records history;
- a "Now playing" toast appears;
- Discord Rich Presence updates;
- OS media controls refresh.

If Playback called each of them directly, it would depend on all of them, and every new integration
would mean editing Playback.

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
  TrackStarted, TrackFinished, …`), so subscribers can pattern-match exhaustively.
- Subscribers register **by event type**, and each one receives events on **its own executor**.
- Events meant for the future public API live in `api`; internal events live in `core`.

## Why this option

- New integrations are **added as subscribers**; publishers never change.
- Per-subscriber executors guarantee that a slow subscriber (a SQLite write, Discord IPC) can **never
  stall the audio thread**.
- Sealed types make the full set of events explicit, and the compiler flags any unhandled case.

## Alternatives considered

- **Synchronous delivery on the publisher's thread** — easiest to reason about. Discarded because one
  slow subscriber would block the publisher, and in Playback that means audio stutter.
- **No bus; observer interfaces on each service** — explicit and type-safe. Discarded because every
  subscriber couples to the publisher's interface, which recreates the dependency web the architecture
  avoids.
- **A third-party event library (e.g. Guava EventBus)** — discarded because it adds a dependency and
  reflection-based dispatch for something a small typed implementation handles.

## Consequences

- **Positive:** contexts stay decoupled; integrations are cheap to add; the event types document how the
  system behaves.
- **Negative / costs we accept:**
  - delivery is asynchronous, so ordering is guaranteed only per subscriber;
  - tracing a flow needs event logging (planned as a debug option);
  - events in `api` become a compatibility promise once published.

## Revisit when

- Ordering bugs between subscribers appear.
- Event volume (e.g. per-tick context events) causes measurable overhead.
