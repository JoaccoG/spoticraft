# ADR-0010: License the code under LGPL-3.0, require DCO sign-off, and never bundle downloaders

- **Status:** Accepted
- **Date:** 2026-10-17
- **Related:** [ADR-0006](0006-route-every-track-through-one-audio-pipeline.md),
  [ADR-0007](0007-store-user-data-in-json-and-queryable-data-in-sqlite.md),
  [ADR-0009](0009-release-from-trunk-with-merge-commits-and-automated-publishing.md)

## Why a decision was needed

Legal choices are the hardest to reverse.

- **Openness:** we want modifications of Spoticraft to stay open. Other mods should be able to integrate
  through its API under any license.
- **Non-code assets:** the metadata dataset and the original art need licenses suited to data and
  artwork.
- **Dependencies:** some candidate pure-Java decoders are LGPL-licensed.
- **Contributions:** we need a lightweight way to make sure contributors have the right to submit their
  code.
- **Downloads from platforms:** players want music from platforms like YouTube. Downloading from YouTube
  violates its Terms of Service, and shipping a downloader could jeopardize the mod's listings.

## Decision

| Asset | License |
|---|---|
| Source code | **LGPL-3.0-or-later** |
| Track metadata dataset | **CC0-1.0** (public domain dedication) |
| Original art (covers, icons, logo) | **CC-BY-4.0** |

- **License files per folder.** A `LICENSE` file at the root covers the code, together with the GPL text
  in `LICENSE.GPL`. The dataset and art folders each carry their own license file. Source files carry no
  license headers.
- **DCO 1.1 sign-off:** every commit carries a `Signed-off-by:` trailer (`git commit -s`) that a bot
  checks. Contributors keep the copyright of their code and license it under the repository's licenses.
- **Downloaders stay outside the mod:** Spoticraft never bundles, downloads or updates yt-dlp or any
  similar tool. A later **optional** integration may call a yt-dlp that the **user installs**. It will be
  off by default and will show a notice that the user is responsible for complying with the terms of each
  service.
- **Copyrighted media stays out of the repository and the jar:** vanilla audio is read from the game's
  own assets. Official album art is never used.

## Why this option

- **"Or later"** lets the code move to a future LGPL version without asking every contributor for consent,
  and it is the variant most LGPL projects use.
- **Folder-level license files** keep source files clean and make clear which license applies where.
- **LGPL-3.0** keeps Spoticraft itself open, because forks must publish their changes. API consumers stay
  free to choose their own license. It is common among community mods and combines cleanly with LGPL
  decoders.
- **CC0** for the dataset lets wikis, tools and other mods reuse it without friction. **CC-BY** credits
  artists.
- **DCO** leaves a record of who certified each contribution. The friction is close to zero, and it is
  standard practice in projects such as Linux and GitLab.
- **User-installed tools** keep a highly requested feature possible. The mod never distributes a
  downloader, so it takes on none of the legal and maintenance risk.

## Alternatives considered

- **MIT.** Maximum freedom. Discarded because it allows closed forks, and bundling LGPL libraries needs
  more care.
- **GPL-3.0.** Strong copyleft. Discarded because it may deter other mods from integrating.
- **MPL-2.0.** File-level copyleft. Discarded because it offers similar benefits and is less known in the
  modding scene.
- **LGPL for the code, the data and the art.** One license. Discarded because the LGPL was designed
  for software. Its terms are ambiguous for data and artwork.
- **CC-BY-SA-4.0 for data and art.** Share-alike. Discarded for the dataset because it adds friction to
  reuse.
- **Relying on GitHub's terms (inbound = outbound).** Zero friction. Discarded because it leaves no
  explicit certification of origin.
- **CLA.** Would allow relicensing later. Discarded because of the friction and the distrust it creates
  among contributors.
- **LGPL-3.0-only.** Full control over the exact terms. Discarded because moving to a future version
  would require every contributor's consent.
- **One-line SPDX headers + REUSE compliance.** Precise per-file licensing that CI can verify. Discarded
  because it adds noise to every file, and the licenses already map cleanly onto folders.
- **Full LGPL header block in every file.** The traditional approach. Discarded because it is noisy.
- **Built-in YouTube downloading.** The most convenient. Discarded because of the Terms of Service
  violation, the risk to distribution and its fragility.
- **Never supporting external sources.** The safest. Discarded because user-installed tools are a
  reasonable middle ground.

## Consequences

- **Positive:**
  - the project stays open, and integrators stay free;
  - the dataset is reusable;
  - contributions are traceable;
  - the mod distributes nothing legally risky.
- **Negative / costs we accept:**
  - relicensing requires consent from every contributor or a rewrite of their code;
  - contributors must remember `-s`. `git rebase --signoff` fixes a forgotten one;
  - the external-tool integration depends on the user's yt-dlp version.

## Revisit when

- A key dependency or integration partner requires a different license.
- Distribution platforms change their rules on downloader integrations.
