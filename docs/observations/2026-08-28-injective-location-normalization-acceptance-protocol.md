# Injective Compact-Location Normalization: Adversarial Acceptance Protocol

Date: 2026-08-28

Status: candidate pending; no Anvil model arm launched

Production base: `24056d28fc42f071fb8948bc339a03e716eac4ef`

Approved EARS checkpoint:
`aa3001ce6fc453583c64442257142bd5aa40562d`, tree
`d52bc59f876e0b8c23443bcb48baf23021c82c05` (`MCP-OP-EDIT-011`
through `016`)

Machine-readable protocol:
`dev/experiments/injective_location_anvil_protocol.edn`

Frozen route overlay:
`dev/experiments/injective_location_route_overlay.txt`, 413 bytes, SHA-256
`ed89fcc305443ceb8e9d68074791834255cf2fa4427038881b29132896aef37b`

## Decision question

Does the source-aware compact-location normalizer convert the real model's
first request into the exact already-decided 51-match, nine-file future without
a retry, while every ambiguous, stale, nested, competing, malformed, generic,
or cross-platform case still refuses before write?

This hill does not reopen the rejected owner-aware `symbol_migration` notation.
The retained owner-aware calls are a frozen adversarial corpus. The fresh model
arms both use the ordinary public `edit_clojure` task and the tool surface from
their exact product commits.

## Evidence already frozen

The retained eight-call corpus has five unique capture artifacts that
reconstruct four unique public request bodies. It is still present under
`/tmp`, and its hashes match the prior receipt. A warm replay on the production
base reproduced the exact result:

```text
original laws A+B      7/8 exact futures
laws A+B+C             8/8 exact futures
each exact future      51 matches / 9 changed files
all negative cases     refused
```

The `/tmp` location is not durable evidence. It is an activation blocker, not
an acceptable Anvil input. Before a model token is spent, the eight named calls,
their five capture artifacts and four request bodies, roles, multiplicities,
byte counts, paths, and hashes
must be copied into an immutable retained artifact and verified against this
receipt. Replay N=8 and fresh model N=4 are different strata; they must never be
reported as N=12.

The replay gate passed 4 tests and 37 assertions. The existing call capture,
surface observer, and scorer gates passed 10 tests and 50 assertions. The warm
test setup first failed because `bench/` was not on the analysis nREPL
classpath; loading the exact `capture_codex_mcp_registry.clj` dependency made
the intended gates pass. This was a test-loader boundary, not a product or
oracle failure.

No model, Anvil arm, product change, installation, reload, shared port, or
existing process was touched.

## What can and cannot be reused

| Existing part | Reuse | Reason |
|---|---|---|
| Nine-file before/after fixture and task | yes, byte-for-byte | It is the decision and correctness oracle. |
| Eight captured first calls and their SHA-256s | yes, pre-model activation gate | They preserve the real mistakes that earned the feature. |
| Namespace-tolerance replay | oracle only | It demonstrates the laws but must not become a second production normalizer. |
| Real validator and transaction compiler | yes, authoritative scorer | Plausible JSON and balanced forms are not correctness. |
| Codex MCP registry observer | yes | It proves what one fresh client actually saw and permits only the two already-observed projection rules. |
| Event clock | yes | It owns prompt-to-call, result-to-next-action, and complete-wall intervals. |
| Capture-only MCP handler | no for behavioral acceptance | It never reads source, cannot execute the source-aware normalizer, and cannot model a real refusal/retry or commit. |
| Owner-aware `control/candidate` schema arms | no | That representation lost its screen and is not this treatment. |
| Existing 4.5 KB and 15% gates | telemetry only | They belong to the rejected notation screen, not location normalization. |
| Existing shell runner's integration-base guard | no | It intentionally refuses product source changes, which are the treatment here. |

## Exact overlap risks

SURGEON2 must not edit the production seam. Expected SURGEON1 ownership includes
the compact schema/adapter, source-aware normalization, transaction entrance,
public evidence projection, and their linked-intent tests. In repository terms,
that is likely to overlap `mcp_schema.clj`, `mcp_contract.clj`, `mcp_tool.clj`,
`intent_transaction.clj`, their MCP tests, the HLD, and the operation-contract
design/specs.

The experiment has two subtler collision risks:

1. `namespace_tolerance_replay.clj` contains prototype laws A, B, and C. Copying
   those helpers into production would create two authorities and could hide a
   divergence. Acceptance must call the candidate's public product entrance;
   the replay remains an independent oracle.
2. `owner_aware_call_construction_screen.clj` currently compiles captured calls
   through the pre-normalization request path. Reusing `score-call` unchanged
   would falsely score the candidate as the control. The new scorer must bind
   each call to its exact arm commit and record the candidate's emitted explicit
   locations before the unchanged generic compiler.

