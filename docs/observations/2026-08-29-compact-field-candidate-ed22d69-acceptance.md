# Compact field candidate ed22d69 acceptance

Date: 2026-08-29

Verdict: **NO-GO pending two bounded completion fixes**

Candidate:

- commit `ed22d69132835350142902465fb9d079309657d5`
- tree `caf3bea5360909b9190c405e8776d85cf30bd92f`
- product algebra commit `d9e7367c0b748fe011f84c594d982811f43d2a89`

This was an isolated, token-free acceptance. It did not edit product code,
install, reload, use shared port `:7888`, or launch a model.

## Gate results

| Gate | Result | Evidence |
|---|---|---|
| Closed 64-subset algebra | PASS | 2 tests, 442 assertions; exactly three complete pairs accept |
| Focused product path | PASS | compact fields, contract, schema, and tool: 74 tests, 1,308 assertions |
| Bad-sibling atomic refusal | PASS | no lowered siblings or normalization evidence returned |
| Frozen raw archive replay | PASS | all eight calls commit 51 edits in nine files, equal exact after bytes, publish receipts, and undo to exact before bytes |
| Route isolation | PASS | throwing spy observed zero calls for generic changes, extraction, programs, deletion-only, retained basis, and CLI |
| Client-visible schema | PASS | real Codex registry exposes only `edit_clojure` and preserves exactly `from/to`, `old/new`, `before/after` |
| Reload manifest | PASS | install namespace-manifest suite: 10 tests, 384 assertions |
| Public remedy | PASS | exact mapping, `edit_clojure`, source unchanged, no hidden fallback |
| Public supplied-field evidence | **FAIL** | `normalize-refusal` drops internal `:supplied-fields` |
| Linked-Intent completion state | **FAIL** | implemented EDIT-017..019 remain `[ ]`, not `[x]` |
| Cold MCP | KNOWN UNRELATED DRIFT | 284 tests, 2,898 assertions, exactly two pre-existing cold admission expectation failures |

## Accepted mechanism

The implementation matches the closed algebra. It source-blindly accepts only
one complete pair and lowers aliases before ordinary field validation. It
refuses incomplete, mixed, or repeated authority before project resolution.
The frozen replay proves that all five previously refused alias calls now
produce the exact expected transaction:

```text
old/new       --+
before/after  ---+--> from/to --> 51 edits --> 9 exact files --> undo
from/to       --+
```

Every alias call reports 33 field normalizations. Canonical calls report none.
The separate 14-owner deletion and the 37 literal matches remain unchanged.

## Blocking defect 1: public refusal loses required evidence

`mcp-compact-edit-fields/normalize-edit` correctly returns
`:supplied-fields`. `editor-gestures->direct-params` carries it into the typed
refusal. `mcp-contract/normalize-refusal` then projects selected refusal fields
but omits this one.

The actual public result is therefore:

```clojure
{:ok false
 :error_type "invalid-mcp-request"
 :reason "invalid-editor-field-pair"
 :path ["edits" 0]
 :source_unchanged true
 :mutation_attempted false
 :write_authority false
 :remedy "Provide exactly one complete pair: ..."}
```

It lacks `:supplied_fields`. This contradicts MCP-OP-EDIT-018, which requires
the public refusal to identify both the edit path and supplied fields.

Smallest correction:

```clojure
(contains? result :supplied-fields)
(assoc :supplied_fields (:supplied-fields result))
```

Add the assertion at the public `execute-request!` witness, not only at the
pure algebra or validator layer.

## Blocking defect 2: requirements remain active, not implemented

The permanent witnesses and code are green, but MCP-OP-EDIT-017,
MCP-OP-EDIT-018, and MCP-OP-EDIT-019 remain `[ ]`. Repository convention uses
`[x]` for implemented behavior with permanent witnesses. Promote them only
after the public evidence projection is fixed and witnessed.

## Cold-suite separation

The full cold MCP run produced exactly the disclosed unrelated drift:

- expected `:clj-kondo-admission-timeout`, observed
  `:clj-kondo-admission-unverified`;
- expected admission status `:admission-timeout`, observed `:delegated`.

No compact alias test failed. This drift is not evidence against the candidate,
but the exact candidate still remains NO-GO because of its two local completion
defects above.

## Raw evidence hashes

- archive replay and route isolation:
  `146521571e0e27c03f6ea430046a480f10825cf09f09e7530952172f3b9f3dac`
- public remedy probe:
  `43a4cebd7d9b7a5cd01141db3824969b72f86efb371982083916f336278969b5`
- Codex registry receipt:
  `74580d5959b2f2453771bad58967c3c2b284e2b20dd7b4c851d3e3c1c20c672f`
- client edit-item schema:
  `3888cfe8a5fc61d149e997099fd62f2d4e6cc020ec6661252641d86ab6e1ab88`
- cold MCP output:
  `f48b80b3c375a0ddcc9d621d25b36e43ae9a2ad65d9f4d514ec0fbc489bc5615`

## Reacceptance gate

Reaccept the next exact candidate when:

1. the public refusal contains exact `supplied_fields`;
2. a permanent public-route test witnesses it;
3. EDIT-017..019 are `[x]`;
4. focused alias/contract/schema/tool and install-manifest suites remain green;
5. no product behavior outside those bounded changes differs.

The eight-call replay and client preflight need not be repeated if product
algebra, schema, description, and transport code are byte-identical. Repeat
them if any of those files changes.
