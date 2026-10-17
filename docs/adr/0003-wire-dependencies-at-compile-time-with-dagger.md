# ADR-0003: Wire dependencies at compile time with Dagger

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Context — why a decision was needed

The hexagonal layout produces many small components wired through ports: services, repositories,
decoders, sources and event subscribers. The object graph differs per platform: Fabric, NeoForge, test
harnesses and, later, a server. Something has to assemble it, and that choice shapes every class
constructor in the project.

## Decision

Use **Dagger** for dependency injection. Dagger generates the wiring code at compile time through an
annotation processor.

- `core` uses only the standard **`jakarta.inject`** annotations (`@Inject`, `@Singleton`) and has no
  dependency on Dagger. ArchUnit enforces this.
- Dagger `@Module`s and `@Component`s live in the edge modules (`infra`, `common` and the loader modules).
- Each platform (Fabric, NeoForge, tests, a future server) has its own `@Component` that assembles the
  graph.
- Use constructor injection. Domain classes do not use field injection.

## Why this option

- A missing or ambiguous binding is a **compile error**, not a crash at game start.
- The generated code is plain Java with **no runtime reflection**, so it starts fast and is easy to read
  when debugging.
- It scales with the graph: adding a component means annotating it, not editing a growing hand-written
  factory.
- Using only standard annotations in `core` keeps the domain independent of the DI library. Replacing
  Dagger later would touch only the edges.

## Alternatives considered

- **Manual composition root** (one class per platform wires everything with `new`) — no library and no
  magic. Discarded because the wiring becomes long and error-prone as the graph grows, with nothing
  verifying it.
- **Guice** — a popular DI container. Discarded because it relies on runtime reflection, which means
  slower startup, errors that only show up at runtime, and a heavier dependency in a game mod.
- **Dagger annotations everywhere, `core` included** — more direct. Discarded because `core` would
  depend on a specific DI library.

## Consequences

- **Positive:** verified wiring; per-platform graphs fall out naturally; tests can build small graphs
  with fakes.
- **Negative / costs we accept:**
  - an annotation processor in the build, which must be verified with both loaders' tooling;
  - a learning curve for contributors new to Dagger;
  - Dagger's small runtime library must be bundled in the mod jar.

## Revisit when

- Annotation processing causes recurring build issues with loader tooling.
- Contributors consistently struggle with Dagger (consider the manual composition root again).
