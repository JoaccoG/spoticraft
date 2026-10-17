# ADR-0009: Release from trunk with merge commits and automated publishing

- **Status:** Accepted
- **Date:** 2026-10-16
- **Related:** [ADR-0008](0008-enforce-quality-gates-in-the-build.md),
  [ADR-0010](0010-license-under-lgpl-and-never-bundle-downloaders.md)

## Context — why a decision was needed

We need a flow from a contributor's change to a published release. That flow must:

- keep `main` always releasable;
- write versions and changelogs from history, without manual work;
- keep every contributor's individual commits visible and attributed;
- publish to every platform where players find mods, without manual uploads.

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

- **Trunk-based development:** every change is made on a short-lived branch, one coherent unit of work
  each, and integrated into `main` with a **merge commit** (`--no-ff`). Never squash or rebase-merge, so
  every individual commit is preserved.
- **Contributors** open a PR. A PR needs green CI and maintainer approval to merge.
- **Maintainers** merge their own branches locally and push `main`. Branch protection lets maintainers
  bypass the PR requirement; CI runs on `main` after every push.
- Maintenance branches for older Minecraft versions exist only if a backport is approved.

**Commits and versions**

- Commits follow **Conventional Commits** (`feat(playback): …`, `fix: …`, `feat!: …`). Because every
  commit is kept, **commitlint checks every commit** in a PR.
- Versions follow **SemVer**, with the Minecraft version as build metadata: `1.2.0+mc26.3`.
- **release-please** keeps a release PR up to date with the next version and the generated
  `CHANGELOG.md`.

**Publishing**

- Merging the release PR tags the release, and CI publishes both loaders to **Modrinth** (the primary
  page), **CurseForge** and **GitHub Releases**.
- Monetization is limited to optional donation links (Ko-fi / GitHub Sponsors) and Modrinth rewards.

## Why this option

- Trunk-based development has the least ceremony that still keeps `main` safe.
- Maintainer branches skip the PR round-trip: a PR that its own author approves adds no review, only
  overhead. Contributions from outside still get a review and pre-merge CI.
- Merge commits **preserve every contributor's commits and attribution**, which matters more to a
  community project than a linear history.
- Conventional Commits let release-please compute versions and changelogs, so releases cost one click.
- Three channels reach almost every player: Modrinth for open-source users, CurseForge for its launcher
  and modpacks, and GitHub as the canonical archive.
- Renovate understands Gradle version catalogs and groups updates (for example, all Fabric artifacts in
  one PR).

## Alternatives considered

- **Codeberg / GitLab** — Codeberg is non-profit; GitLab has strong CI. Discarded because both have far
  less presence in the modding community, which makes contributing harder.
- **Squash merge** — one clean commit per PR, and only the PR title needs to be conventional. Discarded
  because it hides contributors' individual commits.
- **Every change through a PR, maintainers included** — one uniform path. Discarded because, with a
  single maintainer, the PR would be self-approved: ceremony without review.
- **GitFlow** — develop, release and hotfix branches. Discarded as too much ceremony for a mod, and it
  clashes with release-please.
- **Hand-written changelog (Keep a Changelog)** — more editorial control. Discarded as manual work that
  automation does well.
- **CalVer** — versions by date. Discarded because it cannot signal breaking API changes.
- **Modrinth only, or Modrinth + GitHub** — fewer listings to maintain. Discarded because they miss the
  CurseForge audience.
- **Dependabot** — built into GitHub. Discarded because it groups updates less and is less configurable.

## Consequences

- **Positive:** releases are cheap and predictable; the changelog is always accurate; contributors stay
  credited; every platform is updated at once.
- **Negative / costs we accept:**
  - every commit must be conventional and signed off (mitigated by CI feedback and a commit template);
  - history is less linear;
  - maintainer merges are only checked by CI after the push, so a red `main` is fixed forward;
  - platform tokens live as CI secrets;
  - three listings must stay consistent;
  - Renovate needs tuning to avoid PR noise.

## Revisit when

- Commit-message rules become the most common reason PRs fail.
- Maintaining several Minecraft versions in parallel (maintenance branches) becomes necessary.
- The project gains more maintainers, and their changes deserve peer review before reaching `main`.

## Open follow-ups

- Renovate's automerge policy (e.g. patch updates with green CI).
- Commit scopes, documented in `CONTRIBUTING.md`.
