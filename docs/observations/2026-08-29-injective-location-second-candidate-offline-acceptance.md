# Injective Location Second Candidate: Offline Acceptance

Date: 2026-08-29

Verdict: **NO-GO before Anvil model activation**

Candidate: `9f1c00eed389e93cf7f8c8a025c70b1483a36da2`

Candidate tree: `ef0453ff22ef5b6f001513d336bacc60e460277a`

Control: `24056d28fc42f071fb8948bc339a03e716eac4ef`

This is an adversarial acceptance result, not a product change. The review did
not launch an Anvil model, a JVM, an analyzer, an install, a reload, or a shared
port action. Static evidence was sufficient to stop before the deferred cold
gates.

## Identity gate: GO

The supplied identities were recomputed in the clean detached worktree
`/Users/genekim/src.local/clj-surgeon-injective-location-candidate-offline-v3`.

| Evidence | SHA-256 or identity |
|---|---|
| Candidate tree | `ef0453ff22ef5b6f001513d336bacc60e460277a` |
| Binary diff from control | `fc47d3e1985285024f52b7b79e441d55008013bd098f13d429e5bccb7574d8d9` |
| `deps.edn` | `1ed279e038bd840a097cbf2fe2a1d3901c6f8d593fa40660493d8e31bf161f99` |
| Active EARS file | `6167805053a25655bf348f991a04f25ebf110867e17e64c24ef84ae508e69206` |
| Retained manifest | `536a2b882e5ab3cdfd1563d445d3c2919c62cb9e2679ded1899f38be3d5a74ca` |
| Sorted raw-corpus hash manifest | `96c2fc32c1cc87d19e4558b54beb91c0590ca3da44d747318a15f303d5f772e1` |
| Product normalizer | `6152ff9658fe15ee548a1ef031a12789a62af4414c51cc090d5b696c15255af2` |
| Candidate replay implementation | `9375d701cfa0bef61a76d72b49c76fbe12f07b851290e5fba43a3b672b07f396` |
| Candidate replay test | `40a856be4292b9c008bb530ff3ca454a06a4751e027e13f20b4dd1f13bc89df7` |
| Candidate product witness test | `34815c268ef84f1a2bebade62b5fb9e4b30a8ec12e4a2c4d918d20ba950e0896` |
| Raw-corpus Git tree | `a53e5065db260ccc34299041624915ec0fe7b3da` |

`git diff --check` passed. The detached candidate worktree remained clean.
The only delta from `6f96de0` is `deps.edn`: the MCP test alias now directly
includes `babashka/fs` and `babashka/process`. The product sources, schema,
normalizer, specs, retained manifest, raw corpus, and witness tests are
byte-identical. The two witness blockers found at `6f96de0` therefore apply
unchanged to final candidate `9f1c00e`.

## Repairs that passed review

Four of the six prior gaps are closed.

1. The eight raw captures are committed under
   `dev/experiments/namespace_tolerance_retained_corpus`. The replay now reads
   each capture and checks its schema, exact bytes, capture hash, and canonical
   request hash. The eight files match the committed manifest.
2. The replay compares the exact ordered 23 owner/count rows. Their declared
   counts sum to 27. Aggregate equality can no longer hide a permutation or
   substitution.
3. Duplicate namespace-named owners have an exact refusal witness. Two
   top-level owners named `sample.app` prevent fallback from an explicit
   `within.form=sample.app` selector to the namespace owner.
4. The unchanged product surface at predecessor `6f96de0` is proven by immutable commit
   `5893b0eb441a4300d9b1057bde412a5ed25f47e3`. Its 15-file evidence manifest
   verifies. A private 512 MiB, port-zero candidate MCP advertised the four
   canonical server tools; a fresh Codex profile exposed only `edit_clojure`.
   The advertised and client-visible complete input-schema hashes are equal,
   `within` is optional on both surfaces, the process is dead, and port 52299
   is closed. Companion commit
   `b7417ffdb4031c4fb1099c569298355b2d3cf9d3` ran the retained fail-closed
   full-surface observer over those immutable receipts. Its result-manifest
   SHA-256 is
   `ce35008493a6a6f08507f1ffdca4d60cf67f5cb450bd59336330ce92ad043372`;
   the exact verdict is `ok=true`, `source=codex-mcp-registry`,
   `tool=edit_clojure`, and `normalizations=[]`. Because the final candidate
   changes the test alias only, this is strong supporting evidence for
   `9f1c00e`; it is not represented as a new exact-final-candidate runtime run.
   No model call occurred.

The candidate's focused results reported by the producing lane are 5 tests / 142
assertions for raw replay and 8 tests / 93 assertions for the compact route and
falsifier suite. This reviewer did not duplicate those JVM runs on Skiff because
the static activation failures below are decisive and local load was above 100.

## Activation blocker 1: the zero-normalizer witness misses product routes

`noncompact-routes-never-invoke-the-compact-normalizer` correctly installs a
throwing replacement for `compact-location/normalize-spec`. It covers retained
basis, extraction, and CLI `:change`.

It does not exercise direct generic `changes` through
`mcp-tool/execute-request!`. The case named `standalone programs` calls
`program-tool/execute-request!`, which is the separate transform entrance. It
does not exercise the public `edit_clojure` `"programs"` request shape through
`mcp-tool/execute-request!`.

The test's final zero-call assertion therefore cannot prove the complete
`MCP-OP-EDIT-015` noncompact route catalog. The required repair is mechanical:

- put one direct generic `changes` request under the same throwing spy; and
- put one public `edit_clojure` `programs` request through
  `mcp-tool/execute-request!` under the same spy.

Both cases must preserve their ordinary compiled intent and public result.

## Activation blocker 2: the `.cljc` witness tests the wrong relation

`cljc-platform-conditional-owner-does-not-authorize-a-location` uses an
omitted-location complete `defn` inside a reader conditional. That is the named
owner relation in `MCP-OP-EDIT-014`.

The missing gate is the `MCP-OP-EDIT-013` namespace-clause relation. Its EARS
requirement explicitly says that platform ambiguity must refuse. The candidate
has no `.cljc` case where an omitted-location namespace clause is
platform-conditioned or otherwise branch-ambiguous.

Required repair:

- add an exact `.cljc` namespace-clause request for `MCP-OP-EDIT-013`;
- require `compact-location-unresolved`, no mutation attempt, and source
  unchanged; and
- change the current owner-case annotation from `MCP-OP-EDIT-012` to
  `MCP-OP-EDIT-014`.

The machine-readable protocol had also placed platform ambiguity under
`MCP-OP-EDIT-014`. This receipt corrects the protocol to match the approved
EARS text.

## Decision

The second candidate made substantial evidence progress: durable capture
binding, exact row identity, duplicate-owner refusal, and the real Codex
one-tool surface are now proven. The remaining failures are small witness gaps,
not evidence that the production normalizer is wrong.

They are still activation failures. Launching the four Sol/high `A/B, B/A`
cohort now would spend model tokens before the product's stated generic-route
and platform-ambiguity laws are mechanically represented. The correct action
is **NO-GO**, amend the two test seams above, mint a new immutable candidate,
and rerun only this bounded offline matrix before any model token.
