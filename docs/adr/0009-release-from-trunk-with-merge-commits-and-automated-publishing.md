# ADR-0009: Release from trunk with merge commits and automated publishing

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0008](0008-enforce-quality-gates-in-the-build.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)

## Why a decision was needed

We need a flow from a contributor's change to a published release. That flow must:

- keep `main` always releasable;
- write versions and changelogs from history automatically;
- keep every contributor's individual commits visible and attributed;
- publish to every platform where players find mods with no manual uploads.

## Decision

**Hosting and CI**

- The project is hosted on **GitHub**.
- **GitHub Actions** runs on every PR and on `main`:
  - builds both loaders;
  - runs all quality gates ([ADR-0008](0008-enforce-quality-gates-in-the-build.md));
  - validates the dataset and presets against their JSON Schema;
  - runs commitlint;
  - checks the DCO sign-off.
- **Renovate** keeps dependencies current and groups related updates.

**Branching**

- **Trunk-based development:** every change is made on a short-lived branch that holds one coherent unit
  of work. It is integrated into `main` with a **merge commit** (`--no-ff`). Squash and rebase merges are
  never used, so every individual commit is preserved.
- **Contributors** open a PR. A PR needs green CI and maintainer approval to merge.
- **Maintainers** merge their own branches locally and push `main`. Branch protection lets maintainers
  bypass the PR requirement. CI runs on `main` after every push.
- Maintenance branches for older Minecraft versions exist only if a backport is approved.

**Commits and versions**

- Commits follow **Conventional Commits** (`feat(playback): …`, `fix: …`, `feat!: …`). Because every
  commit is kept, **commitlint checks every commit** in a PR.
- Versions follow **SemVer**: `1.2.0`. The mod metadata shows that plain version, because the game already
  knows its own. Jar names and platform listings lead with the Minecraft version:
  `spoticraft-fabric-26.3-1.2.0.jar`.
- **release-please** keeps a release PR up to date with the next version and the generated
  `CHANGELOG.md`.

**Publishing**

- Merging the release PR tags the release. CI then publishes both loaders to **Modrinth** (the primary
  page), **CurseForge** and **GitHub Releases**.
- Monetization is limited to optional donation links (Ko-fi / GitHub Sponsors) and Modrinth rewards.

## Why this option

- Trunk-based development has the least ceremony that still keeps `main` safe.
- Maintainer branches skip the PR round-trip. A PR that its own author approves adds overhead and no
  review. Contributions from outside still get a review and pre-merge CI.
- Merge commits **preserve every contributor's commits and attribution**, which matters more to a
  community project than a linear history.
- Conventional Commits let release-please compute versions and changelogs, so releases cost one click.
- Three channels reach almost every player: Modrinth for open-source users, CurseForge for its launcher
  and modpacks, and GitHub as the canonical archive.
- Renovate understands Gradle version catalogs and groups updates (for example, all Fabric artifacts in
  one PR).

## Alternatives considered

- **Codeberg or GitLab.** Codeberg is non-profit and GitLab has strong CI. Discarded because both have far
  less presence in the modding community, which makes contributing harder.
- **Squash merge.** One clean commit per PR, and only the PR title needs to be conventional. Discarded
  because it hides contributors' individual commits.
- **Maintainers also open PRs for their own changes.** One uniform path. Discarded because a
  single maintainer would approve their own PRs, which adds ceremony and no real review.
- **GitFlow.** Develop, release and hotfix branches. Discarded because it is too much ceremony for a mod
  and it clashes with release-please.
- **Hand-written changelog (Keep a Changelog).** More editorial control. Discarded because it is manual
  work that automation does well.
- **CalVer.** Versions by date. Discarded because it cannot signal breaking API changes.
- **Minecraft version as SemVer build metadata in the mod version** (`1.2.0+mc26.3`). Valid SemVer.
  Discarded because the game already knows its own version, so the suffix only adds noise to the mods screen.
- **Minecraft version first in the mod version** (`26.3-1.2.0`). Reads well. Discarded because Fabric
  parses it as a pre-release of `26.3`, so dependency ranges on Spoticraft compare wrong.
- **Modrinth alone, or Modrinth + GitHub.** Fewer listings to maintain. Discarded because they miss the
  CurseForge audience.
- **Dependabot.** Built into GitHub. Discarded because it groups updates less and is less configurable.

## Consequences

- **Positive:**
  - releases are cheap and predictable;
  - the changelog is always accurate;
  - contributors stay credited;
  - every platform is updated at once.
- **Negative / costs we accept:**
  - every commit must be conventional and signed off. CI feedback and a commit template help;
  - history is less linear;
  - CI checks maintainer merges only after the push, so a red `main` is fixed forward;
  - platform tokens live as CI secrets;
  - three listings must stay consistent;
  - Renovate needs tuning to avoid PR noise.

## Revisit when

- Commit-message rules become the most common reason PRs fail.
- Maintaining several Minecraft versions in parallel on maintenance branches becomes necessary.
- The project gains more maintainers and their changes deserve peer review before reaching `main`.

## Open follow-ups

- Renovate's automerge policy, for example for patch updates with green CI.
- Commit scopes. Resolved and documented in `CONTRIBUTING.md`.