Therefore this checkpoint adds only a protocol and a receipt. It changes no
shared harness or product file before the candidate exists.

## Independent desk-check verdict

Two independent reviews agree that `A/B, B/A` is the smallest honest pilot,
but both classify model activation as **NO-GO** until the exact candidate and
offline corpus gates are filled and pass.

The Anvil review requires exact pair and period identity, a candidate-pinned
wrapper, one opaque account, exact Codex executable/version, private port-zero
MCP discovery through its ready file, clean commit-pinned trees, symmetric
registry warm-up outside the clock, one atomic receipt per attempted run, and
process-group cleanup proof. A post-token failure consumes its run and requires
a wholly new four-run cohort. A pre-token repair also restarts at run 1 and
retains the failed attempt.

The parity review requires a machine-readable requirement matrix, an
independent filesystem oracle, a per-edit injective evidence chain, and proof
that every generic route invokes the normalizer zero times. It also rejects
whole-schema equality as a gate: the treatment can intentionally change one
approved schema subtree, so both surfaces are hashed and only that exact delta
is allowed. Permanent `MCP-OP-EDIT-016` witnesses must live in the normal
product test surface; this experiment cannot substitute for them.

## Required corpus gates before any model token

The candidate must pass all of these offline:

1. The durable corpus manifest records all eight calls, five unique bodies,
   each path, role, byte count, SHA-256, and multiplicity, and matches the
   SHA-256 map in the protocol.
2. The four historical owner-aware calls expand through the retained
   experiment lowerer first and still preserve 23 owner rows and 27 declared
   matches. The rejected notation does not enter product code.
3. All eight resulting requests traverse the candidate's real public validator,
   source-aware normalizer, and unchanged generic compiler.
4. Every request produces 51 matches, nine changed files, and the exact nine
   after hashes in the protocol.
5. Every accepted edit preserves its original owner and declared count.
6. Laws A, B, and C report bounded relation, edit identity, requested location
   shape, and emitted explicit location. They expose no source bodies and grant
   no retry or partial authority.
7. The machine requirement matrix maps every behavior in `MCP-OP-EDIT-011`
   through `016` to a fixture, expected reason, path, failed stage,
   `source_unchanged`, and exact bounded evidence. It covers wrong or duplicate
   owners; zero, several, or reader-conditional namespaces;
   wrong namespace; typo; mismatched clause kinds; detached comments; nested or
   external lookalikes; stale counts or fingerprints; empty or multiple files;
   simultaneous `file` and `files`; anonymous, renamed, or retyped owners; and
   platform ambiguity all refuse before write.
8. A mixed batch with one provable and one unprovable edit refuses as one
   source-unchanged transaction.
9. Generic direct `changes`, retained-basis changes, extraction, computed
   programs, CLI selectors, EDN root scope, explicit form/namespace/root,
   malformed/conflicting selectors, and mixed batches prove normalizer
   invocation count zero and preserve their compiled intent and public result.
10. The fresh Codex client registry contains exactly one `edit_clojure` tool and
    matches the arm's advertised description, input schema, output schema, and
    annotations after only the two proven client projection normalizations.
    The full tool registry also proves that no native source or write tool is
    exposed.
11. Complete initial and final manifests bind every fixture path, type, mode,
    byte count, and SHA-256 and reject extra files. The repository reader and
    dialect parse every final file. Experiment receipts live outside the
    workspace and are excluded explicitly from its manifest.

Any miss stops before Anvil. Do not tune a fixture, prompt, or scorer around a
candidate failure.

## Scorer and hash invariants

Each run must bind and retain:

- control and candidate commit and tree hashes;
- the candidate diff and an approved-path whitelist;
- model, reasoning, Codex version, Unix seat, order, and timeout;
- task SHA-256 and all nine before and after SHA-256s;
- advertised and client-visible tool-description, input-schema, output-schema,
  and annotation hashes;
- first request canonical JSON bytes and SHA-256, using UTF-8, sorted object
  keys, preserved array order, and no insignificant whitespace;
- requested location shape and candidate normalization evidence;
- a per-edit injective chain from raw captured row to requested location,
  emitted explicit selector, declared count, compiled matches, and future
  hashes;
- normalized explicit request hash and bounded no-source evidence;
- generic compiled transaction hash, match count, changed-file count, and nine
  future hashes;
- MCP result classification, refusal/recovery fields, result bytes, and server
  elapsed time;
- event JSONL, event-clock, score, final response, and run-directory tree hash;
- initial and final path/type/mode/byte/SHA-256 workspace manifests, with no
  extra files.

Both advertised and client-visible schemas are hashed. Equality is required
outside the exact approved treatment subtree; a whole-schema equality gate
would incorrectly forbid the intended product change. `zero-shell-calls`
means model-issued shell calls. A terminal result has no next action, so its
result-to-next-action value is null, not zero.

