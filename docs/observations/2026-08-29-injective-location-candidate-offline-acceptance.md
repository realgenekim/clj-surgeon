# Injective Location Candidate: Offline Acceptance

Date: 2026-08-29

Verdict: **NO-GO before Anvil model activation**

Candidate: `7bf0d3d4063454496d26d610d1a2ff09781ff0e2`

Candidate tree: `7cc68f3ed87db8fc42e092e371edf01ef9f25099`

Control: `24056d28fc42f071fb8948bc339a03e716eac4ef`

This is an acceptance result, not a product change. No install, reload, shared
port, analyzer, or Anvil model arm was started.

## Identity gate: GO

All supplied identities were recomputed in a clean detached worktree:

| Evidence | SHA-256 or identity |
|---|---|
| Candidate tree | `7cc68f3ed87db8fc42e092e371edf01ef9f25099` |
| Binary diff from control | `3d71c1696d4cc0056562173211d30f9cd2ad29e2b25875d883a0e66f577b0f17` |
| Active EARS file | `6167805053a25655bf348f991a04f25ebf110867e17e64c24ef84ae508e69206` |
| Retained manifest | `3ea6005ab4deb02f24ffedee52d79934f25f0b847a85606f046ca80135f88feb` |
| Product normalizer | `6152ff9658fe15ee548a1ef031a12789a62af4414c51cc090d5b696c15255af2` |
| Replay implementation | `7c79fa7ae28af749a87a993c1c7ee85f05b5c24a5d6ed5c7cfe5b94bb0d92bc6` |
| Replay test | `61aa14c46bfb16c5983e8808ccef9e92f3194fca71dd2e0a85a5ab1926fad5f4` |
| Product witness test | `1c0a3648a4a9523fd7c80f72d81c4260b680cbbcaf7ed8ba519e602f3bb71210` |
| Fixture Git tree | `aacc22372a1fc454d0937408564e64a6b06317c9` |

The 12 changed paths are confined to the normalizer, MCP adapter/schema/
transaction seams, permanent tests, EARS status, and retained replay artifacts.
`git diff --check` passed. The detached worktree remained clean.

## Mechanism gate: green but incomplete

The exact focused candidate witness passed:

```text
5 tests
77 assertions
0 failures
0 errors
```

It proves the three positive injective relations, bounded evidence without
source bodies, mixed-batch atomic refusal, the principal ambiguity matrix, and
the direct generic-change path. The retained product replay reports eight
accepted calls, four unique reconstructed requests, 51 matches, nine files,
and exact future hashes.

One earlier combined focused-test process outlived its wrapper yield and ran at
the same time as the scored focused process. It was stopped only after it had
already exited, and its output was unrecoverable. It is an unscored duplicate
harness attempt, not evidence. No further JVM was launched on Skiff. The local
load finding strengthened the decision to stop before any broader local gate.

## Activation blockers

### 1. The raw retained corpus is not bound to the permanent witness

The committed manifest still names
`/tmp/clj-surgeon-namespace-replay.1Uggqs`. The eight raw capture files exist
and match their capture hashes today, but `product-report` does not read them.
It reconstructs four unique public requests from static migration data. The
permanent test would still pass if the raw captures disappeared or changed.

The eight runs contain five unique capture-file hashes and four unique public
request bodies. Earlier protocol text incorrectly called all five request
bodies; this receipt and its machine-readable protocol correct that count.

Required ratchet: retain the raw capture capsule durably, bind every path, byte
count, capture hash, request hash, role, and multiplicity, and make deletion or
replacement fail the ordinary test.

### 2. Owner and declared-count preservation is aggregate only

The replay checks `owner-row-count=23` and `declared-match-count=27`. It does
not compare the exact ordered owner/count rows. A permutation or substitution
that preserves both totals can pass.

Required ratchet: compare the exact ordered row identity from each retained
candidate call through normalization and compilation.

### 3. Generic-route non-invocation is under-witnessed

The direct generic `changes` test infers non-invocation from missing result
evidence. Static routing is consistent with the design: only validated compact
edits carry `:compact-location-normalization`, and only that plan installs the
transaction `:prepare-spec` hook. However, no throw-on-call witness proves zero
normalizer calls for retained basis, extraction, standalone programs, or CLI.

Required ratchet: install a spy that throws if the normalizer is entered and
exercise the complete generic catalog through its normal product entrances.

### 4. Candidate-specific client-visible one-tool evidence is absent

Internal profile and schema tests prove that an edit-only profile exists. The
existing external surface observer targets the rejected synthetic
`symbol_migration` experiment, not this candidate. There is no exact
candidate-specific advertised-to-SDK-to-Codex registry receipt proving one
visible `edit_clojure` tool with this description and schema.

Required ratchet: start one private port-zero candidate server, capture the
fresh client registry without a model call, and validate it through the
existing fail-closed observer. This must happen after the product witnesses
above pass.

### 5. `.cljc` platform ambiguity lacks an exact witness

Reader-conditional ambiguity is tested only with a `.clj` file path. The EARS
matrix explicitly names platform ambiguity.

Required ratchet: an exact `.cljc` fixture must refuse without an explicit,
fully proven platform interpretation.

### 6. Duplicate namespace-named owners lack an exact witness

The suite covers one competing namespace-named owner and duplicate complete
owners, but not two same-name top-level owners competing with the namespace
name for `within.form` fallback.

Required ratchet: add the exact two-owner case and require pre-write refusal.

## Decision

The implementation mechanism is promising and the scoped identity is exact,
but the current evidence is not yet strong enough to spend four Sol/high model
runs. The first four blockers violate explicit activation gates; the final two
leave named EARS falsifiers unwitnessed.

SURGEON1 was sent the exact NO-GO result under bridge message
`agentmsg-a1293151d1eb`. The next candidate should close all six gaps. Then
SURGEON2 reruns this bounded offline matrix and, only on full green, releases
the serial `A/B, B/A` Anvil cohort.
