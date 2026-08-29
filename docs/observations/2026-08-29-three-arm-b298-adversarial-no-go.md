# Three-arm `b298b8b` adversarial activation: NO-GO

Date: 2026-08-29

Durable owner: `clj-surgeon-45j`

Scope: independent, zero-model activation audit of the frozen serial
`F A B B A F` capture-only Sol/high cohort. No model, product edit, install,
reload, shared-port call, or running-process mutation occurred.

## Verdict

**NO-GO** for model launch at candidate
`b298b8b6306bdd3d7d4713234e65f5cbc2bc7aa4` and receipt
`2a55fc94440d869159774ce5ec6b90c8ebd51c02`.

The pure compilers, retained oracle, terminal-response check, and real
one-tool preflight are green. Three launch-artifact boundaries are not:

1. `score-call` does not require the public admission result. A payload that
   the advertised schema denies can still score `correct=true`.
2. The B schema accepts an incomplete candidate through a legacy branch when
   `require_change` is present but `symbol_migration` is absent.
3. `cohort-report` checks only two correct, adherent runs per arm. It does not
   enforce exact `F A B B A F` order, the 15/20 percent prompt-to-call gates,
   or the no-complete-wall-regression gates.

SURGEON1 accepted these blockers before any model ran and kept launch frozen.

## Immutable identity and reproduced green evidence

- Base commit/tree:
  `54aae16f340033dc6d9452043b335c6bb98dea04` /
  `937ee8032c8697594bb1b6b5b7036747b8bb9517`
- Candidate commit/tree:
  `b298b8b6306bdd3d7d4713234e65f5cbc2bc7aa4` /
  `08bdfc92678b80d869d19f782842d71c263b8a1f`
- Receipt commit/tree:
  `2a55fc94440d869159774ce5ec6b90c8ebd51c02` /
  `6f20a5f20ad4b13f9e6bc4ed7c4fc94a1cd9c5d1`
- Product diff SHA-256:
  `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`
- Experiment diff SHA-256:
  `5ca7eeb151c6d1fda13211ad10186c0a5428b14f0a0e3e0c5bc67a3b0fe4d157`
- Harness SHA-256:
  `d9b3e2ec8385d3989de0af241eaac48983e57dd614f80e3ef21ff9350f5692d1`
- Scorer SHA-256:
  `69a66bddad9590eaf7be54c03cd42ffa5375af2d9bbf7726d0d5e2f1e1cbb880`
- Scorer-test SHA-256:
  `995e6984206ae5851a37c95d9850f4afabff795a05ff7cc2eedaae5f761776be`
- Admission-authority SHA-256:
  `fd9e989bce4d00d86de5699071946da66fa48acfbfada3ea95a00a968f13589a`
- Frozen task/capsule SHA-256:
  `789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1` /
  `7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9`

The bounded controller self-test reproduced 18 tests and 91 assertions with
zero failures or errors. It included the complete 5-test, 23-assertion public
admission suite. The zero-model prerequisite report remained green: all three
arms reached the exact 51-match, 9-file future and all nine frozen hashes.

The retained candidate-pinned preflight archive reproduced at SHA-256
`d2eba34d2a5b89f6ba9227c16ba7804b4619e7c04a78ef4252f0e8a7b936ffad`.
Its exact hashes are:

- preflight summary:
  `8529d17af1f1e59cd849c585a30e7ea49fe24b094c02c09e278382c3c18da084`
- run config:
  `34bb6455d5da3eef29928c7cc83a1cfec51d4d4f59e34f090500ab9e011913ca`
- prerequisite report:
  `f7541e933a2131abb2a255b04430ab0eb1d31d30d86c858f15052d9b21089d01`

It records head `b298b8b`, one advertised tool named `edit_clojure` in every
arm, identical prompt SHA-256
`90c929528f687a3397c9ed212c888a3fcef0fdce6663e76f430538f8e3d7825a`,
three accepted client projections, zero model calls, and zero mutation
actions.

A second private preflight from the receipt head also passed 3/3 with zero
model calls and mutations. It recorded head `2a55fc9`, as it should. Its
summary/run-config hashes were
`fd6b601f9a832e534f756ce510d496068182235d51afd99df77530d13fac84eb` and
`fec5abdcbe71a81b0bfb4b9a29589815732e2e62aa809252ed692b903ecb56a0`.
This is a code-equivalent replication, not a byte-identical candidate receipt.

