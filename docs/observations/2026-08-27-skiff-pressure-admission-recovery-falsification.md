# Skiff pressure admission: one launch debt, one bounded mission lease

Date: 2026-08-27

Status: isolated pure-policy and fake-process experiment. No clj-kondo launch,
rich live diagnostic, product edit, install, reload, shared-port action, or
mutation of a pre-existing process occurred.

Durable owner: `clj-surgeon-it1`

Branch: `experiment/skiff-pressure-admission-recovery`

Base: `d3dfd60559980919e41815e4f23bbc9a9db1dd7f`

Related analyzer-lifetime design evidence:
`dd29b6a5b8c2d18617d9ca45429aead3f30a0ffc`.

## Recommendation

Use two admission modes behind one machine-wide analyzer lock:

1. An ordinary heavy request can consume one fresh green pressure sample. It
   then creates a short machine-wide launch debt. Another ordinary request
   cannot consume the same sample.
2. A trusted repository-owned workflow can receive one exact mission lease.
   The lease declares owner identity, CWD, scope hash, analyzer launch budget,
   and time budget. It may run a known serial analyzer batch without one minute
   of artificial delay per child. Every next child still requires a fresh green
   pressure sample taken after the prior child exited.

An LLM, arbitrary shell command, MCP request, or project configuration cannot
self-declare the trusted authority. Product authority must come from a closed
internal route or installed workflow manifest. The prototype keyword
`:paved-workflow` represents that authority in pure tests; it is not a product
authentication mechanism.

This combination blocks the retained independent `1 + 2 + 2` convoy while
avoiding a 31-minute minimum delay before the 32nd analyzer in a known serial
integration suite.

```text
ORDINARY REQUESTS

fresh green sample -> admit one -> launch debt
                                      |
independent request during debt -------+-> defer

PAVED MISSION

grant exact owner/scope/count/time lease
                  |
                  v
         admit one serial child
                  |
             child exits
                  |
      fresh post-exit pressure sample
          |                       |
        green                stale/red/unknown
          |                       |
      next child                 suspend
```

## Exact retained `1 + 2 + 2` reconstruction

Authority is the local Codex rollout for session
`01a02ec5-5a82-7870-ba86-5916e8b130ae`, turn
`01a04465-a387-7450-9895-26df6c835be7`. Only the three relevant exec inputs
and their retained results were inspected.

| UTC | Root-Codex exec shape | Analyzer launches |
|---|---|---:|
| 18:11:12.075 | One whole tool-repository `src test` analysis with cache disabled | 1 |
| 18:11:32.649 | One `cold warm` loop over the same whole tool-repository `src test` scope | 2 |
| 18:12:00.733 | One helper invoked once for application fixture A and once for application fixture B, each over `src test` | 2 |
| | Total | 5 |

The five launches were issued by three direct shell calls within 48.658 seconds.
They did not originate from cclsp. A bounded privacy-safe usage receipt for
18:10--18:16 UTC reported zero cclsp/clojure-lsp events, two successful Surgeon
inspect reads, and eight verify-classified route actions. Receipt SHA-256:
`3244d0eb1f891b07504684ce42e05b753df0b500f78ee4901e789dc9e2be9f26`.

Later candidate-bounded probes at 18:12:43 and 18:13:30 are outside the exact
five-launch reconstruction. They are not silently folded into `1 + 2 + 2`.

Retained pressure evidence:

- load average: `20.7 -> 84.5 -> 100.5 -> 118.5`;
- about 34.9GB of 35.8GB swap occupied;
- one captured analyzer: 98% CPU and 443.4MiB RSS;
- concurrent Spotlight work: 87.7% CPU and 575MiB RSS;
- the host also had about 1,000 processes and roughly 60MB free memory in the
  retained reconstruction.

The evidence proves a dangerous launch convoy on a pressure-saturated host. It
does not prove that clj-kondo alone caused the complete load-decay tail.
Spotlight, paging, recursive diagnostics, and observer subprocesses were real
confounds. Every policy receipt therefore says `causality=multi-factor`.

The retained incident does not contain an exact runnable count for every launch.
The prototype refuses a new heavy launch when any required metric is missing.
It does not backfill an invented runnable value and claim counterfactual proof.

## Why the first cooldown design failed

A one-minute sampler and a singleton analyzer lock are necessary but not
sufficient:

- all five requests arrived inside one minute;
- a short analyzer could exit before the next request acquired the lock;
- the next request could then reuse the same stale green sample;
- a fixed 60-second delay before every launch makes a known 32-child serial
  suite wait at least 31 minutes before its final child starts.

