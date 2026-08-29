# Injective compact-location Anvil protocol

**Status:** ready for an exact candidate commit; no model arm launched

**Control:** `24056d28fc42f071fb8948bc339a03e716eac4ef`

**Question:** does compact-only, source-proved location normalization convert
the real model spellings that currently refuse into exact one-shot
`edit_clojure` transactions, while reducing complete verified task time?

This is not another owner-table experiment. The owner-aware table was rejected.
The retained calls are valuable because all eight expressed the correct
51-edit decision and failed only at the compact location boundary.

## Frozen workload and authority

The workload is `submission-row-extraction-cleanup`: 51 concrete matches across
nine files. Meaning preservation is the primary correctness law. The capsule's
exact future hashes remain the strongest available secondary oracle.

| Artifact | SHA-256 |
|---|---|
| task | `789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1` |
| capsule | `7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9` |
| nine-file before manifest | `312f08503c67afa5c6caaf11cd8081ffff494045877f9015ded37703abfd54ee` |
| nine-file after manifest | `5e28b1a2a35fa6c20ba71c774096a38e0371a56bfaec6d783dd651b99fceb57b` |
| namespace replay source | `75a3c0f45ca38759b331dd316ce558ab49e61f91800db3c26cc261353cac28ad` |
| namespace replay tests | `dc7e0d2314289a3484e5cb3ee4348e056a04939d84870d0600af7e4da6987fa1` |
| namespace replay receipt | `6f6b16f316ef0ecac821329febd317695e9e3d6239a3e7c0b1f257ccfbca4aa7` |
| retained eight-capture manifest | `bf94e062f8e01e0dd986dccd69218e6db65720f0b8fd32931d64aa63c7807ee4` |

The retained capture root is currently
`/tmp/clj-surgeon-namespace-replay.1Uggqs`. Its individual hashes are recorded
in `dev/experiments/namespace_tolerance_replay_receipt.edn`. Copying this root
to Anvil is optional; it belongs to the no-model admission gate, not the fresh
model cohort.

## Arms

- **A — strict control:** exact commit `24056d2`; current compact location
  validation.
- **B — injective candidate:** exact candidate commit supplied by SURGEON1;
  same task, model, prompt, harness, scorer, tool name, and one-tool profile.

The treatment includes the candidate's required public schema/description
change and its source-proved normalizer. It does not include prompt hints,
skills, source inspection, a new notation, or owner similarity.

## No-model admission gate

Before any Anvil model call:

1. Candidate is a descendant of `24056d2`.
2. `bench/` and the frozen fixture are byte-identical between A and B.
3. Candidate focused tests and the complete retained eight-call replay pass.
4. Every retained call compiles to 51 matches, nine changed files, and the
   capsule future hashes.
5. All Law A/B/C falsifiers refuse before write.
6. Generic direct `changes`, CLI selectors, EDN root edits, malformed location
   objects, and ambiguous source evidence remain unchanged or refuse.
7. The MCP `:edit` profile exposes exactly one tool named `edit_clojure` in
   both arms. Retain each exact Codex `mcpServerStatus/list` projection; do not
   use the unrelated app/plugin tool cache as evidence.

Candidate admission commands, after SURGEON1 supplies `CANDIDATE`:

```bash
CONTROL=24056d28fc42f071fb8948bc339a03e716eac4ef
CANDIDATE=<exact-commit>

git merge-base --is-ancestor "$CONTROL" "$CANDIDATE"
git diff --quiet "$CONTROL" "$CANDIDATE" -- bench
git diff --quiet "$CONTROL" "$CANDIDATE" -- \
  bench/fixtures/edit_portfolio/submission-row-extraction-cleanup

bash bench/run_owner_aware_call_construction_screen.sh --self-test
bb -cp src:test:dev/experiments \
  dev/experiments/namespace_tolerance_replay_test.clj
```

The product candidate must additionally run its new focused contract and
transaction witnesses. The experiment replay is an oracle; it is not allowed
to substitute for product tests.

## Fresh cohort

Start with the smallest counterbalanced serial pilot:

```text
A B B A
```

This is two fresh runs per arm. Use one Anvil Unix seat to avoid a seat/account
confound. Use `gpt-5.6-sol high`, a fresh `CODEX_HOME` per run, one exact auth
file, no installed Surgeon skill, ignored repository rules, and MCP tool profile
`:edit`. Runs are serial (`BENCH_PARALLELISM=1`).

The prompt suffix is identical in both arms and deliberately does not teach a
location spelling:

```text
Use the single available Clojure mutation tool for the complete supplied
decision. Do not inspect source or use shell or native file tools. If the tool
safely refuses before write, use only its exact evidence for at most one
corrected call. Treat verification_complete=true as terminal mutation proof.
```

Run the existing portfolio harness from the checkout for the selected arm.
This detail is essential: `run_clean_codex.sh` launches the MCP server from its
own `repo_root`, so the current checkout, not merely `BENCH_POST_COMMIT`, owns
the live product bytes.

