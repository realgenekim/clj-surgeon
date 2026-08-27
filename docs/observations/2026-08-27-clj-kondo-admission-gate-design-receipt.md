# Clj-kondo admission gate: the analyzer must own the lock

Date: 2026-08-27

Status: isolated design and fake-process experiment; no install, reload, shared
runtime change, real clj-kondo launch, or mutation of a pre-existing process.

Durable owner: `clj-surgeon-7qi`

Branch: `experiment/clj-kondo-admission-gate-design`

Base: `d3dfd60559980919e41815e4f23bbc9a9db1dd7f`

## Outcome

The smallest safe first ratchet is one machine-scoped admission wrapper that
acquires an advisory record lock and then replaces itself with the resolved
clj-kondo executable. Every Surgeon-owned clj-kondo entrance must use that
wrapper. The analyzer process then owns the lock for its complete lifetime.

An in-process Java `FileChannel` lock around `ProcessBuilder` is not sufficient
by itself. The experiment killed a fake Java supervisor. Its fake analyzer
survived, the JVM lock disappeared, and a second analyzer was admitted. That is
the exact overlap that the minimum law forbids.

A persistent local worker can provide fairness and richer admission policy, but
it does not remove the child-survives-parent hazard unless it also uses the
exec-wrapper protocol. An Anvil worker cannot preserve the exact local CWD,
uncommitted staged bytes, project configuration, and environment required by
interactive verification. Keep workers as a later batch option, not the first
correctness boundary.

The guarantee is deliberately bounded:

```text
GUARANTEED

Surgeon CLI/MCP/verification/benchmark paved entrances
                  |
                  v
       one machine lock + bounded wait
                  |
                  v
        exec exact clj-kondo binary
        lock remains held by analyzer

NOT GUARANTEED

arbitrary process -> /opt/homebrew/bin/clj-kondo
                  |
                  `-> bypasses the advisory gate