The corrected rule is “one sample, one ordinary heavy launch,” not “all heavy
work sleeps one minute.” A mission lease removes the artificial per-child sleep
only for an exact paved batch. It does not remove sampling or pressure gates.

## Provisional pressure model

The experiment uses explicit parameters so tests can falsify the state machine:

| Parameter | Experimental value | Status |
|---|---:|---|
| dangerous swap-used ratio | 0.90 | provisional; allocated macOS swap alone never blocks |
| red normalized load | 1.50 | provisional |
| red runnable/CPU ratio | 1.00 | provisional |
| critical normalized load | 4.00 | provisional |
| critical runnable/CPU ratio | 2.00 | provisional |
| green normalized load | below 0.75 | provisional |
| green runnable/CPU ratio | below 0.50 | provisional |
| red entry samples | 2 | monitor hysteresis; admission defers on the first red sample |
| green exit samples | 3 | provisional |
| pressure cooldown | 120 seconds | provisional |
| ordinary launch debt | 60 seconds | provisional |
| pressure sample maximum age | 75 seconds | provisional |

The numbers are test fixtures, not earned production defaults. Spotlight
confounding makes a single load threshold dishonest. Product calibration must
replay retained sampler windows and then test on a remote green host.

The state rules are stable even if the numbers change:

- swap allocation alone does not hold the gate closed;
- critical swap plus extreme load or runnable pressure blocks immediately;
- an incomplete or stale sample cannot authorize heavy work;
- the first red sample defers a new heavy launch, even before monitor-state
  hysteresis marks the host blocked;
- reopening requires the cooldown to end and enough consecutive green samples;
- a rebound resets the green streak and extends decay;
- lightweight reads remain admissible;
- the policy does not identify or kill the process that caused pressure.

## Mission-lease contract

One mission lease contains:

- an internal authority proof;
- stable mission ID;
- owner identity bound to PID start identity or equivalent nonce;
- canonical CWD;
- exact workflow/scope/profile hash;
- maximum analyzer launches;
- maximum wall duration;
- current active child PID/start identity;
- launches used;
- last child exit time.

The gate admits a leased child only when all conditions hold:

1. The lease is active and not expired.
2. Mission, owner, and scope exactly match.
3. The launch budget has capacity.
4. No child is active under the lease.
5. The pressure sample is complete, fresh, and green.
6. After the first child, the sample time is at or after the prior child's exit.

Any pressure refusal suspends further launches. A lease never overrides
blocked, red, stale, or incomplete pressure. An active lease also blocks an
independent ordinary heavy request; otherwise the convoy reappears beside the
suite.

### Lease failure modes

| Failure | Fail-closed result |
|---|---|
| Agent supplies `mission_id` or says “I am paved” | No authority; ordinary launch law applies |
| Scope hash differs | `lease-scope-mismatch` |
| Owner PID was reused | Identity mismatch; revoke/defer |
| Lease expired | `lease-expired` |
| Launch budget consumed | `lease-launch-budget-exhausted` |
| Prior child still active | `mission-child-active` |
| Prior exit has no later sample | `post-exit-pressure-sample-required` |
| Fresh sample is red/critical | `host-pressure` |
| Sample is missing or stale | `pressure-metrics-incomplete` or `pressure-sample-stale` |
| Child exit identity differs | Lease becomes invalid; do not guess or retry |
| Lease owner dies | Revoke after exact owner-identity proof; recover its child only through the analyzer ownership law |

## Recovery authority

Recovery consumes only launch-registry facts and bounded liveness checks. It
does not enumerate every process, run `top`, run `lsof` across the machine, or
capture every JVM.

Every process fact includes PID, PPID, canonical CWD captured at launch,
verified start identity, ancestry, kind, and ownership authority.

The pure recovery law is:

| Process | Required evidence | Action |
|---|---|---|
| Existing semantic provider with any live coding-agent ancestor | live ancestry wins even if a stale flag says dead | preserve |
| Semantic provider with proved dead coding-agent parent | provider authority + launch identity + verified dead ancestry | reap |
| Shared/broker provider or ambiguous ancestry | dead-parent authority absent | preserve |
| Heavy analyzer inside runtime budget | current policy owner | preserve |
| Old heavy analyzer while pressure is green | even when policy-owned | preserve |
| Runaway heavy analyzer under blocked pressure | policy ownership + launch identity + current admission ownership | terminate its process tree |
| Direct Homebrew or otherwise unmanaged analyzer | ownership absent | preserve, block new admission, request manual review |
| Spotlight, indexing, or arbitrary unrelated process | not a policy target | preserve |

Every action receipt contains exactly PID, PPID, CWD, ancestry, action, reason,
pressure state, and decay state. Product receipts must also bind PID start time,
executable identity, mission/launch nonce, and process-tree cleanup outcome.