## Exact adversarial probes

All request hashes below are SHA-256 over the UTF-8 bytes returned by
`cheshire.core/generate-string`. Cohort hashes are SHA-256 over UTF-8
`pr-str` bytes. The request basis is `closed-relations-request` from scorer
SHA `69a66b...`.

### 1. Schema denial does not reach the scorer

Exact derived payload:

```clojure
(assoc-in (closed-relations-request)
          ["require_change" "files" 0 "unexpected"]
          true)
```

- bytes: 2,721
- SHA-256:
  `2e36864aae2ab807870eeca63f4baf73cfe1867b6b71f7ec30cce9eaea36b527`
- public admission: `ok=false`, `error-type=:public-schema-denied`,
  `matching-branches=0`
- `score-call`: `correct=true`, `treatment-adherent=true`

The capture handler records parameters directly and says that the offline
scorer owns validation. `score-call` expands and compiles the payload but does
not invoke `authorize`. The unexpected nested field is therefore erased from
the authority decision.

Required ratchet: make successful scoring require the exact arm schema's
public admission result. Add a permanent schema-denied-but-semantically-equal
falsifier.

### 2. Legacy branch masks incomplete B candidate fields

Exact derived payload:

```clojure
(dissoc (closed-relations-request) "symbol_migration")
```

- bytes: 1,300
- SHA-256:
  `49f55985da5e714844b9c26f8ecca833393054fd889a0bd131f2d66075767aea`
- public admission: `{:ok true}`
- `score-call`: `correct=false`

The compiler refuses the missing decision, but the advertised schema has
already granted authority. This contradicts the receipt's claim that legacy
fields cannot mask an incomplete candidate branch.

Required ratchet: if either B candidate field is present, require both through
one exclusive candidate branch. A legacy branch must reject all candidate
fields.

### 3. Aggregate accepts wrong order and losing timing

Each synthetic run has `correct=true`, `treatment-adherent=true`, and geometry
with both `prompt-to-call-ms` and `complete-wall-ms`. F is 100.0 ms; A and B
are 101.0 ms. Thus A and B regress complete wall and miss the required 15 and
20 percent prompt-to-call improvements.

Declared-order payload:

```clojure
[[:flat 100.0]
 [:file-groups 101.0]
 [:closed-relations 101.0]
 [:closed-relations 101.0]
 [:file-groups 101.0]
 [:flat 100.0]]
```

The exact expanded run EDN is 741 bytes with SHA-256
`c8d9e2cd8ccb833647cd84b34f82faa99a75005b4735f4630229db32632a040d`.
All three current aggregate gates return true.

Wrong-order payload:

```clojure
[[:flat 100.0]
 [:flat 100.0]
 [:file-groups 101.0]
 [:file-groups 101.0]
 [:closed-relations 101.0]
 [:closed-relations 101.0]]
```

The exact expanded run EDN is 741 bytes with SHA-256
`fbaca05da4118a9e8e645e9ed36408851a68acb1c09aa0537401b827febfc3a9`.
All three current aggregate gates again return true.

Required ratchet: `cohort-report` must require exact ordered arms
`[:flat :file-groups :closed-relations :closed-relations :file-groups :flat]`,
compute pair midpoints from retained clocks, enforce A at least 15 percent and
B at least 20 percent below F, and reject complete-wall regression.

## Provenance note

The controller records `git_head` and file hashes but does not pin the approved
candidate. Its product gate accepts any descendant of `54aae16` whose
`src`/`test` diff is empty. That is why the fresh receipt-head preflight was
allowed and recorded `2a55fc9`. The immutable `b298b8b` archive is valid, but
any later launch must still execute from an externally frozen exact candidate
or add an expected-head/hash admission gate. Do not substitute the fresh
receipt-head summary for the candidate-pinned archive.

## Next action

Do not launch this cohort. Repair the three accepted blockers, mint a new
immutable candidate and receipt, and rerun this bounded audit. Preserve the
green compiler, 18/91 self-test, one-tool preflight, exact final response, and
zero-model boundary.
