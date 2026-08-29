# Three-arm `6328db5` adversarial activation: GO

Date: 2026-08-29

Durable owner: `clj-surgeon-45j`

Scope: independent, zero-model re-audit of the frozen serial `F A B B A F`
capture-only Sol/high cohort. No model, product edit, install, reload,
shared-port call, or running-process mutation occurred.

## Verdict

**GO** for exactly the capture-only model cohort at candidate
`6328db51557bc39ef1a0d40ca171a1ac9873005a`.

This is **NO-GO for product integration**. The candidate is experiment-only,
and its full-schema admission is an offline scoring authority around a
non-mutating capture handler. It does not grant a production write handler
authority.

All three blockers from the `b298b8b` audit are fixed:

1. every score requires successful admission by the exact advertised arm
   schema;
2. B accepts complete candidate-only and flat-only requests, while either
   partial candidate shape and unexpected nested fields fail closed; and
3. aggregate scoring enforces exact `F A B B A F` order, two correct/adherent
   runs per arm, 15/20 percent prompt-to-call gates, and complete-wall
   non-regression from `process-wall-ms`.

The harness also requires and verifies the exact approved candidate head
before starting preflight or model work.

## Immutable identity

- Base commit/tree:
  `54aae16f340033dc6d9452043b335c6bb98dea04` /
  `937ee8032c8697594bb1b6b5b7036747b8bb9517`
- Candidate commit/tree:
  `6328db51557bc39ef1a0d40ca171a1ac9873005a` /
  `7643441141abe042cb48e343c2707f3fa0649c4e`
- Receipt commit/tree:
  `1b8c28cb24a9be3192c2eea4f2860baf37ffbd11` /
  `a75bc1efed502575191733f5038bf4d99bde7be0`
- Product diff SHA-256:
  `e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855`
- Experiment diff SHA-256:
  `816f566a70154d384dc6a4709293e3919a0cdaa418b5fe06043d08578402056b`
- Harness SHA-256:
  `f171c5d843f6c818461c53311fd34d7961aa8daa168a9da6909caa145f2fa66b`
- Scorer/test SHA-256:
  `880feae92b5af28b6b40b6c1a32a9aba47fa427b4c1cca8f60f845545074be57` /
  `8857e50bc2eaeaf85b174c72c687aaf75d192178e3ac6cd35849136c1f144b1f`
- Observer/task/capsule SHA-256:
  `a3b8fc5b8259f14fb5ea0f306c24a013b78e9f8a1989adb1eee1a62c9160bc18` /
  `789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1` /
  `7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9`

The candidate-pinned bounded self-test reproduced 20 tests and 107 assertions
with zero failures or errors.

## Replayed `b298b8b` falsifiers

The exact schema-denied payload remained 2,721 JSON bytes with SHA-256
`2e36864aae2ab807870eeca63f4baf73cfe1867b6b71f7ec30cce9eaea36b527`:

```clojure
(assoc-in (closed-relations-request)
          ["require_change" "files" 0 "unexpected"]
          true)
```

Public admission now returns `:public-schema-denied`, and `score-call` returns
`correct=false` while retaining the typed admission evidence.

The exact partial-B payload remained 1,300 JSON bytes with SHA-256
`49f55985da5e714844b9c26f8ecca833393054fd889a0bd131f2d66075767aea`:

```clojure
(dissoc (closed-relations-request) "symbol_migration")
```

Both this payload and the inverse partial shape that omits `require_change`
now return `:public-schema-denied`. Complete candidate-only and flat-only
requests return `{:ok true}`.

The prior losing cohort retained SHA-256
`c8d9e2cd8ccb833647cd84b34f82faa99a75005b4735f4630229db32632a040d`.
It now fails both prompt gates and both wall gates. The prior scrambled cohort
retained SHA-256
`fbaca05da4118a9e8e645e9ed36408851a68acb1c09aa0537401b827febfc3a9`.
It additionally fails the exact-order gate.

A boundary-passing cohort with F=100 ms, A=85 ms, B=80 ms, and equal 200 ms
walls was 737 EDN bytes with SHA-256
`3abb11a9b02207498ca545dd833717d5b7fbe72e145fa1fd8a209d49e34e41f6`.
All eight aggregate gates pass. Independently changing A to 85.001 ms, B to
80.001 ms, or either candidate wall to 200.001 ms flips only the corresponding
gate false.

## Head fence and client/server projection

Supplying the superseded `b298b8b` head while executing exact `6328db5`
returns exit 2 before a run config, client, private server, or model is
created. The exact stderr SHA-256 is
`46647e6adb7cbb9a42831c0a81d272491aff5fccfbdb3e6f6b40db0074e1acf1`.

The closed-relations server surface retains top-level `anyOf` and both
candidate properties. The observed Codex projection retains both candidate
properties but removes `anyOf`, matching the known SDK normalization. A
partial request can therefore satisfy the reduced client projection, but the
full advertised schema used by the offline scorer denies it. This is an
acceptable authority split for a capture-only, non-mutating screen. It must
not be presented as a production pre-write enforcement mechanism.

## Candidate-pinned preflight and exact future

The retained archive and an independent fresh private preflight reproduced
byte-for-byte:

- archive SHA-256:
  `30b3bd5cacefc952d7d81f4a22e1ef03ac9578a646ecbdbeac0963e7dddcf545`
- preflight summary SHA-256:
  `98cf458a74ab1122fb10a01f02747194d3e94b247ce6a7e79906d213087647b1`
- run-config SHA-256:
  `76079a5e380912806f57b0cd75e2999667f968c85905b5da2886ca6fb5777d75`
- prerequisite-report SHA-256:
  `cd31a86c3b3068a736a7ab30094a853dd06813b0f2269e39bbea6f4d853b8584`
- flat/A/B registry SHA-256:
  `30fd6c4947216b04cefc4964c559ab31e55aa7324e062a21fcbbf84e5a8063e0` /
  `4ac41f9572bcaf24a568667479a0cbe6b1e3e4ccb5742f7275367ed0d1488d3c` /
  `1685d47892ebce029c6c257978c5a7224ff7cae79e1f4523737817706bcf4928`

Every registry exposed exactly one tool, `edit_clojure`. Expected and actual
heads were both exact `6328db5`. The controller stopped with zero model calls
and zero mutation actions.

All three pure arms remained semantically exact, treatment-adherent, and
decision-complete. Each compiled to 51 matches across 9 files with the same
nine future hashes. The exact final text `call captured` scores correct and
retains 13 bytes. `Captured.` scores incorrect while the compiler evidence
remains exact.

## Activation law

Authorize only six fresh, serial Sol/high capture-only runs in this order:

```text
F A B B A F
```

Any post-token failure consumes the cohort. Do not retry one arm, add runs
selectively, change the prompt, or reuse a home or server. Require every
identity, one-tool, admission, treatment, decision-coverage, 51/9, hash,
terminal-text, order, prompt, and wall gate before interpreting performance.