```

The direct absolute-path bypass is not a corner case. The current Codex PATH
resolves `clj-kondo` to `/opt/homebrew/bin/clj-kondo`, and `/opt/homebrew/bin`
precedes `~/bin`. An installed user wrapper alone does not capture arbitrary
shell calls on this box. Product claims must say “all Surgeon-owned and paved
entrances,” not “all possible exec calls.”

## Retained load evidence

The syntax-first Var-surface replay ran four candidate-bounded cold analyses:

| Case | Candidate files | Wall | Maximum RSS |
|---|---:|---:|---:|
| Tool Var A | 4 | 2.27s | 92.9MB |
| Tool Var B | 2 | 0.99s | 77.9MB |
| Application Var C | 4 | 10.13s | 192.8MB |
| Application Var D | 3 | 1.26s | 121.9MB |

The host load average rose from about 18 to 120 during that cold batch. The
analyzers had exited when inspected, and Spotlight metadata work was then the
dominant runnable activity. The retained evidence therefore proves dangerous
coincidence and resource amplification risk. It does not assign sole causality
to clj-kondo. No new real analyzer was launched for this receipt.

SURGEON1's flight recorder adds a sharper sequence: load 20.7 -> 84.5 -> 100.5
-> 118.5 immediately after two analyzer launches at 18:11--18:12, in an hour
that also recorded 416 `mdworker_shared` births. Serialization is earned even
though the host-pressure cause remains multi-factor.

## Entrance inventory

### Product entrances that must converge

| Entrance | Current launch seam | Required convergence |
|---|---|---|
| Forward-reference analysis | `forward_refs/run-kondo` calls `shell/sh "clj-kondo"` | Resolve the exact analyzer, then invoke the admission wrapper. |
| `:ls`, outline, and declare repair | `core/run-outline`, `core/run-declares`, and `fix_declares` call forward-reference analysis | Covered only after `forward_refs/run-kondo` converges. |
| Binding-aware rename | `binding_rename/analyze-source` calls `shell/sh "clj-kondo"`; `intent_transaction/*binding-analyzer*` owns the adapter | Invoke the same wrapper with stdin and preserve analysis output. |
| MCP exact verification | `mcp_change_buffer/run-exact-verification!` -> `run-process!` | Gate only when the compiled executable is clj-kondo; retain exact profile evidence. |
| MCP fast verification and diagnostic delta | `run-check!`, `run-diagnostic-check!`, and `run-verification!` -> `run-process!` | Same command-aware gate. Do not serialize formatter commands. |
| MCP cold verification | `mcp_cold_verify/run-job!` has a separate `ProcessBuilder` | Use the same admission wrapper and the same total deadline law. |
| MCP default profile | `mcp_http_server` declares `clj-kondo --lint {files}` | Configuration must resolve through the gated entrance. |
| Staged formatter | `mcp_formatter/format-candidates!` delegates to `run-process!` | No gate unless the configured command actually resolves to clj-kondo. |

`workspace_onboarding/run-command!` and the discovery subprocesses in `core.clj`
are generic process entrances, but the retained call graph does not make them
clj-kondo launchers. Do not broaden the first slice into a generic scheduler.

### Harness and test entrances

- `bench/run_clean_codex.sh` asks agents to run task-declared clj-kondo and has
  one direct verifier at line 1681. The benchmark workspace PATH must expose the
  same gate, or the harness must call it explicitly.
- `test/clj_surgeon/move_dependency_test.clj` directly calls clj-kondo. A
  permanent source audit must either route it or label it as an intentional
  bypass fixture.
- Profile tests contain absolute fake clj-kondo paths. They test profile
  compilation and must not accidentally become production bypass authority.

### Candidate-only Var analysis

No candidate-only analyzer adapter exists at this head. Commit `d3dfd60` adds
the pure syntax candidate/gap surface and a plan for a later bounded adapter.
That future adapter must enter through this gate before it can ship. It must not
create a fourth launch implementation.

## Option comparison

| Option | What it covers | Falsifier or cost | Decision for first slice |
|---|---|---|---|
| Java `FileChannel` in each Surgeon runner | MCP/CLI callers changed to use it; cross-process lock is available | Parent death can release the lock while its analyzer child survives; separate direct shell entrances still escape; same-JVM overlap also needs local coordination | Do not use as the sole gate. A Java caller may participate in the common record-lock protocol, but analyzer lifetime must own authority. |
| Python CLI wrapper using `fcntl.lockf`, then `execve` | CLI, MCP, cold jobs, tests, and benchmark paths that invoke it | Adds one Python startup; direct absolute Homebrew calls bypass it; receipts must name both gate and analyzer | Smallest earned ratchet. |
| Persistent local worker | Central FIFO, telemetry, and pressure policy | New daemon, lifecycle, crash recovery, protocol, and snapshot transport; still needs child lifetime correctness | Defer until contention/fairness evidence requires it. |
| Persistent Anvil worker | Serial batch analysis away from Skiff | Cannot truthfully verify local staged bytes and exact local environment; network adds failure states | Use only for explicit remote cohorts, never transparent local exact verification. |

The wrapper uses Python `fcntl.lockf`, not a hand-packed `fcntl` structure.
Python documents `LOCK_EX | LOCK_NB` and the `EACCES`/`EAGAIN` non-blocking
outcomes. Apple documents whole-file `fcntl` record locks, process-death
release, and compatibility among `lockf`, `fcntl`, and `flock` on macOS. Java
documents that `FileChannel.tryLock` is non-blocking, returns `null` for another
process, throws for same-JVM overlap, and that a `FileLock` ends when its channel
closes or JVM terminates.

Primary references:

- [Oracle `FileChannel`](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/nio/channels/FileChannel.html)
- [Oracle `FileLock`](https://docs.oracle.com/en/java/javase/26/docs/api/java.base/java/nio/channels/FileLock.html)
- [Python `fcntl`](https://docs.python.org/3.12/library/fcntl.html)
- [Apple `fcntl(2)`](https://developer.apple.com/library/archive/documentation/System/Conceptual/ManPages_iPhoneOS/man2/fcntl.2.html)
- [Apple `lockf(3)`](https://developer.apple.com/library/archive/documentation/System/Conceptual/ManPages_iPhoneOS/man3/lockf.3.html)

## Fake-process experiment

One Babashka harness ran only Python, Babashka, `/bin/sleep`, and
`/usr/bin/true`. It did not start clj-kondo.

Command:

```text
bb dev/experiments/clj_kondo_gate_test.clj
```

Result:

| Case | Result |
|---|---|
| Independent repo/agent processes | Two fake analyzers completed with `max_concurrent=1`; owner evidence named PID, canonical CWD, entrance, and resolved executable. |
| Bounded admission timeout | Exit 75 with `clj-kondo-admission-timeout`; analyzer did not start. |
| Waiting-process cancellation | Killed waiter did not start its analyzer. |
| Stale owner death | Killing the exec'd lock owner released the OS lock; successor acquired without stale-file deletion. |
| Process-group cleanup | Caller killed fake analyzer descendant before releasing authority; successor then acquired. |
| Direct Homebrew-style bypass | Direct absolute process overlapped the gated process; evidence is `authority=false`. |
| Exec equivalence | Canonical CWD, argv order, PATH projection, exit 17, stdout, and stderr were identical direct vs gated. |
| Java/Python interoperability | A Python `lockf` waiter timed out while Java `FileChannel` held the file. |
| Java parent-death falsifier | Fake analyzer survived Java parent death while a second holder acquired. |
| Startup cost | Two harness runs of 11 direct and 11 gated `/usr/bin/true` launches measured added p50s of 50.471ms and 24.086ms. The second run was direct 2.211ms and gated 26.297ms. |

The largest observed added p50, 50.471ms, is 5.1% of the shortest retained
0.99s candidate-analysis wall and 0.5% of the 10.13s case. A hot exact verifier
near 0.5s could pay up to about 10% in this small sample; that is a reason to
measure a native compiled wrapper later, not a reason to permit concurrent
analyzers now.

Prototype SHA-256s used by the final verification run:

- `dev/experiments/clj_kondo_gate.py`:
  `3b26cd2aaa1037c1a91346e6f42825b24bc17d0eec61488779e84500ec9b37f9`
- `dev/experiments/clj_kondo_gate_test.clj`:
  `73699fb9ab5e150c9d1eb06822d8479edd0a6dc8910a0152df03e7b6f6b45406`

## Admission and cancellation law

1. Use one per-user, per-machine lock path outside every repository and
   worktree. The installed product chooses the exact canonical path. Tests use
   an injected temporary path.
2. Resolve the underlying analyzer before admission. Never use a shell. Pass
   argv and the inherited environment unchanged.
3. Poll a non-blocking lock. A blocking lock with no cancellation point is not
   allowed.
4. Bound admission time separately and also by the remaining request deadline.
   A timeout returns typed owner evidence and starts no analyzer.
5. After acquisition, overwrite and `fsync` bounded owner evidence: PID,
   canonical CWD, entrance, resolved executable, acquisition time, and a safe
   request/profile identifier. Metadata is advisory; the OS lock is authority.
6. Make the lock descriptor inheritable and `exec` the resolved analyzer. The
   analyzer PID is the owner PID. Normal exit, crash, signal-style exit, and
   owner death release the lock without stale-file deletion.
7. If a live caller cancels or times out after the analyzer starts, terminate
   descendants first, terminate the analyzer, prove the tree dead, then allow
   the lock to become available. Unknown cleanup is `:unverified`; never retry
   blindly.
8. Preserve full incremental output hashes/counts and bounded visible
   diagnostics. Admission messages are separate from analyzer stdout/stderr so
   exact verifier evidence remains truthful.

## High-load law

Do not join a queue when normalized host load or available memory is already
outside a proved safe envelope. Return a typed temporary refusal before a child
starts:

```text
lock busy + host healthy + deadline headroom -> bounded wait
lock busy + host pressured                  -> defer, do not queue
lock free + host pressured                  -> defer, do not launch
metrics unavailable                         -> serialize; never claim load-safe
```

The exact numeric threshold is not earned by the retained cohort because
Spotlight was a large confound. Put the decision in one pure function over
`load1`, logical CPUs, available memory, lane, lock state, and remaining
deadline. Choose the default only after replaying retained flight-recorder
windows. The P0 ratchet can ship serialization first while reporting pressure
telemetry; it must not hard-code an unexplained threshold.

For MCP staged verification, admission refusal leaves live source unchanged.
For a cold job, defer before launch. For a human shell route, exit 75 and print
the owner and retry condition. None of these results authorizes an automatic
retry after an unknown process outcome.

## Smallest green implementation ratchet

1. Approve the LID contract for the admission evidence and exact-verifier
   relationship before product code.
2. Add one installed admission wrapper and one command classifier/resolver.
   Make every product entrance in the inventory call it. Do not add a generic
   job scheduler.
3. Keep the exact verifier's “resolved argv verbatim” law. The project-owned
   profile must resolve to the wrapper explicitly; the receipt must disclose
   the underlying analyzer executable and unchanged analyzer argv. Do not
   silently rewrite an arbitrary request command.
4. Add a source-audit ratchet that fails when production code introduces a new
   direct clj-kondo launch outside the gate.
5. Route benchmark verifier commands through the same paved entrance. Record
   direct absolute shell execution as bypass-capable, not protected.
6. Add the candidate-only Var adapter only after it can reuse the gate.

Permanent witnesses use fake analyzers, never a whole-repository lint:

- two independent JVM/process callers in different CWDs never overlap;
- same-JVM contenders handle `OverlappingFileLockException` without bypass;
- killed exec owner releases immediately and overwrites stale metadata;
- cancelled waiter starts no child;
- admission timeout is bounded and typed;
- cancellation kills descendants before a successor starts;
- owner evidence contains PID, canonical CWD, entrance, and executable;
- exit/stdout/stderr/cwd/argv equivalence is exact;
- absolute-direct bypass is an explicit `authority=false` witness;
- high-load policy returns defer without queue or child;
- a source audit enumerates forward refs, binding rename, MCP hot/exact/cold
  verification, benchmark verification, and the future candidate-only adapter.

## Release recommendation

Promote only the contract and a fake-process red/green slice. Do not install the
prototype. SURGEON1 should integrate the wrapper after Linked-Intent review and
after the permanent tests prove all existing entrances converge.

The prototype earned its commit as executable design evidence. It did not earn
a shared install, reload, claim of arbitrary-shell authority, hard-coded load
threshold, worker daemon, or generic process scheduler.
