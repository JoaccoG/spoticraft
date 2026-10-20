# Contributing to Spoticraft

Thanks for helping out. This guide explains how to set up the project, how a change reaches `main`, and the
conventions every change follows.

Everything in the repository is written in English: code, comments, commits, issues, pull requests and
documentation. Other languages only appear in the mod's translations.

## Getting started

### Requirements

- **JDK 25.** Eclipse Temurin is recommended. When Gradle cannot find JDK 25 on your machine, it downloads
  one.
- **Git.**
- **IntelliJ IDEA or VS Code.** The repository shares the settings both of them need.

Gradle runs through the wrapper (`./gradlew`), so there is nothing else to install.

### IntelliJ IDEA

1. Open the repository folder. IntelliJ imports the Gradle build on its own.
2. Install the plugins IntelliJ asks for: **Minecraft Development** and **palantir-java-format**.
3. The run configurations appear after the Gradle sync. Loom and ModDevGradle generate them.

### VS Code

1. Open the repository folder and install the recommended extensions when VS Code suggests them.
2. ModDevGradle writes the NeoForge launch configuration to `.vscode/launch.json` during the Gradle import.
   Run `./gradlew :fabric:vscode` to add the Fabric one.
3. `launch.json` contains paths from your machine. Git ignores it.

### Common commands

| Command | What it does |
|---|---|
| `./gradlew build` | Compiles everything, runs every check and builds the jars |
| `./gradlew check` | Runs formatting, null-safety, tests and architecture rules |
| `./gradlew spotlessApply` | Formats the code |
| `./gradlew :fabric:runClient` | Starts the game with Spoticraft on Fabric |
| `./gradlew :neoforge:runClient` | Starts the game with Spoticraft on NeoForge |

## Project layout

| Folder | Contents |
|---|---|
| `api` | Public API for other mods |
| `core` | Domain logic without Minecraft, one package per bounded context |
| `infra` | Storage, audio decoding and integrations that need no Minecraft |
| `common` | Minecraft code shared by both loaders |
| `fabric`, `neoforge` | Loader entry points and loader-specific code |
| `architecture-tests` | ArchUnit rules that enforce the module boundaries |
| `build-logic` | Gradle convention plugins shared by every module |
| `dataset` | Curated track metadata (CC0-1.0) |
| `art` | Original artwork (CC-BY-4.0) |
| `docs` | Product specification and architecture decision records |

The [architecture decision records](docs/adr/README.md) explain why the project is built this way. Read
[ADR-0002](docs/adr/0002-keep-domain-logic-in-a-minecraft-free-core.md) before your first code change.
