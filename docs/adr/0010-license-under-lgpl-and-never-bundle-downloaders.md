# ADR-0010: License the code under LGPL-3.0, require DCO sign-off, and never bundle downloaders

- **Status:** Accepted
- **Date:** 2026-10-17
- **Related:** [ADR-0006](0006-route-every-track-through-one-audio-pipeline.md),
  [ADR-0007](0007-store-user-data-in-json-and-queryable-data-in-sqlite.md),
  [ADR-0009](0009-release-from-trunk-with-merge-commits-and-automated-publishing.md)

## Context — why a decision was needed

Legal choices are the hardest to reverse.

- **Openness:** we want modifications of Spoticraft to stay open, while other mods can integrate
  through its API under any license.
- **Non-code assets:** the metadata dataset and the original art need licenses suited to data and
  artwork.
- **Dependencies:** some candidate pure-Java decoders are LGPL-licensed.
- **Contributions:** we need a lightweight way to make sure contributors have the right to submit their
  code.
- **Downloads from platforms:** players want music from platforms like YouTube, but downloading from
  YouTube violates its Terms of Service. Shipping a downloader could also jeopardize the mod's listings.

## Decision

| Asset | License |
|---|---|
| Source code | **LGPL-3.0-or-later** |
| Track metadata dataset | **CC0-1.0** (public domain) |
| Original art (covers, icons, logo) | **CC-BY-4.0** |

- **No per-file license headers.** A `LICENSE` file at the root covers the code, and the dataset and art
  folders each carry their own license file.
- **DCO 1.1 sign-off:** every commit carries a `Signed-off-by:` trailer (`git commit -s`), checked by a
  bot. Contributors keep the copyright of their code, which is licensed under the repository's licenses.
- **No bundled downloaders:** Spoticraft never bundles, downloads or updates yt-dlp or any similar tool.
  A later, **optional** integration may call a yt-dlp **installed by the user**. It will be off by
  default and show a notice that the user is responsible for complying with the terms of each service.
- **No redistributed copyrighted media:** vanilla audio is read from the game's own assets, and no
  official album art is used.

## Why this option

- **"Or later"** lets the code move to a future LGPL version without asking every contributor for consent,
  and it is the variant most LGPL projects use.
- **No per-file headers** keeps source files clean; the folder-level license files make clear which
  license applies where.
- **LGPL-3.0** keeps Spoticraft itself open (forks must publish their changes) while leaving API
  consumers free. It is common among community mods and combines cleanly with LGPL decoders.
- **CC0** for the dataset lets wikis, tools and other mods reuse it without friction. **CC-BY** credits
  artists.
- **DCO** leaves a record of who certified each contribution, at near-zero friction, and is standard
  practice (Linux, GitLab…).
- **User-installed tools only** keep a highly requested feature possible, without the mod distributing
  a downloader or taking on its legal and maintenance risk.

## Alternatives considered

- **MIT** — maximum freedom. Discarded because it allows closed forks, and bundling LGPL libraries
  needs more care.
- **GPL-3.0** — strong copyleft. Discarded because it may deter other mods from integrating.
- **MPL-2.0** — file-level copyleft. Discarded because it is less known in the modding scene, for
  similar benefits.
- **LGPL for everything, data and art included** — one license. Discarded because the LGPL is not
  designed for data or artwork, which makes its terms ambiguous there.
- **CC-BY-SA-4.0 for data and art** — share-alike. Discarded for the dataset because it adds friction to
  reuse.
- **No sign-off (inbound = outbound under GitHub's terms)** — zero friction. Discarded because there is
  no explicit certification of origin.
- **CLA** — would allow relicensing later. Discarded because of the friction and the distrust it
  creates among contributors.
- **LGPL-3.0-only** — full control over the exact terms. Discarded because moving to a future version
  would require every contributor's consent.
- **One-line SPDX headers + REUSE compliance** — precise per-file licensing, verifiable in CI. Discarded
  as noise in every file, since the licenses already map cleanly onto folders.
- **Full LGPL header block in every file** — the traditional approach. Discarded as noisy.
- **Built-in YouTube downloading** — the most convenient. Discarded because of the Terms of Service
  violation, the risk to distribution and its fragility.
- **Never supporting external sources** — the safest. Discarded because user-installed tools are a
  reasonable middle ground.

## Consequences

- **Positive:**
  - the project stays open, and integrators stay free;
  - the dataset is reusable;
  - contributions are traceable;
  - the mod distributes nothing legally risky.
- **Negative / costs we accept:**
  - relicensing requires consent from every contributor, or rewriting their code;
  - contributors must remember `-s` (fixable with `git rebase --signoff`);
  - the external-tool integration depends on the user's yt-dlp version.

## Revisit when

- A key dependency or integration partner requires a different license.
- Distribution platforms change their rules on downloader integrations.
