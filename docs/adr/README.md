# Architecture Decision Records

Why Spoticraft is built the way it is.

ADRs record **significant, hard-to-reverse technical decisions** that had real alternatives. They are
not the project's full documentation: product scope lives in the [product spec](../product/spec.md),
and contribution rules and conventions live in `CONTRIBUTING.md` and the developer guide.

## Process

- Copy [`template.md`](template.md) to `NNNN-decision-in-imperative-form.md`, using the next unused
  number. Numbers are never reused.
- Propose it through a pull request, like any other change.
- Accepted ADRs are immutable. To change a decision, write a new ADR that supersedes the old one, and
  set the old one's status to `Superseded by ADR-XXXX`.
- Every ADR states why the decision was needed, why the chosen option won, which alternatives were
  discarded and why, and when to revisit it.
