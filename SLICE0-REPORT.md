# Slice 0 Refusal Recoverability Report

## Scope

Slice 0 repairs refusal evidence for owner selection, overlapping intents, and
commit-time create failures. The branch starts from `origin/main` at
`64eac2ee`. Success payloads and write authority are unchanged.

## Frozen red and focused green

- Frozen red command: focused `clojure.test` run of `clj-surgeon.intent-transaction-test`, `clj-surgeon.mcp-contract-test`, and `clj-surgeon.mcp-create-files-test`.
- Frozen red result: 107 tests, 1,157 assertions, 8 failures, 0 errors, exit 8.
- Focused green result: 107 tests, 1,157 assertions, 0 failures, 0 errors, exit 0.
- The eight red assertions were the absent kernel/public owner diagnostic, absent kernel/public containment, absent default false authority fields in the public owner probe, and absent B3/B4 public cause types.

## Verbatim public payload projections

The payloads below were captured by the same four probes. The before payloads
ran from an archived `origin/main`; the after payloads ran from this branch.
Only the refusal identity, recovery scar, and common safety fields are projected
so no source or exception text enters this report.

### B1: wrong named owner

Before:

```clojure
{:error_type "change-owner-mismatch", :source_unchanged true}
```

After:

```clojure
{:error_type "change-owner-mismatch", :owner_diagnostic {:declared_owner "missing", :files [{:file "src/a.clj", :actual_count 0, :available 3, :returned 3, :omitted 0, :candidates [{:owner_name "app.a", :owner_kind "ns"} {:owner_name "one", :owner_kind "defn"} {:owner_name "two", :owner_kind "defn"}]}]}, :mutation_attempted false, :write_authority false, :source_unchanged true}
```

### B2: overlapping intents

Before:

```clojure
{:error_type "overlapping-intents", :change_ids ["outer" "inner"], :source_unchanged true}
```

After:

```clojure
{:error_type "overlapping-intents", :change_ids ["outer" "inner"], :containment {:outer {:file "src/a.clj", :owner_kind "def", :owner_name "value", :change_id "outer"}, :inner [{:change_id "inner", :kind "replace", :line 2, :end_line 2}], :relation "replaced-owner-contains-edit"}, :mutation_attempted false, :write_authority false, :source_unchanged true}
```

### B3: target appears during atomic publication

Before:

```clojure
{:error_type "transaction-recovery-required", :source_unchanged false}
```

After:

```clojure
{:error_type "transaction-recovery-required", :cause_error_type "transaction-write-exception", :mutation_attempted false, :write_authority false, :source_unchanged false}
```

The false `source_unchanged` value predates this slice and truthfully records
that the injected external racer published the target. The byte-level witness
proves Surgeon preserves the exact foreign bytes and does not overwrite or
remove them.

### B4: planned parent replaced by a symlink

Before:

```clojure
{:error_type "transaction-write-failed", :source_unchanged true}
```

After:

```clojure
{:error_type "transaction-write-failed", :cause_error_type "target-ancestor-changed", :mutation_attempted false, :write_authority false, :source_unchanged true}
```

## Contract and implementation

- `MCP-OP-OWNER-001` publishes a deterministic, source-order, name-and-kind-only owner vocabulary capped at 128 candidates with explicit available, returned, and omitted counts.
- `MCP-OP-OWNER-002` publishes the first deterministic conflicting pair as closed containment data with outer ownership, inner change identity, line bounds, and a closed relation.
- `MCP-OP-OWNER-004` publishes one of eight closed commit causes and maps unknown internal causes to `transaction-write-exception`.
- Public refusal normalization always publishes `mutation_attempted=false` and `write_authority=false`.
- Diagnostic-only owner-kind metadata is stripped before successful compiled edits are returned, so success shapes remain unchanged.
- No refusal scar contains source, a current fingerprint, a generated request, executable retry material, selector authority, or write authority.

## Verification

- Formatter: Standard Clojure Style applied to every changed Clojure namespace before its test run.
- `~/bin/clj-kondo`: 0 errors, 0 warnings, exit 0.
- Repository intent audit after status-link correction: `{:ok true, :violations []}`, exit 0.
- First and second full-gate attempts: product fast suite green; analyzer admission pressure-deferred with exit 75; `make test` exit 2.
- Third full-gate attempt: analyzer admitted and passed; the repository intent audit exposed unregistered status headings; `make test` exit 2.
- Final `make test`: 647 core tests with 5,566 assertions green, 4 analyzer tests with 20 assertions green, 374 MCP tests with 3,941 assertions green, operation oracle green, stdio smoke green, all benchmark and harness self-tests green; exit 0.

## Remaining gaps

No implementation gap remains within the four Slice 0 probes. The contract
intentionally reports one deterministic overlap pair rather than synthesizing a
retry, and B3 retains its pre-existing `source_unchanged=false` semantics for an
external publication race while preserving the racer's exact bytes.
