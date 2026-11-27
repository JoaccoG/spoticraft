# FLAC library (Java) by Project Nayuki

The FLAC decoder Spoticraft plays FLAC files with ([ADR-0012](../../../docs/adr/0012-decode-imported-formats-with-small-pure-java-readers.md)).

- **Project:** <https://www.nayuki.io/page/flac-library-java>
- **Source:** <https://github.com/nayuki/FLAC-library-Java> at commit
  `e807ab25e28a3759ac82e119a406490f8e336b9b` (2022-09-12)
- **License:** GNU Lesser General Public License, version 3 or later. The texts are the repository's
  [`LICENSE`](../../../LICENSE) and [`LICENSE.GPL`](../../../LICENSE.GPL).

The project is not published on Maven Central, so its classes live here. They are the `common` and
`decode` packages and the one class of the `encode` package that `common` refers to, copied without
changes. The encoder and the sample applications are left out.

The build compiles them with the `infra` module. The formatter and Error Prone skip them, so they stay
as upstream wrote them.

To update them, copy the same files from a newer commit and change the commit above.