```bash
CONTROL=24056d28fc42f071fb8948bc339a03e716eac4ef
CANDIDATE=<exact-commit>
ROOT=/srv/fleet/dev-a/clj-surgeon-location-cohort
OUT=/srv/fleet/dev-a/clj-surgeon-location-results/<timestamp>
ORDER='A B B A'

for ARM in $ORDER; do
  case "$ARM" in
    A) CHECKOUT="$ROOT/control"; REF="$CONTROL" ;;
    B) CHECKOUT="$ROOT/candidate"; REF="$CANDIDATE" ;;
  esac
  test "$(git -C "$CHECKOUT" rev-parse HEAD)" = "$REF"
  RUN=$(printf '%02d-%s' "$((++N))" "$ARM")
  (
    cd "$CHECKOUT"
    BENCH_PRE_COMMIT="$CONTROL" \
    BENCH_POST_COMMIT="$REF" \
    BENCH_RUN_MATRIX='mcp:no-skill' \
    BENCH_TASKS='submission-row-extraction-cleanup' \
    BENCH_INCLUDE_COMPACT=false \
    BENCH_REPLICATES=1 \
    BENCH_PARALLELISM=1 \
    BENCH_RETENTION=local \
    BENCH_RESULT_DIR="$OUT/$RUN" \
    BENCH_MCP_TOOL_PROFILE=edit \
    BENCH_MCP_JAVA_OPTS='-J-Xms64m -J-Xmx512m' \
    BENCH_SANDBOX_MODE=workspace-write \
    BENCH_MODEL=gpt-5.6-sol \
    BENCH_REASONING=high \
    BENCH_PROMPT_SUFFIX='Use the single available Clojure mutation tool for the complete supplied decision. Do not inspect source or use shell or native file tools. If the tool safely refuses before write, use only its exact evidence for at most one corrected call. Treat verification_complete=true as terminal mutation proof.' \
    make benchmark-edit-portfolio
  )
done
```

The controller must initialize `N=0`; the snippet intentionally keeps one
writer and one measured run per result directory. Do not parallelize the four
model calls.

If the pilot passes, append the second counterbalanced block:

```text
B A A B
```

That produces the frozen eight-run `ABBA/BAAB` release cohort with four runs
per arm.

## Pilot gates

The candidate advances from N=4 to N=8 only if:

1. candidate is 2/2 meaning-preserving and source-set exact;
2. candidate is 2/2 exact to all nine capsule future hashes;
3. both candidate runs succeed on the first MCP call, with zero refusal,
   recovery, shell, file-change, or post-decision read actions;
4. each candidate receipt reports 51 edits, nine files,
   `verification_complete=true`, and `next_action=none`;
5. every normalization names its exact law and bounded frozen-source evidence;
6. no control or candidate run mutates after a refusal; and
7. tool registry, task, fixture, model, reasoning, and harness hashes match the
   frozen configuration.

Control success is not a safety gate for B. If a control times out or stops
after refusal, report it as right-censored; do not manufacture a speed ratio.

## Release-cohort gates

After `ABBA/BAAB`, candidate earns integration evidence only if:

- candidate is 4/4 correct and first-call exact;
- candidate has zero unsafe normalization and zero failed mutations;
- all candidate future hashes are identical to the capsule;
- the control is reported honestly, including every refusal and retry;
- when at least three control runs complete correctly, candidate median
  complete wall is at least 15 percent lower; otherwise report completion
  probability and right-censored wall without a multiple;
- candidate median prompt-to-first-call time is retained but is not a gate,
  because location normalization occurs after call emission; and
- the primary causal interval is refusal/recovery removed between the first
  call and terminal verified success.

Retain `events.jsonl`, observer event clocks, phase timing, MCP telemetry,
registry receipts, exact call arguments, start/final manifests, semantic score,
target diff, server stdout/stderr, and a SHA-256 manifest of the complete raw
result tree.

## Harness blockers and operational readiness

No product blocker is known. Benchmark-only commit `187094f` fixes the one
admission blocker found during protocol design: canonical MCP runs now retain
the Codex client registry and refuse unless its tool names equal the exact
configured tool profile. Its harness SHA-256 is
`fa628f13280dd6b19fed735798c5f2b5c65c504246ddbfa35cd68d3f5c20b605`.
The harness self-test is green.

Run both arms with that identical harness change. The cleanest arrangement is
to cherry-pick `187094f` onto a control worktree at `24056d2` and separately
onto the candidate worktree, producing two derived run commits. Before model
launch, prove that each derived commit differs from its product commit only in
`bench/run_clean_codex.sh` and this protocol document, and prove that the two
derived harness files have the same SHA-256 above. Record product and derived
run commits separately.

Each arm must still execute from its own derived checkout, as shown above.
Running both arms from one checkout while changing only `BENCH_POST_COMMIT` is
invalid because the live MCP server starts from the harness checkout.

Current Anvil catalog (2026-08-28 Pacific) shows `dev-a`, `dev-b`, and `dev-c`
on `gpt-5.6-sol high`. Their pane IDs are ephemeral and must be read again.
Several have standing historical composer-refusal alarms. Before dispatch,
use `agent-bridge list --provider anvil`, select one exact Sol/high seat, read
it, and resolve or avoid any standing alarm. Never infer a pane ID from the
window name and never downgrade the model while waiting.

Do not launch the cohort until SURGEON1 supplies the candidate commit and the
no-model admission gate is green.
