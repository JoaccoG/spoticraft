# ADR-0001: Target the latest Minecraft release on Fabric and NeoForge in Java

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)

## Why a decision was needed

Before writing any code we must fix the platform: which Minecraft versions, which mod loaders and which
language. Each choice multiplies or divides maintenance work for the rest of the project's life.

- Minecraft Java Edition moved to year-based versions in 2026. The latest stable release is **26.3**
  (2026-09-15). Since 26.1 the game ships **unobfuscated** and requires **Java 25**.
- Large modpacks still live on older versions (1.20.1, 1.21.1).
- Fabric dominates client-side mods. NeoForge hosts many large modpacks.
- Spoticraft touches a small part of the game: the sound engine, screens and HUD, input and a few mixins.

## Decision

1. **Minecraft:** target only the **latest stable release** (26.3 today). `main` moves to each new
   stable release. Backports are evaluated after v1. There is no multi-version tooling yet.
2. **Loaders:** ship for **Fabric and NeoForge** from the first release, from one repository. Loader-specific
   code stays in thin modules ([ADR-0002](0002-keep-domain-logic-in-a-minecraft-free-core.md)).
3. **Language:** the mod is written in **Java 25**. Build logic uses **Gradle Kotlin DSL** with a
   **version catalog**. Repository tooling (dataset validation, release helpers) is written in
   **Kotlin**.
4. **Build tooling:** each loader uses its **official Gradle plugin**.
   - `fabric/` uses **Fabric Loom**, with the non-remapping `net.fabricmc.fabric-loom` plugin for 26.1+.
   - `neoforge/` uses **ModDevGradle**.
   - `common/` compiles against vanilla Minecraft through ModDevGradle's NeoForm (vanilla) mode.
   - `api/`, `core/` and `infra/` are plain `java-library` modules.
   - Shared configuration lives in **our own convention plugins** (`build-logic/`, Kotlin DSL). They take
     ideas from MultiLoader-Template and follow our module layout.

## Why this option

- **Latest only:** one Minecraft target keeps a small team fast. The newest versions have Mojang's own
  names, so mappings are unnecessary.
- **Both loaders from day one:** our loader surface is small, so the extra cost is low. Retrofitting
  multi-loader support into a single-loader codebase later is expensive.
- **Java:**
  - It is the language of modding. Docs, templates, reference mods and Mixin are all Java-first.
  - Players need no extra language-adapter mod.
  - Every modder can contribute.
  - Java 25 (records, sealed types, pattern matching) closes most of the ergonomics gap.
- **Kotlin DSL + catalog:** typed, autocompleted build files and a single source of dependency versions
  across many modules.
- **Kotlin for tooling:** it is more concise for scripts. The drawbacks that ruled Kotlin out for the mod
  (a runtime adapter for players, Mixin) do not apply to tooling.
- **Loom + ModDevGradle:** each loader's own tooling is the best-supported path on new Minecraft
  versions. There is no third-party layer to wait for.
- **Own convention plugins:** our layout (`api`/`core`/`infra`/`common`) differs from the templates', and
  plugins keep each module's build file a few lines long.

## Alternatives considered

- **Latest + 1.21.1 (+ 1.20.1).** Reaches big modpacks. Discarded because it doubles or triples
  Minecraft-facing maintenance and testing before the mod has even proven itself.
- **Stonecutter (multi-version tool) from day one.** Discarded because it adds build complexity before
  there is a second version to support. The architecture keeps Minecraft-facing code small so it can be
  adopted later.
- **One git branch per Minecraft version.** Discarded because of the constant cherry-picking.
- **Fabric only.** Cheaper in the short term. Discarded because it misses the NeoForge modpack audience,
  and adding NeoForge later costs more than designing for it now.
- **NeoForge only.** Discarded because it misses most of the client-mod audience.
- **Kotlin for the mod.** More concise, with null safety. Discarded because players would need Fabric
  Language Kotlin or KotlinForForge, mixins would still be Java, and the contributor pool is smaller.
  Tooling recovers null safety ([ADR-0008](0008-enforce-quality-gates-in-the-build.md)).
- **Java for tooling too.** One language for all contributors. Discarded in favor of Kotlin's
  conciseness for scripts, where its runtime drawbacks do not apply.
- **Groovy DSL.** What most templates use. Discarded because it is untyped and has weaker IDE support in
  multi-module builds.
- **Architectury Loom.** One plugin for both loaders. Discarded because its support for 26.3 could not be
  confirmed, and some projects have moved from it to Loom + ModDevGradle.
- **Adapting MultiLoader-Template directly.** A faster start. Discarded because its layout would need
  heavy restructuring to fit `api`/`core`/`infra`/`common`.

## Consequences

- **Positive:**
  - a single codebase;
  - the widest audience across both loaders;
  - no runtime dependencies beyond the loaders;
  - modern Java.
- **Negative / costs we accept:**
  - many modpacks and other players on older versions cannot use Spoticraft at first;
  - two artifacts to build, test and publish per release;
  - tooling contributors need Kotlin;
  - two lint and format setups.

## Revisit when

- Several players or modpack authors ask for a specific older version and the core is stable. That calls
  for a Stonecutter ADR.
- A loader loses relevance, or a new one gains significant adoption.
- Kotlin tooling becomes a contribution barrier.

## Open follow-ups

- Kotlin formatter for tooling (for example ktlint through Spotless).
