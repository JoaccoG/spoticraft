# Security policy

## Supported versions

Spoticraft has no release yet. Once it does, security fixes go into the latest release.

## Reporting a vulnerability

Please report vulnerabilities privately through
[GitHub's private vulnerability reporting](https://github.com/JoaccoG/spoticraft/security/advisories/new).
Public issues and discussions are visible to everyone, so keep vulnerabilities out of them.

A useful report includes:

- the Spoticraft, Minecraft and loader versions;
- the steps or the file that trigger the problem;
- what an attacker could achieve.

You get a first answer within a week. Once a fix is released, the advisory is published and credits you,
unless you prefer to stay anonymous.

## Scope

Spoticraft reads files and data that players get from other people. These areas matter most:

- audio files and their embedded tags and cover art;
- playlists shared as files or codes;
- the track dataset and context presets, including those that resource packs override;
- any feature that makes network calls, such as URL import.

Vulnerabilities in Minecraft, Fabric or NeoForge belong to those projects.
