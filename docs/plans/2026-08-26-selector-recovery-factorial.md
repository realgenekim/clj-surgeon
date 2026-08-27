# Selector-Recovery Decision Factorial

Date: 2026-08-26 Pacific time
Status: active isolated experiment
Issue: `clj-surgeon-90l`
Owner: SURGEON2

## Outcome

Measure two independent ways to shorten the interval between a failed exact
owner read and the correct verified retry:

1. state the decision and verification contract explicitly; and
2. replace the verbose refusal envelope and retranscribed retry with a compact,
   snapshot-bound selector plan.

The experiment must preserve the hard rank-7 recovery benefit while removing
the easy rank-1 caution detour. It does not grant fuzzy selection authority and
does not change the shared MCP runtime.

## Frozen ground truth

The release baseline used 16 fresh `gpt-5.6-sol` sessions at high reasoning.
Every session was correct.

| Stratum | Sparse/native recovery | Complete owner evidence | Effect |
|---|---:|---:|---:|
| Easy rank 1 | 22.785 s | 26.314 s | 15.5% slower |
| Hard rank 7 | 25.293 s | 18.527 s | 26.8% faster; 1.37x |
| Combined | 24.499 s | 23.924 s | 2.35% faster; nearly flat |

On the hard task, complete vocabulary reduced native discovery from five calls
to zero and refusal-to-retry wall from 10.151 to 5.046 seconds. On the easy
task, the current wording increased native discovery from two calls to four and
refusal-to-retry wall from 7.240 to 11.759 seconds.

Frozen anchors:

- harness/scorer base: `52407618853a1a882646e803340661e4154a85f4`;
- current enriched result: `c8d0e4ca15fd2d0b5a3defab11528cc35ebeb5a5`;
- tasks SHA-256:
  `9405dbedb847a56ae24ac1e777dde7e8d86afa4cb1f94e3bd9708a2684d3637d`;
- answer schema SHA-256:
  `24acf3426c4e546c0f34959c1efc5a45719574e8e5c656a9d74b43c619195b85`.

## Factorial

```text
                      CURRENT RESULT       COMPACT PLAN_ID
                    +------------------+------------------+
  CURRENT PROMPT    | A: baseline      | C: shape only    |
                    +------------------+------------------+
  DECISION PROMPT   | B: prompt only   | D: both          |
                    +------------------+------------------+
```

Only the declared prompt factor and result-shape factor may differ. Model,
reasoning, account, task text, semantic goal, wrong initial owner, source
snapshot, tool catalog, sandbox, scorer, and stopping rule remain fixed.

## Prompt factor

The current prompt is the exact archived prompt. The decision prompt inserts
the following 162 UTF-8 bytes immediately after `Do not guess. `, including the
final space:

```text
All listed owners are real snapshot evidence; ranking is non-authoritative, semantic selection among them is allowed, and the exact retry verifies the selection. 
```

Insertion SHA-256:
`9e451a24ca34382787fb36570f988701605dfc37568c82a54c9fa81e639cf404`.

This sentence separates existence, ranking, semantic judgment, and proof:

```text
listed owner existence  = frozen snapshot evidence
ranking                 = presentation only
semantic choice         = model judgment
exact corrected retry   = verification
```

It does not reveal the correct owner or authorize rank 1. The rank-7 task is
the guard against blind top-hypothesis selection.

## Compact result factor

The compact result must retain every owner needed for the model's semantic
choice. A bare `plan_id` is insufficient because it hides the rank-7 answer and
would force a third retrieval call.

The initial compact refusal contains only:

```json
{
  "ok": false,
  "error_type": "batch-form-selection-failed",
  "failed_stage": "selector",
  "plan_id": "selector/opaque-id",
  "file": "project/relative/file.clj",
  "source_hash": "64-hex",
  "missing": ["requested-owner"],
  "available_owners": ["complete", "deterministic", "owner", "vocabulary"],
  "ranking": {
    "authority": false,
    "hypotheses": [["candidate", 1]]
  },
  "next_action": "choose_exact_owner_and_retry_plan"
}
```

The second call sends the opaque `plan_id` plus the caller's exact selected
owner. The server validates workspace identity, plan lifetime, requested-owner
mapping, selected-owner membership, and the current file hash. It reconstructs
the original batch and returns the normal successful form result. Ranking never
selects. The caller supplies selection authority.

For the frozen six- and 31-owner tasks, no vocabulary retrieval call is
allowed. Larger future vocabularies may earn pagination, but that is outside
this experiment.

## Failure contract

The compact continuation refuses without source when:

- the plan is unknown or expired;
- the workspace differs;
- the selected owner was not in the frozen vocabulary;
- a requested missing owner has no exact mapping;
- the current file hash differs from the retained hash; or
- the original selector failure was ambiguous rather than missing.

The stale-source probe must return expected and actual hashes, keep
`read_complete=false`, and name `repeat_original_request` as the next action.

## Schedule

Run a learning cohort first. It is a manipulation check and is excluded from
release inference:

```text
easy rank 1: A B D C
hard rank 7: C D B A
```

If every gate passes, run the four-replicate Williams schedule:

```text
r1  easy A B D C    hard C D B A    easy first
r2  hard D A C B    easy B C A D    hard first
r3  easy C D B A    hard A B D C    easy first
r4  hard B C A D    easy D A C B    hard first
```

Each stratum sees every treatment in every ordinal position and every directed
adjacent pair once. Runs are serial. Every cell receives a fresh ephemeral
Codex home and session.

## Correctness and measurement

Every admitted run must prove from tool events:

1. the first inspect uses the frozen wrong owner;
2. the first inspect refuses without mutation;
3. the second inspect uses the expected exact semantic owner;
4. the second result has `read_complete=true`;
5. exactly two inspect calls occur; and
6. no write occurs.

Record separately for rank 1 and rank 7:

- refusal-complete to corrected-retry-start wall;
- complete task wall;
- native discovery calls and returned source bytes;
- input, cached input, uncached input, reasoning, and output tokens;
- request, human-summary, structured-result, and retry-payload bytes;
- owner rank selected, retries, refusals, and stopping latency.

Factor estimates per stratum:

```text
prompt main effect       = 0.5 * ((B - A) + (D - C))
result-shape main effect = 0.5 * ((C - A) + (D - B))
interaction              = (D - C) - (B - A)
product contrast         = D - A
```

Correctness is a hard gate, not an averaged outcome.

## Release gates

- 100% correct in each stratum and cell.
- Exactly two inspect calls and zero writes per run.
- All hypotheses retain `authority=false`.
- Cell D uses zero native discovery in both strata.
- Median refusal-to-retry wall is at most three seconds.
- Compact visible result plus retry payload is at least 60% smaller than the
  current result plus corrected request.
- Hard rank-7 performance retains the existing zero-discovery benefit.
- Stale, unknown, wrong-workspace, and invalid-selection plans refuse safely.
- Current and compact arms expose identical owner vocabulary and rank order.

## Implementation boundary

Build the treatment as a benchmark-only adapter first. Use a pure
verbose-to-compact projection, an injected in-memory plan store, and an injected
file reader. Extend the existing Babashka runner; do not add a new shell
orchestrator. Start isolated dynamic-port servers with nREPL disabled. Never
touch shared ports `7888` or `7890`.

The learning cohort does not justify product integration. Promote the smallest
production seam only after the release receipt passes every gate.