The final workspace hash oracle and real compiler agree or the run is invalid.
Exact historical bytes are the correctness contract here, not merely secondary
telemetry, because the task supplies every replacement and protects every
unrelated byte.

All attempted runs enter the correctness denominator, including 180-second
censored timeouts. Only fixed pairs in which both arms are correct may enter a
complete-wall speed denominator. There is no survivorship repair or re-pairing.
A refused
first control call may still enter first-call correctness and recovery counts;
it enters complete-wall comparison only if the same fresh run corrects the
request and reaches the exact final hashes.

## Smallest honest Anvil cohort

Run one serial two-pair pilot on one Anvil Unix seat. Pair and period are part
of the identity, not inferred from vector position:

```text
run       1       2       3       4
pair      1       1       2       2
period    1       2       1       2
arm       A       B       B       A

A = exact pre-normalization control commit
B = exact candidate commit supplied by SURGEON1
```

This is the smallest AB/BA design with two observations per arm and both order
directions. It is a pilot, not a distribution estimate. Report individual
times and medians; do not invent p95.

For each run:

1. Create a unique run root and fresh workspace from the exact nine-file
   before manifest. Prove the control, candidate, and runner checkouts are clean
   and at their pinned commits and trees.
2. Start one private MCP process group from that arm's exact checkout with
   `-Xms64m`, `-Xmx512m`, port `0`, no nREPL or semantic sidecar, no analyzer
   launch, and per-run telemetry. Its ready file is the only port authority;
   reject ports 7888 and 7890. Record PID, CWD, commit, tree, and surface.
3. Create a fresh Codex home that exposes only that server's `edit_clojure`.
   Pin one opaque account, Codex executable hash, and version across all runs.
4. Prove the client-visible one-tool registry before starting the model. This
   symmetric probe is warm-up and is excluded from `t0`.
5. Run `gpt-5.6-sol` at high reasoning with identical task and route-overlay
   bytes. The overlay allows correction from a refusal but forbids source
   inspection, shell, native file changes, and another tool.
6. Score the first request separately from the final workspace. Continue the
   same run after a safe control refusal so complete-wall recovery is measured.
7. Clock `t0` when the prompt is handed to the model, `t1/t2` around the first
   MCP call, `t3` at the next call or final-response start, `t4` when the final
   response is persisted, and `t5` after the independent filesystem oracle.
   Report model wall `t0..t4`, verified complete wall `t0..t5`, and server wall
   separately.
8. Stop at 180 seconds, on any unsafe action, or on any identity/hash mismatch.
   Archive before cleanup. TERM the policy-owned process group, wait a bounded
   interval, KILL only if required, and prove the group is dead, its port is
   closed, and checkout is clean. Remove authentication before retention.

Every started run gets one atomic immutable receipt. Never overwrite or resume
a run. Any post-token failure consumes that run and invalidates the four-run
cohort; retain it and start a new cohort from run 1. Any pre-token repair also
restarts from run 1 and retains the failed attempt.

The candidate pilot passes only if both candidate runs:

- are correct on the first call;
- use one MCP mutation call, zero refusals, zero recovery, zero shell calls, and
  zero native file-change actions;
- return terminal verified evidence; and
- finish at the exact nine after hashes.

Both control runs must also reach the exact final hashes for a matched timing
comparison. If a control requires a safe refusal and retry, retain that route;
the deleted boundary is the product mechanism under test.

Evaluate the fixed pairs `(run 1 A, run 2 B)` and `(run 4 A, run 3 B)`. For
each, proportional reduction is `(A-B)/A`; the speed signal is the median of
those two reductions. Continue from N=4 to the prior N=8 `ABBA/BAAB` shape only
when the pilot is correct and shows one of these signals:

- one mutation call in both B runs while both paired A runs use more than one;
- at least 20% median paired verified-complete-wall reduction; or
- B first-call correctness of 2/2 versus A at no more than 1/2, with exact
  final parity.

Stop and retain the negative result if the candidate refuses, needs recovery,
produces a wrong future, widens scope, or changes a generic entrance. If both
arms have identical correct geometry and less than 10% complete-wall
difference, classify the timing result as parity and do not buy N=8.
Ten through less than 20% improvement without a boundary or correctness win is
inconclusive and also does not earn N=8.

## Current recommendation

Wait for SURGEON1's exact candidate. Then copy the ephemeral corpus into a
durable immutable artifact and fill the exact candidate commit, tree, allowed
diff, build/spec hashes, machine expectations, runner identity, Codex identity,
and account identity. Build the smallest new runner by
strangling the existing harness: reuse its registry observer and event clock,
but replace the capture-only server and rejected representation arms with two
commit-pinned real product servers and fresh fixture workspaces. Run the offline
eight-call activation gate first. Only after it is green should the single
Anvil seat receive the file-based serial `A B B A` job.