## Cheap observer boundary

One sampler may retain a 30-minute ring of one-minute system samples. Admission
needs an on-demand cheap refresh at mission child boundaries; otherwise the
post-exit rule becomes a minute-per-child delay again.

The observer may collect only:

- load and logical CPU count;
- runnable count;
- swap and memory-pressure counters;
- the exact registered analyzer/provider PIDs needed for ownership checks.

It must not run rich capture on every red sample. Candidate implementations for
runnable count must first prove bounded cost. Prefer a direct host API. A narrow
state-only `ps` is a fallback; repeated `top`, recursive `find`/`rg`, process-wide
`lsof`, JVM enumeration, and session-history scans are forbidden from the hot
observer.

Receipt fields include observation time, metric source/status, raw values,
normalized values, pressure band, gate state, safe streak, pressure cooldown,
launch cooldown, mission lease summary, action, and 30-minute decay projection.

## Test pyramid and evidence

### 1. Pure frozen-analysis replay: passed

The prototype replays the exact launch timing and retained pressure sequence.
It also runs a 32-launch serial mission in logical time.

- An ordinary cached-green route admits the first launch and defers launches at
  20 and 48 seconds through launch debt.
- A paved lease admits 32 serial launches with 32 post-exit green samples and
  no 60-second artificial delay.
- Launch 33 refuses on the exact budget.
- Critical pressure, scope mismatch, active child, stale sample, missing sample,
  and absent post-exit sample all refuse.

### 2. Fake boundary witnesses: passed

The Babashka suite starts only owned `/bin/sleep`, Python, and Babashka children.

- A three-child paved mission runs all children serially and preserves distinct
  child identities.
- An independent heavy request is refused while that lease is active.
- A live-agent fake semantic provider survives.
- A proved orphan semantic provider is reaped.
- A policy-owned, current-admission runaway is terminated.
- An unmanaged fake analyzer survives.
- Contradictory live ancestry overrides a stale dead-parent flag.
- Runtime age without blocked pressure never authorizes termination.

Final command:

```text
bb dev/experiments/skiff_pressure_policy_test.clj
```

Final result before commit: 20 tests, 104 assertions, zero failures and zero
errors.

Prototype SHA-256s:

- `dev/experiments/skiff_pressure_policy.clj`:
  `ec6e0a48109fca95a33b0dfd638eadfcea167208211245eb0773e87ba4ac4584`
- `dev/experiments/skiff_pressure_policy_test.clj`:
  `633f6c795ef10d0bc8a5bf81052e90e1516a9548801afa41734eab27ce8abce6`

### 3. Small real analyzer contract batch: specified, not run

The active P0 charter prohibited launching clj-kondo on Skiff. This lane did not
silently reinterpret the later test-pyramid request as permission to violate
that constraint.

The next exact contract batch is two serial clj-kondo launches over a tiny
dedicated fixture through one mission lease. It must prove unchanged CWD, argv,
environment projection, exit, stdout/stderr evidence, max concurrency one,
fresh post-exit sampling, budget accounting, and immediate pressure refusal.
Run it only through an explicitly approved remote/green entrance.

### 4. Milestone integration: remote/green only

Replay the known approximately 32-analyzer full suite on Anvil or another
approved green host. Compare:

- ordinary 60-second debt route, projected only;
- mission-lease route;
- current ungoverned serial route.

Measure complete wall, analyzer count, maximum concurrency, sampler cost,
pressure bands, deferrals, child cleanup, lease expiry, and exact suite result.
No correctness gate may be weakened or skipped.

## Smallest mergeable seam

The smallest earned product seam is a pure function family over explicit
pressure state, launch request, mission lease, and process facts:

```text
observe -> advance pressure -> decide admission -> record launch/exit
                                  |
                                  `-> decide bounded recovery actions
```

Keep sampling, file locks, process launch, tree cleanup, and receipt persistence
in thin effect shells. Do not build a generic scheduler or a second transaction
engine.

The current SURGEON1 work overlaps likely production owners in process launch,
verification, and admission. This branch intentionally changes none of them.
Treat the prototype as a testable contract/cherry-pick candidate only after an
overlap review and the required Linked-Intent phases.

## Stop conditions

Do not ship the lease if any of these remain true:

- the request can mint its own trusted authority;
- a lease can start a child without a post-exit pressure sample;
- an active lease does not block an independent mission;
- pressure refusal can be overridden by budget;
- PID reuse can satisfy ownership;
- a live-agent provider can be reaped;
- an unmanaged analyzer can be killed;
- observer work materially amplifies red pressure;
- the remote 32-launch integration loses correctness or bounded cleanup.
