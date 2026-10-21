# ADR-0005: Render the UI from immutable state with our own components

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Why a decision was needed

Two problems meet in the UI:

1. **Threads.** The UI renders on Minecraft's render thread, playback runs on an audio thread and
   persistence on an I/O executor. Sharing mutable state across them invites race conditions.
2. **Look and feel.** The product calls for a "modern vanilla" streaming-app experience: Minecraft's font
   and textures, with a layout made of a sidebar, cards, cover art, virtualized lists and a HUD
   mini-player. Vanilla widgets cannot express that. External UI frameworks add a dependency that
   players must install, and they may lag behind on one of the two loaders.

## Decision

- **Unidirectional data flow** (Redux/Elm style):

  ```
     UI ──intent──► application service ──► new immutable snapshot ──► UI renders
  ```

  The UI never mutates domain state. It dispatches intents (`PlayTrack`, `ToggleLike`, …). Services
  publish immutable snapshots (records) through an atomic reference swap.
- **Our own component layer** on top of vanilla rendering, in `common`: virtualized lists, cards, cover
  art, progress bars, text inputs and a simple flex-like layout.
- **Settings live inside the Spoticraft UI**, built with the same components and stored as JSON. Mod Menu
  (Fabric) and the NeoForge mod list open that same screen.

## Why this option

- Immutable snapshots are **thread-safe by construction**. The UI becomes a pure function of state, which
  makes it predictable, debuggable and testable.
- Owning the components gives **full control of the look**, **zero runtime dependencies** and
  **identical behavior on both loaders**.
- Building settings with the same components keeps the experience consistent.

## Alternatives considered

- **MVVM with observable bindings.** Convenient two-way binding. Discarded because bindings fire on
  arbitrary threads and every view needs careful thread marshalling.
- **Classic MVC.** Screens call services and read their state directly. The simplest option. Discarded
  because it couples screens to services and leaks threading concerns into UI code.
- **owo-ui (owo-lib).** A powerful declarative UI framework. Discarded because players would need an
  extra dependency and its NeoForge support on 26.3 was uncertain.
- **Vanilla widgets only.** The fastest to build. Discarded because it cannot reach the intended layout
  and UX quality.
- **YACL or Cloth Config for settings.** Ready-made config screens. Discarded because they add a
  dependency and look inconsistent with the rest of the mod.

## Consequences

- **Positive:**
  - a consistent UI that feels native to the game;
  - the UI and playback cannot race each other;
  - components are reusable across screens and the HUD.
- **Negative / costs we accept:**
  - intent and snapshot boilerplate;
  - snapshots must stay cheap for large libraries, through paging and virtualization;
  - we own a small UI toolkit: layout, focus, scrolling, accessibility and eventually controller support.

## Revisit when

- Maintaining the component layer starts to dominate UI work.
- A mature multi-loader UI library appears that fits the look and that players do not have to install.
