# Contributing to Spoticraft

Thanks for helping out. This guide explains how to set up the project, how a change reaches `main`, and the
conventions every change follows.

Everything in the repository is written in English: code, comments, commits, issues, pull requests and
documentation. Other languages only appear in the mod's translations.

Questions go to [Discussions](https://github.com/JoaccoG/spoticraft/discussions). The [support page](.github/SUPPORT.md) lists where
each kind of request goes.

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

## Making a change

1. **Start from an issue.** Issues labeled
   [`good first issue`](https://github.com/JoaccoG/spoticraft/labels/good%20first%20issue) and
   [`help wanted`](https://github.com/JoaccoG/spoticraft/labels/help%20wanted) are ready to pick up. For anything larger than a
   small fix, open an issue with one of the [issue forms](https://github.com/JoaccoG/spoticraft/issues/new/choose) first. Comment on
   the issue before you start so nobody else works on the same thing. Agreeing on the approach early
   saves you from rewriting the code later.
2. **Fork the repository and branch from `main`.** Name the branch after the kind of change and the change
   itself, for example `feature/playlist-folders`, `bugfix/queue-skip` or `docs/import-guide`.
3. **Keep commits atomic.** Each commit holds one idea and builds on its own.
4. **Run `./gradlew check`** before you push.
5. **Open a pull request against `main`** and fill in the template. It needs green CI and a maintainer's
   approval. CI builds the mod, checks your commits and launches the game with each loader to join a world.

Pull requests are merged with a merge commit. Every commit you write stays in the history under your name.

## Commit messages

Commits follow [Conventional Commits](https://www.conventionalcommits.org/). CI checks every commit in a pull
request against [`.commitlintrc.yml`](.commitlintrc.yml), and the release notes are generated from them.

```text
<type>(<scope>): <summary>
```

**Types:** `feat`, `fix`, `perf`, `refactor`, `docs`, `test`, `build`, `ci`, `chore`, `style`. A breaking
change adds `!` after the scope, as in `feat(api)!: rename the track source interface`.

**Scopes:**

| Change | Scope |
|---|---|
| Domain logic in `core` | The bounded context: `catalog`, `sources`, `playback`, `context`, `collections`, `insights` |
| Another module, or `core` as a whole | `api`, `core`, `infra`, `common`, `fabric`, `neoforge`, `architecture` |
| Anything else | `spec`, `adr`, `dataset`, `art`, `deps`, `ci`, `github`, `release`, `idea`, `vscode` |

Leave the scope out when a change spans several areas.

To check the commits of your branch before you push, install the commit tools once with Node.js and run
commitlint:

```sh
npm ci
npx commitlint --from main
```

```text
feat(playback): add repeat-one mode
fix(fabric): restore the volume after leaving a world
docs(adr): add ADR-0011 on playlist sharing
```

## Sign-off (DCO)

Every commit needs a `Signed-off-by` trailer. With it you certify the
[Developer Certificate of Origin](https://developercertificate.org/): you wrote the change, or you have the
right to submit it under the project's licenses. Git adds the trailer with `-s`:

```sh
git commit -s -m "fix(catalog): sort composers by surname"
```

CI checks that every commit carries a sign-off with its author's email. To sign off the commits already on
your branch, run `git rebase --signoff main`.

You keep the copyright of your contributions. Each one is licensed under the license of the folder it lives
in: LGPL-3.0-or-later for code, CC0-1.0 for `dataset/` and CC-BY-4.0 for `art/`.

## Code conventions

- **Formatting:** Palantir Java Format with 120 columns, enforced by Spotless. `./gradlew spotlessApply`
  fixes any violation.
- **Null safety:** every package has a `package-info.java` annotated with JSpecify's `@NullMarked`. NullAway
  fails the build on nullness errors. Mark values that can be null with `@Nullable`. In `common`, add
  `@Nullable` wherever Minecraft can return null, such as the player before a world loads.
- **Tests:** unit tests with JUnit and AssertJ for `core`. Integration tests for `infra` run against real
  SQLite databases and audio files.
- **Boundaries:** `api`, `core` and `infra` never import Minecraft or a loader. `core` only uses
  `jakarta.inject` for dependency injection. ArchUnit enforces both rules.

## Project conventions

- **Mod ID:** `spoticraft`.
- **Base package:** `io.github.joaccog.spoticraft`, with one subpackage per module and per bounded context.
  For example: `io.github.joaccog.spoticraft.core.playback`.
- **Documentation** lives in three places:
  - the repository files, such as this guide and the README;
  - the architecture decision records in [`docs/adr/`](docs/adr/README.md);
  - a documentation site built from `docs/` with MkDocs Material, for the user guide and the developer
    guide (planned).
