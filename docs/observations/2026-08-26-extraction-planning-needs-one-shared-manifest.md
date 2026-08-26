# Extraction Planning Needs One Shared Manifest

**Date:** 2026-08-26  
**Scope:** read-only CLI/MCP parity audit  
**Tracking:** `clj-surgeon-9xi`

## Conclusion

Clj-surgeon already contains the extraction engine in transport-neutral pieces.
The missing capability is one read-only compiler that composes those pieces
into a snapshot-bound migration manifest. CLI and MCP should project the same
domain evidence through separate transport envelopes.

Do not build a second extraction engine. Do not shell from MCP to CLI. Do not
couple the first slice to semantic-provider warmup or write authority.

## Existing Evidence and Gaps

| Evidence | Existing seam | CLI | MCP | Gap |
|---|---|---:|---:|---|
| Transitive dependencies | `analyze/intra-ns-deps`, `dep-tree` | yes | no | Pure logic is reusable. |
| Suggested extraction closure | `analyze/extraction-closure` | `:ls-extract` | no | Evidence only; never selection authority. |
| Non-mutating preview | `extract/compile-plan` | `:extract` | internal to write | The best shared seam is already pure. |
| Exact future parse proof | `extract/compile-candidates` | internal | internal | Not projected before write. |
| Internal callers and source require | `extract-header/remaining-source-callers` | yes | internal | Already transport-neutral. |
| External caller candidates | `compile-plan`, quoted-Var scan | structural | internal | Structural zero-callers is not authority. |
| Semantic callers | retained `prepare-change` bundle | no | yes | MCP-only evidence needs a shared normalized seam. |
| Declare analysis | `fix-declares/plan` | yes | no | Reads files and shells despite its pure docstring. |
| Form cycles | `analyze/topological-sort` | yes | no | Does not prove namespace-cycle safety. |
| Hashes and gates | extraction receipts and prose plans | execution-oriented | execution-oriented | Read manifest needs explicit hashes and pending gates. |

The current CLI `extract!` recomputes its plan. MCP also compiles and commits in
one request. Neither entrance consumes a reviewed saved extraction plan. A
snapshot-bound planning manifest is therefore a new contract, not a prettier
preview.

## Option Portfolio

| Option | Projected radius | Value | Decision |
|---|---:|---|---|
| Thin MCP projection of `extract/compile-plan` | 120–220 production LOC; 160–240 test LOC; 5–7 files | Fast source-local preview | Useful experiment, but incomplete caller/declare/cycle proof. |
| Shared `compile-manifest` | 350–600 production LOC; 350–550 test/docs LOC; 8–12 files over three ratchets | Guard-ready read evidence and lasting CLI/MCP parity | **Chosen destination.** |
| Extend retained `prepare-change` into extraction planning | 500–900 production LOC | Semantic callers and later continuation | Defer; couples fast path to cclsp stalls and blurs authority. |
| Shell from MCP to CLI | 80–150 production LOC | Fast prototype | Reject; pays process startup and duplicates policy. |

## Three Green Ratchets

1. **Structural manifest.** Compose dependency trees, suggested closure,
   `extract/compile-plan`, and `compile-candidates`. Project the same canonical
   evidence through one read-only MCP operation and the CLI preview. Return no
   write request, next call, or receipt.
2. **Snapshot-native safety.** Extract declare decision logic into a function
   over supplied outline, dependency, topology, and forward-reference evidence.
   Project form-cycle and namespace-cycle gates separately.
3. **Semantic caller enrichment.** Move normalized semantic-bundle construction
   out of the MCP adapter. Union exact semantic references with quoted-Var
   evidence. Keep `authority` and caller-proof level explicit.

The public manifest should name destination, requested roots, dependency and
closure evidence, reviewed moved forms, separately declared deletions, exact
ranges and hashes, internal and external callers, source require/refer changes,
target require proof, declare actions, form and namespace cycle evidence,
workspace inventory, and pending verification gates. It must state
`selection_authority=false`.

## First Benchmark

Use `views.format` first. It has 15 forms and broad caller geometry, including
41 resolved call sites for `not-blank`, but simple behavior and no long
forward-reference hazard. This isolates caller and require evidence.

Use `views.organizer-layout` second. Its 12 forms include `time-travel-bar` and
remove a 1,187-line forward-reference gap. That is the declare/cycle stress
stratum, not the first compiler test.

The historical route needs approximately `2R + 2` planning calls for `R` public
roots: `ls-deps` and `ls-extract` per root, one preview, and caller resolution.
`fix-declares` adds one more call.

```text
one root:     4–5 calls  → 1 manifest call   projected reduction 75–80%
three roots:  8–9 calls  → 1 manifest call   projected reduction 87.5–88.9%
```

These are route-geometry projections, not measured end-to-end time. The first
implementation ratchet must freeze the historical `format` cohort and measure
complete planning wall time, calls, source bytes, correctness, and authority.

## Safety Boundary

