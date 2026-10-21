# ADR-0003: Wire dependencies at compile time with Dagger

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Why a decision was needed

The hexagonal layout produces many small components wired through ports: services, repositories,
decoders, sources and event subscribers. The object graph differs per platform: Fabric, NeoForge, test
harnesses and, later, a server. Something has to assemble it, and that choice shapes every class
constructor in the project.

## Decision

Use **Dagger** for dependency injection. Dagger generates the wiring code at compile time through an
annotation processor.

- `core` uses only the standard **`jakarta.inject`** annotations (`@Inject`, `@Singleton`). It never
  depends on Dagger, and ArchUnit enforces this.
- Dagger `@Module`s and `@Component`s live in the edge modules (`infra`, `common` and the loader modules).
- Each platform (Fabric, NeoForge, tests, a future server) has its own `@Component` that assembles the
  graph.
- Use constructor injection. Domain classes do not use field injection.

## Why this option

- A missing or ambiguous binding is a **compile error**. It can never crash the game at startup.
- The generated code is plain Java that uses **no runtime reflection**. It starts fast and is easy to read
  when debugging.
- It scales with the graph. Adding a component means annotating it. Nobody edits a growing hand-written
  factory.
- Using only standard annotations in `core` keeps the domain independent of the DI library. Replacing
  Dagger later would touch only the edges.

## Alternatives considered

- **Manual composition root.** One class per platform wires everything with `new`. It needs no library and
  hides nothing. Discarded because the wiring becomes long and error-prone as the graph grows, and
  nothing verifies it.
- **Guice.** A popular DI container. Discarded because it relies on runtime reflection. That means slower
  startup, errors that only show up at runtime, and a heavier dependency in a game mod.
- **Dagger annotations everywhere, including `core`.** More direct. Discarded because `core` would depend
  on a specific DI library.

## Consequences

- **Positive:**
  - the wiring is verified;
  - each platform gets its own graph naturally;
  - tests can build small graphs with fakes.
- **Negative / costs we accept:**
  - an annotation processor in the build, which must be verified with both loaders' tooling;
  - a learning curve for contributors new to Dagger;
  - Dagger's small runtime library must be bundled in the mod jar.

## Revisit when

- Annotation processing causes recurring build issues with loader tooling.
- Contributors consistently struggle with Dagger. Consider the manual composition root again.
