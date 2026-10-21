# ADR-0002: Keep all domain logic in a Minecraft-free core

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0001](0001-target-latest-minecraft-on-fabric-and-neoforge.md),
  [ADR-0003](0003-wire-dependencies-at-compile-time-with-dagger.md),
  [ADR-0004](0004-decouple-contexts-through-a-typed-event-bus.md),
  [ADR-0005](0005-render-the-ui-from-immutable-state.md)

## Why a decision was needed

Spoticraft has to:

- run on two loaders now and possibly more Minecraft versions later;
- grow a server component (server-defined music, listening together) while keeping the client as it is;
- expose a public API to other mods once stable;
- accept many independent extensions (music sources, context conditions, integrations);
- let many contributors work in parallel without stepping on each other;
- keep most logic testable without launching Minecraft.

The classic multi-loader layout (`common` + one module per loader) puts all logic behind a Minecraft
dependency. That makes it slow to test and expensive to port.

## Decision

A **modular monolith** built with **hexagonal architecture** (ports and adapters) and split into
**bounded contexts**.

```
                 ┌──────────────────────────────────────────────┐
  LOADER PLUGS   │   fabric/        neoforge/       (server/)   │  entrypoints, registration,
                 │                                    later     │  loader events
                 └───────────────────────┬──────────────────────┘
                                         │ uses
                 ┌───────────────────────▼──────────────────────┐
  GAME ADAPTER   │   common/   (Minecraft, loader-agnostic)     │  screens, HUD, mixins, sound
                 │                                              │  engine output, game context
                 └───────────────────────┬──────────────────────┘
                                         │ implements ports of
                 ┌───────────────────────▼──────────────────────┐
  THE BRAIN      │   core/   (pure Java, ZERO Minecraft)        │
                 │  Catalog · Sources · Playback · Context      │
                 │  Collections · Insights                      │
                 └──────▲────────────────────────────▲──────────┘
                        │ implements ports           │ public contracts
                 ┌──────┴───────────────┐   ┌────────┴─────────────┐
  TECH ADAPTERS  │  infra/  (pure Java) │   │  api/                │
                 │  SQLite, JSON,       │   │  SPIs: sources,      │
                 │  decoders, DSP,      │   │  conditions, events  │
                 │  processes, Discord  │   └──────────────────────┘
                 └──────────────────────┘

  Golden rule: every dependency arrow points TOWARD core. core depends only on api.
```

**Bounded contexts.** These are packages inside `core`. Each has a *domain* layer (pure rules) and an
*application* layer (use cases and port interfaces). Contexts communicate only through application
interfaces and events.

| Context | Responsibility |
|---|---|
| Catalog | Tracks, composers, albums, tags, curated metadata, search |
| Sources | Where music comes from: vanilla, other mods, resource packs, folders, URLs, external tools, noteblocks |
| Playback | Player state machine, queue, repeat/shuffle, silence policy, pipeline orchestration |
| Context | Situation rules and presets. Decides which playlist should be active |
| Collections | Playlists, folders, likes, never-play list, sharing |
| Insights | History, statistics, yearly summaries |

**Dogfooding the API.** Built-in sources (vanilla, mods, resource packs, folders…) and context conditions
implement the same `api` interfaces (`TrackSource`, `ContextCondition`) that third-party mods will use.
Context presets are stored as data (JSON rules).

**Threads:**

| Thread | Work |
|---|---|
| MC main | Reads the game context, handles input |
| Render | Draws UI and HUD from immutable snapshots |
| Audio | Decoding and DSP |
| I/O executor | Persistence and scanning |

**Server later.** The client is fully functional on its own. A `server` module and a
networking port are added when the first feature that needs them is approved.

**Enforcement.** ArchUnit tests in CI fail the build when a boundary is crossed. For example:

- `core` must not depend on `net.minecraft..`, loader packages or infrastructure libraries;
- a context must not reach into another context's internals.

## Why this option

- Most logic becomes unit-testable in milliseconds, and the tests never launch the game.
- Minecraft and loader upgrades, and future backports, touch only `common` and the loader modules,
  which are the small surface.
- A server module, the public API and new sources or integrations are *additive*. Each one plugs into the
  existing structure.
- Packages plus ArchUnit give strong boundaries and avoid the build overhead of one Gradle module per
  context.

## Alternatives considered

- **Classic `common` + loaders.** The simplest layout and familiar to modders. Discarded because all logic
  would depend on Minecraft. Tests would be slow, and every port would touch everything.
- **One Gradle module per bounded context.** The compiler enforces the boundaries. Discarded *for now*
  because of the build overhead and contributor friction. ArchUnit gives most of the benefit.
- **Microkernel (every feature is a dynamically loaded plugin).** Maximum extensibility. Discarded because
  a mod does not need that complexity.

## Consequences

- **Positive:**
  - fast tests;
  - cheap ports to new versions;
  - clear "where does this code go?" answers;
  - parallel contributions with few conflicts.
- **Negative / costs we accept:**
  - more modules and indirection than a typical mod;
  - contributors must learn the layout. The developer guide and explicit ArchUnit failure messages help.

## Revisit when

- Boundary violations keep reappearing despite ArchUnit. Consider promoting contexts to Gradle modules.
- The team grows enough that per-context ownership would help.
- A context turns out to have no real logic of its own. Merge it into another.
