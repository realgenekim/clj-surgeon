# Injective Location Third Candidate: Offline Acceptance

Date: 2026-08-29

Verdict: **GO for the frozen Anvil `A/B, B/A` model cohort**

Candidate: `4904d4ea52c1e1330bc9f8a04c8a5e393af9a758`

Candidate tree: `c47f1cce0b28696acebd29d0e66973621ea79e6e`

Control: `24056d28fc42f071fb8948bc339a03e716eac4ef`

This authorizes only the already-frozen serial four-run model experiment. It
does not authorize product integration, installation, reload, or shared-port
mutation.

## Identity and scope: GO

The supplied identities were independently recomputed in the clean detached
worktree
`/Users/genekim/src.local/clj-surgeon-injective-location-candidate-offline-v4`.

| Evidence | SHA-256 or identity |
|---|---|
| Candidate tree | `c47f1cce0b28696acebd29d0e66973621ea79e6e` |
| Binary diff from control | `790d9ae7b0f8623c5abf91b5dfea1ecdbf1937de06535186377a4c995bea1e5e` |
| Compact witness test | `004dda68c1e7e54ac46ba8a06680f62b71ec8c3cbe484c587239c5a6fb7135aa` |
| Active EARS file | `6167805053a25655bf348f991a04f25ebf110867e17e64c24ef84ae508e69206` |
| Retained manifest | `536a2b882e5ab3cdfd1563d445d3c2919c62cb9e2679ded1899f38be3d5a74ca` |
| Sorted raw-corpus hash manifest | `96c2fc32c1cc87d19e4558b54beb91c0590ca3da44d747318a15f303d5f772e1` |
| Product normalizer | `6152ff9658fe15ee548a1ef031a12789a62af4414c51cc090d5b696c15255af2` |

The only delta from the prior candidate `9f1c00e` is the compact witness test:
76 insertions and 18 deletions. The product source, schemas, EARS, normalizer,
retained manifest, and raw captures remain byte-identical. `git diff --check`
passed and the detached candidate worktree is clean.

## Both requested witness repairs are exact

The `MCP-OP-EDIT-015` throwing-spy test now sends both missing request shapes
through `mcp-tool/execute-request!`:

- direct generic `changes` completes normally while the compact normalizer is
  replaced with a function that throws on any call; and
- a public programs-only `edit_clojure` request preserves its current typed
  `invalid-mcp-request` behavior, reports `source_unchanged`, and never reaches
  the throwing normalizer.

The latter is intentionally a refusal witness. Programs-only currently fails
source-blind validation because generic `changes` are absent. The contract under
test is that compact location normalization does not reinterpret or alter that
route.

The new `.cljc` witness now exercises the correct `MCP-OP-EDIT-013` relation. A
platform-conditioned namespace contains `:require` clauses in both `:clj` and
`:cljs` branches. An omitted-location clause replacement refuses with
`compact-location-unresolved`, `source_unchanged=true`, and byte-identical source.
The reader-conditional complete-owner test is now correctly annotated
`MCP-OP-EDIT-014`.

## Independent bounded Anvil verification

Skiff was at load 174 with 29.8 GiB of 30 GiB swap used, so no local JVM was
started. The exact candidate was shipped as a complete Git bundle to the Anvil
`tester` seat. Both JVMs were serial and bounded by `-Xms64m -Xmx512m`. No model,
analyzer, server, nREPL, install, reload, or shared port was started.

| Gate | Result | Output SHA-256 |
|---|---:|---|
| Compact witness | 9 tests / 101 assertions / 0 failures / 0 errors | `d9a06f7d0dc76501063debb22247c5e7e79da59bdf0e66786711ac341969dc61` |
| Durable raw replay | 5 tests / 142 assertions / 0 failures / 0 errors | `9b65bb60048b6d7bdf345c122cd5435952eea03d61cc2f37d3c51b3df04cb3fc` |

The raw replay namespace runs its tests when required. The harness then called
`run-tests` explicitly, so the retained output contains two identical green
runs. This is one logical gate with an unscored duplicate harness execution,
not `N=2` evidence. It is retained verbatim rather than hidden.

The Clojure CLI created four untracked `.cpcache` files while resolving the
focused classpath. The postcondition audit named those files, removed only that
generated cache, and then proved exact commit, exact tree, no tracked or
untracked changes, and no candidate process alive. The source was never dirty.

The producing lane also reported a clean local milestone at the same candidate:
`make mcp-test` passed 278 tests and 2,385 assertions, including the operation
oracle and heap, admission, cclsp, and audit ancillary gates. Two earlier
250-millisecond admission-timeout failures occurred under load 179 and were not
candidate failures.

Raw outputs and machine-readable provenance are retained under
`dev/experiments/results/injective-location-4904d4e/`.

## Client surface and remaining per-run gates

The product surface is byte-identical to the already-qualified `6f96de0`
surface. Immutable commits `5893b0e` and `b7417ff` prove private MCP to SDK to
fresh Codex projection: exactly one visible `edit_clojure`, complete schema
equality, and no projection normalization. Changes since that proof are limited
to the JVM test alias and witness tests; no runtime or schema file changed.

This transfers the offline surface gate. It does not waive the frozen per-run
gate: each fresh control and candidate arm must still capture its exact
client-visible registry before `t0` and stop on any mismatch.

## Decision

All named pre-model gates are now represented and green. The prior NO-GO was
valuable: it forced the permanent suite to call the actual public entrances and
to distinguish namespace-clause platform ambiguity from owner ambiguity.

The correct next action is **GO** for exactly the frozen serial four-run pilot:

```text
run       1       2       3       4
arm       A       B       B       A

A = 24056d28fc42f071fb8948bc339a03e716eac4ef
B = 4904d4ea52c1e1330bc9f8a04c8a5e393af9a758
```

Every identity, correctness, route, timeout, cleanup, and fixed-pair rule in
`dev/experiments/injective_location_anvil_protocol.edn` remains binding. Any
post-token failure invalidates the cohort; there is no survivorship repair.
