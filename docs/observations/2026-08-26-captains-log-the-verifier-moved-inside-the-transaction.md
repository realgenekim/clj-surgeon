# Captain's Log: The Verifier Moved Inside the Transaction

Date: 2026-08-26 PDT

## Result

The isolated verifier-fusion option is product-complete and green at commit
`01291b5b8388c0d0a80eec41a3b3541692325bbf`. It is not installed, published,
or loaded into shared `:7888`.

`apply_clojure_changes` can now select one project-owned `"exact"` profile. The
kernel freezes that closed profile before mutation, writes and reads back the
candidate transaction, executes the declared argv without rewriting it, and
returns terminal evidence in the same tool result. Exit zero retains the
candidate and undo receipt. Ordinary nonzero, timeout, launch failure, and
crash-or-signal-style exit all use the existing receipt-backed rollback.

```text
BEFORE

apply -> model reads receipt -> exact verifier call -> model reads verifier

AFTER

apply
  +-- freeze project exact profile
  +-- commit + read back candidate
  +-- run exact argv
  `-- retain on exit 0; otherwise undo atomically
```

## Earned safety contract

- Only the project-owned conventional `"exact"` profile is authoritative.
- The profile has one argv, `:acceptance :exact-exit`, and an explicit timeout
  from 1 through 120000 milliseconds.
- Requests cannot supply commands, environment values, or timeouts.
- `{files}`, hot verification, cold verification, shells inserted by Surgeon,
  clj-kondo baselines, cache flags, output flags, and fail-level rewriting are
  absent from this route.
- Terminal evidence includes profile name, stable normalized profile SHA-256,
  acceptance policy, canonical cwd, resolved argv, exit, elapsed time, complete
  captured-output byte count and SHA-256, and visible-output truncation state.
- Output is captured on disk, hashed and counted incrementally, and retained in
  memory only as a bounded prefix. Passing warning text is omitted from model
  context. Failure diagnostics are bounded again at the public contract.
- Exit 137 is called `crash-or-signal-style-exit`; Java exit status does not
  prove `SIGKILL`.
- No non-pass recommends a blind retry.

## Evidence

| Gate | Result |
|---|---:|
| Intent audit | `{:ok true :violations []}` |
| Core suite | 614 tests, 5,279 assertions, 0 failures |
| MCP suite | 239 tests, 2,009 assertions, 0 failures |
| Ancillary full gate | smoke, heap, cclsp, skills, benchmark harnesses, evidence retention green |
| Real warning-bearing clj-kondo shadow | exit 0, 17 warnings, 1,407 captured bytes, 356.380 ms |
| Real missing-target shadow | exit 3, ordinary deterministic failure, 1,482 captured bytes, 338.854 ms |
| Staged-byte witness | verifier passed only while the created destination existed |
| Ordinary failure witness | original bytes restored, created target removed, failed receipt removed |
| Launch-failure witness | `verification-unverified`, complete rollback, no blind-retry remedy |

The external warning-bearing command and the fused route resolved the same
`/opt/homebrew/bin/clj-kondo`, preserved the same remaining argv and canonical
cwd, accepted the same 17 warnings, emitted 1,407 bytes, and exited zero. Their
output hashes differ because clj-kondo prints a nondeterministic timing footer.
The product therefore publishes the exact hash of each invocation but does not
claim impossible byte identity between separate runs.

## Performance status

The verifier was not the bottleneck. The real fused command took 356 ms. The
frozen E1 phase clock measured 40.028 seconds complete wall, including:

| Deleted boundary | Time |
|---|---:|
| apply completion to model message | 4.270 s |
| model message to verifier call | 2.098 s |
| **Conservative removable interval** | **6.368 s** |

The projected fused wall is 33.660 seconds, 15.9% faster than the canary. This
projection earns the paired complete-wall experiment but is not yet a measured
end-to-end gain. The next experiment must pin task, decision, Sol/high, scorer,
and exact argv, then compare the old two-action route with the fused one-action
route counterbalanced.

## Receipts

- Approved design: `47630404a261dbcbffcc3d3d8d82225241afaf8c`
- Approved amendments: `10d90d2bf034bfc1ead8bb4f5511a0974c3da2ac`
- Red witnesses: `cded7cf815f98832c70f2df1e03ee0172bad1d67`
- Green implementation: `01291b5b8388c0d0a80eec41a3b3541692325bbf`
- Raw shadow evidence: `/tmp/clj-surgeon-exact-verifier-shadow-20260827`

Decision: send the isolated green candidate to SURGEON1 for review. Do not
install, hot reload, or publish without a separately approved exact hash and a
measured complete-wall cohort.