- Suggested dependency closure is evidence, not architectural selection.
- Deleted forms remain a separate reviewed change set.
- Structural caller absence is non-authoritative.
- Form cycles and namespace cycles are different proofs.
- A read manifest grants no write authority.
- CLI and MCP share canonical evidence, not transport timing or presentation.
- Shared runtime `:7888` is not changed during the experiment.

## Independent Convergence and the Next Bottlenecks

SURGEON1 independently implemented the first structural-manifest ratchet at
commit `55f70ea`. Its live proof reduced planning to two calls: the manifest
compiled in 421.61 ms, and the guarded apply completed in 12.57 s. Formatting
startup consumed 12.06 s of that apply wall time. The shared runtime was not
restarted.

An isolated counterfactual compiler at commit `6800670` passed 614 tests and
5,323 assertions, but duplicated the converged implementation. Reject it as
production code. Retain these independent test-oracle findings:

1. Refuse duplicate selected top-level owners. A plan that matches both does
   not prove a unique extraction subject.
2. Refuse selected dependency cycles. A topological filter must not silently
   omit a selected cycle member.
3. Report requested roots separately from reviewed moves and suggested closure.
4. Report future-source and target parse hashes.
5. Name proof gaps for semantic callers and unobserved target absence.

The convergence exposes two independent performance options.

### Candidate precision

A generic moved owner produced 29 structural caller candidates for one true
caller; a unique owner produced one candidate. The next precision seam is one
batched semantic query for all reviewed moved Vars. Group only resolved
references by exact enclosing owner and source anchor, then union exact
quoted-Var evidence. Keep structural text candidates as discovery evidence,
never selection authority. Treat zero callers as authoritative only when the
result names provider and index coverage.

```text
current:  1 true caller + 28 review candidates  -> 29 items to decide
target:   1 resolved caller + structural audit  ->  1 authoritative decision
```

Measure candidate precision, recall against the frozen cohort, complete task
wall time, provider warmup, and fallback route turns. A 29-to-1 candidate
reduction is a benchmark target from one observed case, not a general forecast.

### Formatter startup

A local copied-file probe separated process startup from formatting work:

```text
npx --no-install process wall       0.81–0.91 s
formatter-reported work             about 0.03 s
already-resolved Node CLI wall      about 0.12 s
SURGEON1 guarded apply              12.57 s
SURGEON1 formatter startup          12.06 s
```

The resolved Node path used a different cached package version, so it is
evidence about startup cost, not a safe implementation. Do not hard-code an npm
cache path. First instrument package resolution/process load, formatter-internal
work, file count, and bytes on the frozen cohort. Then compare a repo-pinned
binary with a persistent worker that loads the package once and accepts source
strings. The package exposes a `format(string)` function, which makes that
experiment possible without weakening the staged-write boundary.

These options compound without coupling:

```text
one manifest  x  precise caller proof  x  warm formatter
fewer turns      less review entropy      lower apply latency
```

## Tabletop: Measured Baseline and Projected Win

The baseline separates measured tool wall from unmeasured agent review time:

```text
MEASURED DIRECT TOOL WALL
0.00 s  manifest 0.42 s                 apply 12.57 s             12.99 s
  |----------|---------------- formatter 12.06 s --------------------|
             |-------------------------------- structural 0.51 s ----|

UNMEASURED REVIEW WORK
             1 true caller + 28 false-positive decisions
```

Let `D` be the time to inspect and decide one caller candidate, `S` be one
batched semantic-query wall time, and `A` be all other task wall time.

```text
current
A -- manifest 0.42 -- review 29D -- apply 12.57 ---------------- done

semantic precision only
A -- manifest 0.42 -- semantic S -- review D -- apply 12.57 ----- done
saving = 28D - S

pinned formatter only (projection)
A -- manifest 0.42 -- review 29D -- apply about 0.63 ------------- done
saving about 11.94 s

compound (projection)
A -- manifest 0.42 -- semantic S -- review D -- apply about 0.63  done
saving about 11.94 s + 28D - S
```

The projected direct tool wall with a pinned formatter entrance is about
1.05 s, versus the measured 12.99 s, or approximately 12.4 times faster. This
is not a complete-turn forecast because `A`, `D`, and semantic-query latency on
the frozen extraction cohort have not yet been measured.

Historical semantic measurements show both upside and variance: 3.029 s cold
and 0.006 s hot in one cohort, versus a 25.291 s median and 45% timeout rate in
an older degraded cohort. The semantic experiment continues only with 100%
caller recall, exact enclosing-owner/source-anchor attribution, at least 80%
fewer review items, no additional agent turn, and no timeout in the benchmark
cohort. A zero-caller result remains non-authoritative without explicit complete
provider coverage.

The pinned formatter entrance continues only if it resolves a repository-
declared exact package and integrity, is byte-identical across the frozen
Clojure corpus, uses no mutable cache path or network during apply, keeps apply
p50 at or below 1.5 s and p95 at or below 2 s, and still fails before source
publication. Test a persistent worker only if it is at least twice as fast as
that safe pinned entrance and passes crash, restart, version, concurrency, and
1,000-request memory-soak gates.
