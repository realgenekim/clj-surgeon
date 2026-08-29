# Injective compact-location ABBA: pre-token stop

**Decision:** STOP; no model cohort ran and the candidate was not falsified.

**Date:** 2026-08-29 UTC

**Seat:** `dev-a` on `anvil-server`

The authorized `A B B A` controller reached the client-registry admission
boundary four times. Every arm failed before a Codex model turn because the
benchmark configured the canonical four-tool client catalog while its new
admission assertion required the one-tool `:edit` catalog. No prompt was sent,
no model tokens were consumed, no source mutation was attempted, and no MCP
operation ran.

This is a harness wiring defect, not a control-versus-candidate result.

## Frozen identities

| Item | Identity |
|---|---|
| control product | `24056d28fc42f071fb8948bc339a03e716eac4ef` |
| candidate product | `4904d4ea52c1e1330bc9f8a04c8a5e393af9a758` |
| control derived run ref | `2d71669626e9804e57a6fae5edd486a6c6fabde4` |
| candidate derived run ref | `b3f979c6a90adf587ae617c37dc0d32c18af3540` |
| shared harness | `fa628f13280dd6b19fed735798c5f2b5c65c504246ddbfa35cd68d3f5c20b605` |
| transport bundle | `03241555b357331d65bcf775b55ffd35d44e9cd44a7dee9e1dc8f709cf74b43b` |
| controller | `8b1c3997aa3149b481ef543147128a229642b90e545b4f96642ba5809de9ef46` |
| task | `789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1` |
| capsule | `7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9` |

Both derived refs differed from their product ref only in
`bench/run_clean_codex.sh` and the frozen protocol document. Their harness
files were byte-identical. Both harness self-tests passed locally before
transport. The on-box controller verified every identity above before it
started arm 1.

## Attempt ledger

| Attempt | Arm | UTC interval | Exit | Model call | Mutation | Result |
|---|---|---|---:|---|---|---|
| 01 | A control | 05:27:05–05:27:29 | 2 | none | none | registry admission refusal |
| 02 | B candidate | 05:27:29–05:27:51 | 2 | none | none | registry admission refusal |
| 03 | B candidate | 05:27:51–05:28:12 | 2 | none | none | registry admission refusal |
| 04 | A control | 05:28:12–05:28:33 | 2 | none | none | registry admission refusal |

The observable registry result was identical in all four attempts:

```text
expected=["edit_clojure"]
actual=["apply_clojure_changes","edit_clojure","inspect_clojure","transform_clojure"]
```

Each result directory contains only the MCP bootstrap, client-registry
projection, terminal failure receipt, and server-start telemetry. There is no
Codex model event stream, model usage row, edit receipt, or operation telemetry.
Therefore wall time, tool actions, refusals, and semantic correctness are
`not measured`, not zero-valued model results.

## Exact cause

`BENCH_MCP_TOOL_PROFILE=edit` does two things in the ratcheted harness:

1. it starts the MCP server with `:tool-profile :edit`;
2. it tells the admission assertion to expect `edit_clojure` only.

But the canonical configuration branch still calls
`bench/write_mcp_config.clj` without `--enabled-tools-edn`. That writer defaults
to four canonical enabled tools. Only the candidate-catalog branch currently
passes an explicit enabled-tool vector. The new fail-closed assertion correctly
caught the mismatch before a model call.

The earlier candidate-specific projection proof did not validate this harness
branch. It explicitly supplied the one-tool client filter, then proved that the
advertised schema survived SDK and Codex projection unchanged. That proved the
client can expose the intended surface; it did not prove that
`run_clean_codex.sh` selected that surface from `BENCH_MCP_TOOL_PROFILE=edit`.

## Required ratchet before another cohort

Make the canonical MCP config derive its `enabled_tools` vector from the same
closed profile relation used by the registry assertion. Add a token-free
boundary witness for both profiles:

| Profile | Configured client tools | Observed Codex tools |
|---|---|---|
| `full` | the canonical four | the same canonical four |
| `edit` | `edit_clojure` only | `edit_clojure` only |

The witness must run through the actual `run_clean_codex.sh` canonical branch,
not only the standalone projection verifier. After that witness is green, a
newly authorized `A B B A` block can be the first valid N=4 cohort. These four
pre-token refusals must remain in the record and must not be reported as model
attempts.

## Native comparison

No new comparison is valid. The retained matched-correctness native baseline
for this exact 51-edit, nine-file workload remains **269.173 seconds**. Since
neither A nor B reached a model turn, this receipt publishes no speed ratio and
no candidate correctness claim.

## Evidence

Raw archive:

`/Users/genekim/src.local/clj-surgeon-bench-archive/2026-08-29/clj-surgeon-location-abba-pretoken-stop-20260829T052614Z.tar.gz`

Archive SHA-256:

`9d24bfd6b8d9ac885c304950eef9085c076110ace7e1f78b49bee9b001938b63`

Embedded raw-manifest SHA-256:

`ca9c1a6ad94d129fd26a31b10d44259713802df5e484cf0413500b91e826e342`

The archive includes the exact input bundle, controller, admission receipt,
all four terminal receipts, client registry projections, MCP bootstrap
telemetry, stdout/stderr, and a verified SHA-256 manifest. The large derived
checkouts are excluded; their immutable commits and trees are recorded above.
