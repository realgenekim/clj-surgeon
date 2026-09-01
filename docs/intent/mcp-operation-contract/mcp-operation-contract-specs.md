---
parent: mcp-operation-contract-design
prefix: MCP-OP
---

 #MCP Operation Contract Specifications

This file is the stable intent registry for the MCP operation-contract leaf.
IDs are never reused. The status marker records whether the current code and
tests witness the requirement.

# #Finalized Results

- [x] **MCP-OP-RESULT-001**: When a public MCP handler produces a successful domain result, clj-surgeon shall publish a finite, non-negative numeric `elapsed_ms` in that result.
- [x] **MCP-OP-RESULT-002**: When a public MCP handler produces a typed refusal, clj-surgeon shall publish a finite, non-negative numeric `elapsed_ms` in that refusal.
- [x] **MCP-OP-RESULT-003**: When clj-surgeon finalizes a domain result, the finalized domain fields shall equal the produced domain fields except for the authoritative top-level `elapsed_ms`.
- [x] **MCP-OP-RESULT-004**: When timing evidence is added to an MCP domain result, clj-surgeon shall preserve the domain outcome's existing MCP success or error classification.
- [x] **MCP-OP-RESULT-005**: If MCP result finalization receives a non-map result or an invalid elapsed interval, then clj-surgeon shall fail the MCP invocation as an unexpected MCP error without publishing a malformed domain result.
- [x] **MCP-OP-RESULT-006**: If MCP summary rendering or result serialization fails, then clj-surgeon shall fail the MCP invocation as an unexpected MCP error without publishing a partial domain result.

# #Timing Boundary and Presentation

- [x] **MCP-OP-TIME-001**: When a public MCP handler is invoked, clj-surgeon shall start its request clock before handler validation and domain execution.
- [x] **MCP-OP-TIME-002**: When public MCP domain execution returns, clj-surgeon shall stop its request clock before summary rendering, serialization, callback scheduling, and transport.
- [x] **MCP-OP-TIME-003**: When a public MCP result is summarized, clj-surgeon shall render its structured `elapsed_ms` with a locale-independent decimal point, exactly two decimal places, and the `ms` suffix.
- [x] **MCP-OP-TIME-004**: Where an existing top-level MCP timer measures a narrower internal phase, clj-surgeon shall preserve that value under a phase-specific field instead of using it as public `elapsed_ms`.
- [x] **MCP-OP-SCHEMA-001**: For every tool in the canonical public MCP registry, clj-surgeon shall require `elapsed_ms` as a non-negative number in that tool's output schema.

# #Asynchronous Verification

- [x] **MCP-OP-ASYNC-001**: While a cold verification job is pending, an MCP launch or inspection result shall omit `job_elapsed_ms`.
- [x] **MCP-OP-ASYNC-002**: When inspection observes a cold verification job that completed after execution began, the MCP result shall contain finite, non-negative `elapsed_ms` and `job_elapsed_ms` values.
- [x] **MCP-OP-ASYNC-003**: When a cold verification result contains `elapsed_ms` and `job_elapsed_ms`, its human summary shall label the corresponding formatted values as `request` and `job`.
- [x] **MCP-OP-ASYNC-004**: If cold verification inspection cannot identify an owned job that began execution, then the typed refusal shall omit `job_elapsed_ms`.
- [x] **MCP-OP-ASYNC-005**: When cold verification inspection reads a job state, clj-surgeon shall publish evidence from exactly that observed state even if the job transitions afterward.

# #Registration and Traceability Gates

- [x] **MCP-OP-COVERAGE-001**: When the canonical public MCP registry changes, `make runtests` shall fail unless the operation witness catalog has exactly the same tool keyset.
- [x] **MCP-OP-COVERAGE-002**: For each canonical public MCP registry entry, `make runtests` shall fail unless the witness catalog exercises exactly the public outcome classes declared by that entry.
- [x] **MCP-OP-TRACE-001**: When `make runtests` executes, it shall fail if an active-gap `[]` MCP operation-contract intent lacks a direct test witness.
- [x] **MCP-OP-TRACE-002**: When `make runtests` executes, it shall fail if an MCP operation-contract implementation or test witness names an unknown intent ID.
- [x] **MCP-OP-TRACE-003**: When `make runtests` executes, it shall fail if an implemented `[x]` MCP operation-contract intent lacks an implementation witness or a direct test witness.
- [x] **MCP-OP-TRACE-004**: When `make runtests` executes, it shall not require implementation or test witnesses for a deferred `[D]` MCP operation-contract intent.
- [x] **MCP-OP-ORACLE-001**: Where a Prolog shadow oracle is retained after finding an independent counterexample, `make runtests` shall execute that oracle as a blocking gate.

# #Compact Root-Scoped Data Edits

- [x] **MCP-OP-EDIT-001**: When one compact literal edit names an explicit non-empty `files` array and `within.root` is true, clj-surgeon shall apply the exact `from` to `to` replacement with the declared match count in every file as one frozen failure-atomic transaction.
- [x] **MCP-OP-EDIT-002**: When a compact literal edit targets an `.edn` file, clj-surgeon shall require root scope and refuse namespace ownership, named-form ownership, and owner deletion before writing.
- [x] **MCP-OP-EDIT-003**: If a grouped compact edit repeats a file, combines `file` with `files`, omits both, uses grouped files outside root scope, or fails its per-file cardinality, clj-surgeon shall refuse the complete request without changing any source.
- [x] **MCP-OP-EDIT-004**: When a root-scoped EDN edit succeeds, clj-surgeon shall parse and read back every future file and preserve all bytes outside the exact replaced subtrees, including comments and metadata.
- [x] **MCP-OP-EDIT-005**: When a compact Clojure edit uses `within.namespace=true`, clj-surgeon shall resolve the file's unique namespace form without requiring the caller to repeat its name, and shall refuse before writing if that owner is not unique.

# #Tolerant Direct-Change Compilation

- [x] **MCP-OP-EDIT-006**: When a direct `changes` request omits top-level aggregate `expect`, clj-surgeon shall derive exact `changes`, `edits`, and distinct `files` counts from the required per-change guards ; when a caller supplies redundant aggregate counts, the compiler shall report and ignore disagreement without weakening any per-change guard.
- [x] **MCP-OP-EDIT-007**: When one `insert_before` or `insert_after` array item contains several complete Clojure forms, clj-surgeon shall deterministically split and insert them in source order ; malformed syntax or detached comments shall still refuse before write at the exact array-item path.
- [x] **MCP-OP-EDIT-008**: The public direct-change description shall state that packed complete forms are accepted, aggregate expectations are optional derived bookkeeping, and callers shall omit `verify` unless the user or repository explicitly requests a configured transaction profile.
- [x] **MCP-OP-EDIT-009**: The public contract shall state that top-level `edits` and `changes` are mutually exclusive ; when one atomic decision contains any insertion, deletion, rename, map-entry insertion, or heterogeneous action, the caller shall encode every action in one `changes` array rather than combine routes.
- [x] **MCP-OP-EDIT-010**: When one packed insertion item is malformed, clj-surgeon shall refuse before write and may return a non-executable `retry_template` that preserves every other request field, replaces only the exact malformed item with a null caller-owned hole, names the hole path, publishes selector and write authority as false, and publishes no executable `next_call` ; the caller-supplied replacement shall pass ordinary validation from zero authority.

# #Injective Compact Location Normalization

- [x] **MCP-OP-EDIT-011**: When a compact Clojure edit omits `within`, the source-blind MCP schema and adapter shall preserve that omission for source-aware normalization and shall not default it to root scope ; an EDN edit shall continue to require explicit `within.root`, and an explicitly malformed or conflicting location shall refuse without normalization.
- [x] **MCP-OP-EDIT-012**: When `within.form` resolves exactly one named owner, clj-surgeon shall preserve that owner as authoritative ; only when it resolves zero named owners and the file has exactly one direct namespace owner whose parsed name exactly equals the supplied string shall clj-surgeon normalize the edit to explicit namespace scope, while duplicate named owners, zero or several namespaces, another namespace name, or reader-conditional ambiguity shall refuse before write.
- [x] **MCP-OP-EDIT-013**: When a compact Clojure edit omits `within`, identifies exactly one file, and supplies complete `from` and `to` namespace clauses with the same recognized clause kind, clj-surgeon shall normalize to explicit namespace scope only if the declared count equals the lossless `from` fingerprint count among direct children of the one namespace and that count also equals the namespace-descendant and whole-file counts ; otherwise, including nested or external lookalikes, detached comments, a stale count, or platform ambiguity, the complete request shall refuse before write.
- [x] **MCP-OP-EDIT-014**: When a compact Clojure edit omits `within`, identifies exactly one file, declares one match, and supplies complete named top-level `from` and `to` forms with the same owner kind and exact name, clj-surgeon shall normalize to explicit named-owner scope only if the frozen file contains exactly one corresponding direct owner whose complete lossless fingerprint equals `from` ; anonymous, renamed, retyped, duplicate, nested-only, reader-conditional, or stale forms shall refuse before write.
- [x] **MCP-OP-EDIT-015**: When compact location normalization succeeds, clj-surgeon shall report bounded edit identity, relation, requested location shape, and emitted explicit location without source bodies, shall compile every normalized edit against one frozen source map through the unchanged generic transaction compiler, and shall grant no partial or retry authority ; if any edit lacks an exact proof, the complete transaction shall remain source-unchanged, and generic direct `changes`, retained-basis changes, extraction, computed programs, and CLI selector semantics shall remain unchanged.
- [x] **MCP-OP-EDIT-016**: Before compact location normalization is activated, permanent witnesses shall replay all eight retained owner-table cohort calls through the real validator and compiler to the exact 51-match, nine-file capsule future hashes, shall preserve every candidate owner and declared count, and shall prove refusals for wrong or duplicate owners, zero or several namespaces, reader conditionals, mismatched clause kinds, nested and external lookalikes, anonymous or renamed owners, malformed file selectors, and stale counts.

# #Injective Compact Edit Field Normalization

- [x] **MCP-OP-EDIT-017**: When one compact edit supplies exactly one complete value pair named `from`/`to`, `old`/`new`, or `before`/`after`, clj-surgeon shall preserve the canonical pair or injectively lower the alias pair to `from`/`to` before location or source compilation, without changing either value.
- [x] **MCP-OP-EDIT-018**: When any compact edit supplies a partial pair, a cross-pair mixture, more than one complete pair, or a canonical pair plus aliases, clj-surgeon shall refuse the complete request before source read or mutation, identify the exact edit path and supplied fields, publish source unchanged and write authority false, and grant no partial normalization or retry authority.
- [x] **MCP-OP-EDIT-019**: The public editor schema shall admit only the three closed complete value-pair spellings while describing `from`/`to` as canonical ; successful alias lowering shall publish bounded requested and emitted field evidence, and a field-pair refusal shall state the exact alias mapping and direct the caller to the exposed `edit_clojure` operation rather than another tool.

# #Closed Compact Relations

- [x] **MCP-OP-EDIT-020**: When an MCP compact request supplies either `symbol_migration` or `require_change`, clj-surgeon shall require both complete closed relation objects, exact row and tuple arity, the same non-empty ordered file vector, `symbol_migration.target_alias` equal to `require_change.add.as`, unique file and migration-row identities, and no sibling request fields except `workspace_root`, `edits`, `delete_owners`, and the compact apply entrance's existing `verify` ; a missing, null, partial, unknown, mismatched, or disallowed decoded field or identity shall refuse the complete request before source capture or write authority, without claiming authority over duplicate raw JSON keys already collapsed by an upstream decoder.
- [x] **MCP-OP-EDIT-021**: When the paired relation request passes source-blind admission, Phase A shall lower every declared symbol row exactly once under `target_rule="preserve-name"` into ordinary owner-scoped compact edits, consume `symbol_migration`, and return pending `require_change` plus the complete ordered file references from generated symbol edits, normalized caller-supplied literal edits, and expanded owner deletions ; Phase A shall perform no filesystem read, canonical path resolution, owner discovery, fuzzy selection, or mutation.
- [x] **MCP-OP-EDIT-022**: When Phase A succeeds, the existing root-confined resolver shall map the complete ordered intent to one unique canonical request file universe, reject root escapes, canonical aliases, and different paired spellings of one file, and capture that universe exactly once ; against only that frozen map, Phase B shall consume `require_change` and emit one complete namespace-scoped clause `from`/`to` edit with `matches=1` per relation file by replacing the sole removed direct libspec with the target, or otherwise removing the exact declared direct libspec and its immediately preceding whitespace-and-comma separator when non-first or its immediately following whitespace-and-comma separator when first and appending `[add.lib :as add.as]` with the last survivor's exact whitespace-and-comma separator, while preserving every unrelated byte. A missing or duplicate removal, target lib or alias already present, add/removal pairs that are not distinct, removal using the target alias, unsupported reader conditional, comment-bearing or ambiguous layout, file-universe drift, Phase B widening, reread, or second capture shall refuse before mutation.
- [x] **MCP-OP-EDIT-023**: When relation lowering succeeds, clj-surgeon shall combine the generated symbol and namespace edits with allowed literal edits and owner deletions through the existing compact-location normalizer and canonical transaction compiler ; every generated and supplied span shall remain disjoint and within the existing request budgets, and any overlap, no-op, stale snapshot, compile failure, verification failure, or rollback failure shall preserve the existing complete-transaction refusal, undo, and recovery laws without partial authority.
- [x] **MCP-OP-EDIT-024**: When either `edit_clojure` or the compact `edits` branch of `apply_clojure_changes` processes a closed relation pair, both entrances shall expose the same relation fields and, on success, publish the complete closed `compact_relation_normalization` keys `version`, `relations`, `target_rule`, `files`, `migration_rows`, `require_files`, `literal_edits`, `deleted_owners`, `declared_matches`, `expanded_edits`, and `edit_ids`, while existing transaction evidence retains ownership of source and future hashes. A relation-admission, path-resolution, require-lowering, or relation-composition refusal shall respectively publish `invalid-compact-relation`, `compact-relation-path-conflict`, `require-change-unprovable`, or `compact-relation-overlap`, one bounded top-level `error`, a closed `compact_relation_diagnostic` with the matching `failed_stage` and optional closed `path= {field,file_index?,row_index?}` whose indexes are zero-based and which is omitted when no single request location owns the failure, `mutation_attempted=false`, `write_authority=false`, and `next_action=correct_request`, with no source body, generated partial request, executable retry, or terminal response ; delegated compact, location, transaction, verification, and rollback outcomes shall retain their existing evidence and error authority and omit the relation diagnostic. Relation lowering shall grant no write or verification authority, and only `apply_clojure_changes` shall retain its existing verifier selection.
- [x] **MCP-OP-EDIT-025**: Before closed compact relations are promoted, permanent witnesses shall prove the retained 51-match, nine-file relation corpus lowers to the exact normalized-flat canonical effect identity and future hashes and shall prove relation-absent flat compact edits, generic changes, programs, retained basis, extraction and planning, CLI, and unsupported CLJC routes never invoke relation lowering. One new immutable same-candidate real-mutation cohort, which shall neither rescore nor splice any retained attempt, shall give normalized-flat `N` and relation `R` the identical relation-capable `apply_clojure_changes` surface, task, model, effort, fixture, project-owned exact verifier, scorer, and canonical-effect law in serial `N R R N` then `R N N R` blocks ; each run shall make exactly one compact `apply_clojure_changes` call with `verify="exact"`, shall retain every post-launch attempt, and shall fail on any missing, incorrect, representation-nonadherent, route-nonadherent, retried, unverified, or task-incomplete run. Block one shall authorize block two only when 4/4 runs are admitted, `R` median `T_emit` is at least 20 percent faster, and `R` median `T_complete_verified` is at least 15 percent faster. The cohort shall not grant verifier selection to `edit_clojure`. It shall promote only when median `T_emit`, measured from turn start through the complete tool-argument event, makes `R` at least 20 percent faster than `N` in each block and pooled, when median `T_complete_verified`, measured from turn start through the completed final response after exact first-call verification, makes `R` lower in each block and at least 20 percent faster pooled, and when `T_apply_verified`, measured through the exact MCP verification completion, remains diagnostic rather than a substitute outcome. Payload-byte reduction alone shall grant no promotion authority.
- [x] **MCP-OP-EDIT-026**: When the closed compact relation parser reads any public field, it shall use closed lexical recognition, shall never evaluate the input, and shall produce no output for a payload that contains reader-evaluation syntax.
- [x] **MCP-OP-EDIT-027**: When the closed compact relation parser classifies symbol tokens, it shall treat `nil`, `true`, and `false` as Clojure literals and shall never admit them as namespace, alias, owner, or migration symbols.
- [x] **MCP-OP-EDIT-028**: When a compact MCP transaction has passed path confinement, exact guard resolution, complete generic compilation, and disjointness proof, clj-surgeon shall derive one versioned canonical effect projection from normalized project-relative files, complete source and result hashes, resolved structural addresses, resolved insert/delete/replace kinds, and the complete exact before and after strings without parsing, formatting, fingerprinting, truncation, or hash substitution inside the projection ; it shall order files and effects only after that proof and shall publish only the closed `canonical_effect_identity={version,sha256,files,effects}` summary without source bodies, replacements, absolute paths, request IDs, receipt paths, or receipt hashes.
- [x] **MCP-OP-EDIT-029**: When two complete compact requests compile against the same frozen source to the same multiset of exact proven-disjoint effects, every caller-order permutation shall produce the same canonical effect projection, SHA-256, future hashes, read-back hashes, file count, and effect count while submitted order, positional diagnostics, generated IDs, receipt vectors, receipt bytes, receipt hashes, and inverse order remain existing provenance ; when any permutation contains an identical or intersecting span, parent and nested edit, deletion containing an edit, same-boundary insertions, missing exact guard, or a transformation that would require a sibling future, the complete request shall refuse before future source, identity, or write authority.
- [x] **MCP-OP-EDIT-030**: When `edit_clojure` or the compact `edits` branch of `apply_clojure_changes` succeeds, it shall project the canonical effect identity derived by the common transaction compiler, including for generated closed-relation edits, without using that identity as receipt, retry, write, verification, or rollback authority ; generic `changes`, programs, extraction, retained basis, planning, CLI, and refused transactions shall preserve their existing result shapes and shall not publish the compact identity in the first slice.
- [x] **MCP-OP-EDIT-031**: When an `edit_clojure` request supplies `create_files`, clj-surgeon shall compile every `{file, content}` pair against the same frozen snapshot as `edits`, `programs`, and `delete_owners`, shall refuse the complete transaction with a typed refusal naming the offending project-relative path when a target path is not a project-relative `.clj`, `.cljs`, `.cljc`, or `.edn` path, escapes the project root, is repeated, or already exists, or when its content does not parse ; it shall admit a create-only transaction, shall write created content verbatim only after every edit has committed and read back, shall remove every file and directory it created when any later stage fails (including receipt-publication failure), and shall publish created files in `read_back_hashes` with a `created` count and a receipt whose inverse deletes them.
- [x] **MCP-OP-EDIT-033**: Until versioned projection work is approved, when a successful `edit_clojure` request contains `create_files`, clj-surgeon shall suppress `canonical_effect_identity` in the terminal receipt. Suppression is intentional and visible: success shall include `canonical_effect_identity` absent and `canonical_effect_identity_suppressed_reason="create-files-present"` until a future versioned identity contract is ratified.
- [x] **MCP-OP-EDIT-034**: For mixed and create-only transactions, if publication to the public receipt channel fails after file writes, clj-surgeon shall atomically rollback all successful edits and file creations, remove created files and all created directories that were newly introduced by the request, and return a typed recovery-required outcome rather than claiming normal completion.
- [x] **MCP-OP-EDIT-035**: After conflict checks and sibling edit commits, clj-surgeon shall create each new file with an atomic create-if-absent publication primitive such that a target path that appears between planning and publish causes a refusal and preserves existing foreign content.
- [x] **MCP-OP-EDIT-036**: Before each create-if-absent publication, clj-surgeon shall revalidate every planned ancestor directory without following newly introduced links (NIO no-follow semantics). Any ancestor that did not exist at planning time, but appears as a symlink, mount hop, or other path that breaks real-path confinement to `workspace_root` shall refuse before any sibling mutation remains committed.
- [x] **MCP-OP-EDIT-032**: When one MCP session commits an `edit_clojure` transaction whose only supplied verb is `create_files`, and that session's immediately previous committed transaction in the same `workspace_root` and inside a ten-minute memo window supplied only edits-side verbs, or the mirror order, clj-surgeon shall publish a `combinable_note` naming the prior `receipt_hash` and stating that one atomic call carrying both edits and `create_files` would have produced one receipt with mutual rollback ; it shall publish no note for a mixed transaction, a repeated shape, a different workspace root, an expired memo, a different session, a preview, or a refused transaction, shall forget the memo when a refusal intervenes, shall bound the memo store and evict the oldest session, shall argue only atomicity and never payload size, and shall never alter `ok`, `committed`, or any other published field.

# #Extraction Planning

- [x] **MCP-OP-PLAN-001**: When `inspect_clojure` receives a valid `plan-extraction` mission, clj-surgeon shall compile the result through the same pure extraction planner used by execution and shall not write or retain mutation authority.
- [x] **MCP-OP-PLAN-002**: When extraction planning succeeds, clj-surgeon shall return the complete bounded structural caller and quoted-Var evidence, exact returned and omitted counts, and no private future-source fields.
- [x] **MCP-OP-PLAN-003**: When extraction planning succeeds, clj-surgeon shall return one ready-to-fill `apply_clojure_changes` call containing the exact planned forms, destination, require policy, workspace root, and frozen source hash while leaving semantic caller decisions to the caller.
- [x] **MCP-OP-PLAN-004**: If a plan-followed extraction supplies a source hash that differs from the executor's fresh source snapshot, clj-surgeon shall refuse before changing any file.
- [x] **MCP-OP-PLAN-005**: When extraction omits aggregate expectations, clj-surgeon shall derive them from the exact forms, guarded caller edits, and affected files ; when explicit expectations are supplied, they remain authoritative and a mismatch refuses.
- [x] **MCP-OP-PLAN-006**: When a remaining source owner will call a moved private form through the destination namespace, extraction planning shall publish that exact form as a required visibility change and shall include it in the snapshot-bound next call without writing source.
- [x] **MCP-OP-PLAN-007**: When extraction apply receives `public_forms`, clj-surgeon shall require every mechanically necessary moved private form, refuse unmoved, already-public, or unsupported declarations, and apply each supported visibility change inside the same parsed, read-back-verified atomic transaction.
- [x] **MCP-OP-PLAN-008**: When extraction apply omits `public_forms`, `caller_changes`, `ignored_caller_files`, and aggregate expectations, and the complete frozen workspace proves that no caller decision remains, clj-surgeon shall derive the required visibility changes and exact counts and commit through the existing extraction transaction in the same request.
- [x] **MCP-OP-PLAN-009**: When extraction apply omits caller decisions and the complete frozen workspace contains any structural or quoted-Var caller candidate, clj-surgeon shall refuse before writing and return the completed snapshot-bound plan plus an exact `genuine_unknowns` vector ; omission shall never account for a discovered caller.
- [x] **MCP-OP-PLAN-010**: When extraction apply explicitly supplies `public_forms` or aggregate expectations, those values shall remain authoritative ; an explicit empty visibility decision or mismatched exact count shall refuse rather than be replaced by mechanical derivation.

# #Exact Repository Verification

These requirements define the project-owned exact-verifier fusion contract.

- [x] **MCP-OP-VERIFY-001**: When an apply request selects `verify="exact"`, clj-surgeon shall resolve only a project-owned `"exact"` profile whose acceptance is `:exact-exit` ; if that profile is absent, process-owned, malformed, or has another acceptance policy, clj-surgeon shall refuse before changing source.
- [x] **MCP-OP-VERIFY-002**: When a project exact profile is validated, clj-surgeon shall require exactly one non-empty string argument vector, no `{files}` placeholder, no hot or cold verifier, and an explicit timeout from 1 through 120000 milliseconds inclusive ; absence or a value outside that range shall refuse before changing source.
- [x] **MCP-OP-VERIFY-003**: When the exact verifier executes, clj-surgeon shall resolve only its executable, preserve every remaining declared argument and its order, use the canonical project root as cwd, inherit the documented server environment with the paved PATH adjustment, and shall not invoke a shell or claim complete environment identity with an external login shell.
- [x] **MCP-OP-VERIFY-004**: When a clj-kondo exact-exit profile executes, clj-surgeon shall not capture or compare a diagnostic baseline and shall not add cache, output, file-scope, or fail-level arguments.
- [x] **MCP-OP-VERIFY-005**: When the exact verifier exits zero after candidate read-back, clj-surgeon shall retain the complete transaction and inverse receipt and return terminal verification evidence containing the project profile name, acceptance policy, stable normalized profile-definition SHA-256, cwd, resolved argv, exit, elapsed time, complete captured-output byte count and hash, and visible-output truncation state ; the selected in-memory profile shall remain execution authority if its project file changes later.
- [x] **MCP-OP-VERIFY-006**: When the exact verifier completes with an ordinary nonzero exit, clj-surgeon shall undo the complete transaction and return the exit, bounded aggregated diagnostics, rollback evidence, and `source_unchanged=true` only when undo read-back succeeds.
- [x] **MCP-OP-VERIFY-007**: If the exact verifier times out, cannot launch, or terminates with a crash-or-signal-style exit, clj-surgeon shall classify the verification as unverified, undo the complete transaction, and return the distinct process outcome plus bounded aggregated diagnostics without claiming an operating-system signal from exit status alone.
- [x] **MCP-OP-VERIFY-008**: If rollback after any exact-verifier non-pass cannot prove restoration of every original and created path, clj-surgeon shall report recovery required and shall not claim `source_unchanged=true`.
- [x] **MCP-OP-VERIFY-009**: When exact verification fails or is unverified, clj-surgeon shall neither auto-fix nor recommend a blind retry ; its remedy shall require correction of the deterministic diagnostics or restoration of verifier authority before a new guarded request.
- [x] **MCP-OP-VERIFY-010**: Before exact-verifier fusion is activated, permanent witnesses shall prove equivalence with the declared external command for canonical cwd, resolved executable, remaining argument order, exit acceptance, and diagnostic meaning across a warning-bearing pass, ordinary lint failure, missing authority, timeout, crash-or-signal-style exit, staged-byte visibility, and complete rollback ; each invocation shall publish its own complete captured-output byte count and hash without requiring identical bytes when verifier output contains nondeterministic timing text, and witnesses shall not claim complete environment identity.

# #Host-Wide Analyzer Admission

- [x] **MCP-OP-ANALYZER-001**: When any Surgeon-owned entrance launches a command whose executable basename is `clj-kondo`, clj-surgeon shall first acquire the shared host admission lock and shall admit at most one such analyzer across threads, JVMs, and repositories.
- [x] **MCP-OP-ANALYZER-002**: When clj-kondo admission waits, lock wait and analyzer execution shall share the caller's existing deadline ; if admission expires, clj-surgeon shall launch no analyzer child and shall report unavailable analyzer authority rather than a semantic diagnostic.
- [x] **MCP-OP-ANALYZER-003**: When admission succeeds, the gate shall make the record-lock descriptor inheritable and exec the resolved analyzer so that the analyzer PID owns authority for its complete lifetime ; clj-surgeon shall record that PID, canonical command CWD, and start time as bounded diagnostic evidence, stale owner text shall grant no authority, and analyzer death shall release the operating-system lock without cleanup by another caller.
- [x] **MCP-OP-ANALYZER-004**: If exact or diagnostic verification cannot obtain clj-kondo admission, the mutation shall follow the existing unverified-verification and rollback law and shall not classify resource unavailability as an ordinary clj-kondo finding.
- [x] **MCP-OP-ANALYZER-005**: Before host-wide admission is installed, permanent witnesses shall prove non-overlap within one JVM and across two processes, bounded waiting, owner-death release, no launch after admission timeout, shared deadline accounting, non-clj-kondo bypass, and compatibility between a JVM-launched gate and the installed direct-shell entrance, including PATH shadowing by that entrance.
- [ ] **MCP-OP-ANALYZER-006**: When a fresh flight-recorder sample is red or critical, or current normalized one-minute load meets the red threshold, the gate shall return typed unavailable analyzer authority before waiting, while waiting, or after lock acquisition, shall launch no analyzer child, and shall record bounded pressure, entrance, scope, CWD, and wait evidence without claiming analyzer causality.
- [x] **MCP-OP-ANALYZER-007**: When analyzer evidence compiles a source mutation, all required analysis shall complete before the first write ; execution shall use exact owners from that frozen plan and shall not reacquire analyzer authority after partial mutation.
- [x] **MCP-OP-ANALYZER-008**: The everyday test runner shall use normalized provenance-bearing analysis fixtures and fake boundary analyzers, while one mandatory sequential analyzer-contract target shall retain real forward-reference, binding-analysis, batched candidate-lint, and diagnostic baseline/future witnesses ; the complete milestone suite shall launch no more than five real analyzers.
- [x] **MCP-OP-ANALYZER-009**: The repository-owned analyzer contract runner may use one internal test-mission lease over the existing physical analyzer gate only when exact owner PID, canonical CWD, scope/profile hash, five-launch count, and five-minute time budget are bounded ; every child shall release admission, each subsequent child shall require a fresh pressure observation taken after the previous child exits, and an interactive waiter shall run before the next mission child. A lease shall never override pressure and shall not be mintable by an MCP request or analyzer command.

# #Exact Terminal Response

- [x] **MCP-OP-RELAY-001**: When a normalized apply result proves a committed mutation, complete whole-file read-back and inverse receipt evidence, `verification_complete=true`, `next_action=none`, and a project-owned `exact` profile with `exact-exit`, process outcome `pass`, and exit zero, clj-surgeon shall add the constant `terminal_response` value `Done — changes committed and exact verification completed.`
- [x] **MCP-OP-RELAY-002**: When any terminal-response eligibility evidence is missing, malformed, or inconsistent, or when the outcome is non-exact success, pending, refused, failed, rolled back, recovery-required, timed out, launch-failed, crash-style, or unverified, clj-surgeon shall omit `terminal_response`, preserve the existing outcome and diagnostics, and the total projector shall not throw.
- [x] **MCP-OP-RELAY-003**: When `terminal_response` is present, the apply output schema shall expose it as an optional string, structured content shall contain it, and visible content shall contain the identical value exactly once while preserving the existing elapsed time, warnings, and terminal evidence ; the response shall interpolate no request, path, source, diagnostic, verifier-output, receipt, or project-controlled value.
- [x] **MCP-OP-RELAY-004**: Agent routing shall state that `next_action=none` and `terminal_response` describe only the completed mutation and never prove that the complete user request is finished ; a caller shall return `terminal_response` exactly without rereading, reverifying, or adding a second summary only when the mutation completes all remaining user-requested work, and otherwise shall treat it as terminal evidence for that operation and continue.
- [x] **MCP-OP-RELAY-005**: Before publication, a counterbalanced clean-context product cohort with no benchmark-supplied success response shall remain semantically correct and one-shot, shall return assistant text equal to `terminal_response`, shall reduce median receipt interpretation relative to its contemporaneous paired pre-product control, and shall complete every promoted terminal arm in no more than 24.456 seconds.

# #Read Selector Recovery

- [x] **MCP-OP-READ-DIAG-001**: When a `forms` request cannot select each requested owner exactly, clj-surgeon shall report the failed stage, request identity, file, and each failed owner. It shall include failure kinds, exact match counts, available-owner count, source hash, and bounded-presentation counts without source bodies.
- [x] **MCP-OP-READ-DIAG-002**: When clj-surgeon summarizes a selector refusal, it shall name the failed request, file, and owner and disclose hypothesis truncation. It shall state that listed owners are real snapshot evidence, ranking is non-authoritative, semantic selection among listed owners is allowed, and the exact retry verifies the selection. It shall label the first suggestion as a hypothesis only and require the caller to choose one exact owner and retry.
- [x] **MCP-OP-READ-DIAG-003**: When the complete name-only owner vector fits the public result budget, a selector refusal shall return every unique available owner in deterministic order. Otherwise, it shall return a bounded prefix and exact returned and omitted counts.
- [x] **MCP-OP-READ-HYP-001**: When selector recovery ranks possible owners, clj-surgeon shall rank the complete available-owner universe independently for each failed owner and publish each returned candidate with its rank, evidence basis, and `authority=false`.
- [x] **MCP-OP-READ-HYP-002**: When the hypothesis presentation exceeds its bound, clj-surgeon shall report available, returned, and omitted counts. It shall not use presentation evidence as selection authority.
- [x] **MCP-OP-READ-PARITY-001**: When the transport-neutral exact-form selector refuses a missing or ambiguous owner, the CLI and MCP projections shall expose the same complete bounded owner vocabulary and non-authoritative per-owner hypotheses without source bodies.

# #Positional Mutation Authority

- [x] **MCP-OP-POS-AUTH-001**: When CLI `:edit` receives `:expect`, the compiled query shall start with exactly one caller-visible named top-level owner step `[:form NAME]` or `[:form NAME PLATFORM]` before source or plan I/O can occur.
- [x] **MCP-OP-POS-AUTH-002**: When a direct CLI edit starts with a line, file-wide match, navigation, ordinal, index, or any root other than `[:form NAME]`, the CLI shall refuse before mutation with error type `:positional-mutation-authority-refused`, source state `:unchanged`, the supplied first step, and instructions to name the owner or use the reviewed plan route.
- [x] **MCP-OP-POS-AUTH-003**: When two owners contain the same expected subtree and a wrong-but-in-range line selects the second owner, the direct edit shall leave the complete file byte-identical and shall not create or change a plan artifact.
- [x] **MCP-OP-POS-AUTH-004**: When a direct edit starts with an unambiguous named owner and satisfies all existing selection and expectation guards, the operation shall preserve the existing atomic write and verification behavior.
- [x] **MCP-OP-POS-AUTH-005**: While a CLI lens request is read-only or plan-only, it shall retain existing line, navigation, span, partition, range, and address behavior because those requests do not directly mutate source.
- [x] **MCP-OP-POS-AUTH-006**: When `:replace-subform!` applies a reviewed plan, it shall continue to require the plan's exact source and result hashes; callers shall not gain a public raw line, ordinal, index, or address input.
- [x] **MCP-OP-POS-AUTH-007**: Positional values emitted as diagnostics, receipts, ranges, relation `file_index`, or relation `row_index` shall remain evidence and shall not become mutation input authority.
- [x] **MCP-OP-POS-AUTH-008**: The public-operation authority inventory shall fail if any direct mutation entrance accepts a caller-supplied line, ordinal, index, or positional coordinate as the subject identity.
- [x] **MCP-OP-POS-AUTH-009**: CLI help for direct `:edit` shall teach named-owner authority and shall not advertise a line-rooted one-call mutation example.
- [x] **MCP-OP-POS-AUTH-010**: The requirements registry shall link the executable duplicate-owner and wrong-file falsifiers that demonstrate why content, count, parse, and read-back guards cannot recover caller intent after a positional subject is lowered.

# #Deferred Read Mission Surface

- [D] **MCP-OP-READ-AUTH-001**: If one declared exact relation over the complete frozen candidate universe proves one correction, clj-surgeon shall publish its inputs, owner, cardinality, and snapshot evidence as authority. Otherwise, it shall publish no authority.
- [x] **MCP-OP-READ-GUARD-001**: When an inspect request supplies frozen file-hash guards, clj-surgeon shall capture the union of requested and guard-only files once and compare every canonical snapshot with its declared hash before request evaluation. Every requested file shall be guarded ; guard-only sibling files are allowed. A missing, changed, unreadable, path-invalid, or canonically aliased guard shall refuse the complete read at the snapshot stage with no results, continuation, source body, or next call.
- [D] **MCP-OP-READ-RETRY-001**: When one selector failure has exact authority and no other request fails, clj-surgeon shall return one schema-valid next call. It shall change only the proved selector and bind every requested file to its frozen hash.
- [D] **MCP-OP-READ-RETRY-002**: If correction authority is absent, non-unique, stale, or accompanied by another failure, clj-surgeon shall omit the executable next call. It shall keep `ok=false` and `read_complete=false` and return no ordinary successful results.
- [D] **MCP-OP-READ-RESOLVE-001**: When one explicit clue resolves exactly one owner in a frozen snapshot, clj-surgeon shall return that owner and its proof trace. Exact clues are literals, containing lines, declared aliases, or fully qualified owners.
- [D] **MCP-OP-READ-RESOLVE-002**: If an explicit resolution clue matches zero or multiple owners, clj-surgeon shall refuse without choosing an owner.
- [x] **MCP-OP-READ-CONT-001**: When a selector-local failure interrupts a batch after one or more complete sibling requests, clj-surgeon shall preserve those ordered sibling results and guards for every original request file in an inline snapshot continuation outside ordinary successful results. The refusal shall remain `ok=false` and `read_complete=false`, shall publish selector and write authority as false, and shall name completed and pending request IDs. It shall publish a non-executable retry template containing the canonical workspace root, unresolved suffix, mechanically correct aggregate expectation, every guard, and only explicit null selector holes with authority false. The caller may fill only those holes and retry ; clj-surgeon shall recheck guard-only completed-sibling files before evaluating the retry.
- [x] **MCP-OP-READ-CONT-002**: If no complete sibling precedes the selector failure, or if schema, path, parse, snapshot, cardinality, guard, or output-budget validation fails, clj-surgeon shall return no continuation or partial successful evidence. A continuation shall publish no executable `next_call` ; later reads do not retroactively make the original batch complete.
- [D] **MCP-OP-READ-MISSION-001**: When a caller supplies a declarative read-question graph, clj-surgeon shall reuse frozen snapshots and owner selections while enforcing the declared evidence budget.
- [D] **MCP-OP-READ-MISSION-002**: When a declarative read mission completes, clj-surgeon shall return guard-ready source anchors without granting write authority or inventing replacement text.

# #Misreadings and Boundaries

| Intent | Plausible wrong reading to prevent | Boundary examples |
|---|---|---|
| `MCP-OP-RESULT-001` | Timing is required only for mutations because reads are cheap. | Empty read ; metadata-only read; preview; committed edit; verification-pending edit. |
| `MCP-OP-RESULT-002` | A fast refusal needs no timing, or failures should use only MCP transport errors. | Invalid arguments ; stale source; count mismatch; unknown verification job; workspace mismatch. |
| `MCP-OP-RESULT-003` | The shared finalizer may normalize operation-specific fields while it already owns the result. | Nested maps, false and nil values, existing phase-specific timings, operation-specific next actions. |
| `MCP-OP-RESULT-004` | Adding common evidence may normalize a typed refusal into a transport error or make every result look successful. | Successful read ; typed validation refusal; stale-source refusal; verification failure. |
| `MCP-OP-RESULT-005` | Clamp a broken clock to zero or stringify a non-map result so the caller receives something. | Negative delta ; NaN; positive infinity; nil, vector, or string result. |
| `MCP-OP-RESULT-006` | Publish structured content first and tolerate a missing summary, or return partially serialized evidence. | Summary exception ; JSON encoding exception; callback must not observe half-built values. |
| `MCP-OP-TIME-001` | Start timing after validation, thereby hiding expensive rejected requests. | Large valid request ; large invalid request; bounded job enqueue; verification lookup. |
| `MCP-OP-TIME-002` | Include JSON serialization or network delivery and call the value server execution time. | Slow callback ; large structured result; disconnected client; caller scheduling delay. |
| `MCP-OP-TIME-003` | Re-measure during summary creation or use the process locale. | Locale with decimal comma ; values rounding to zero; request and job values that round identically. |
| `MCP-OP-TIME-004` | Preserve inspect's narrower clock as the public value because callers already see it, leaving tools with different elapsed boundaries. | Existing inspect execution timer ; telemetry consumer; no narrower consumer; asynchronous job timer. |
| `MCP-OP-SCHEMA-001` | Runtime output is enough even when clients cannot discover the field from the schema. | Each current tool ; a newly registered tool; a tool with a specialized output schema. |
| `MCP-OP-ASYNC-001` | Report elapsed job time so far for a pending job. | Launch-pending ; inspect-pending; job finishes immediately after the state snapshot. |
| `MCP-OP-ASYNC-002` | Replace request time with job time after completion, or report only one unlabeled duration. | Completed success ; verification failure; background exception after execution begins. |
| `MCP-OP-ASYNC-003` | Positional order distinguishes the two clocks without labels. | Equal rounded values ; reordered summary details; localized surrounding prose. |
| `MCP-OP-ASYNC-004` | Fabricate `job_elapsed_ms: 0` when no owned execution was observed. | Unknown ID ; expired record; wrong workspace; refusal before execution. |
| `MCP-OP-ASYNC-005` | Merge fields from two job reads to return the newest possible answer. | Pending-to-complete race ; completion-to-expiration race; retry during lookup. |
| `MCP-OP-COVERAGE-001` | A hand-written list of today's four tools is equivalent to the live registry. | Added tool ; renamed tool; deleted tool; alternate registration path. |
| `MCP-OP-COVERAGE-002` | One happy path and one refusal prove every public mode, or tests may declare the same incomplete mode list they witness. | Inspect read, prepared basis, pending/completed verification ; transform preview/commit; edit verification modes. |
| `MCP-OP-TRACE-001` | An active-gap spec can land without a red witness because its implementation has not started. | Missing direct test ; test exists without annotation; deferred intent. |
| `MCP-OP-TRACE-002` | A plausible-looking annotation may introduce a new intent without design review. | Typo ; retired ID; ID from another leaf; code-only or test-only invention. |
| `MCP-OP-TRACE-003` | Marking a spec implemented is documentation enough even when code or test linkage disappeared. | Missing code annotation ; missing direct test; helper-only annotation. |
| `MCP-OP-TRACE-004` | Deferred intent must carry placeholder code or a skipped test to satisfy traceability. | No witnesses ; accidental witness to deferred ID; transition from deferred to active gap. |
| `MCP-OP-ORACLE-001` | Keeping a Prolog file in the repository is sufficient even if the normal suite never runs it. | Missing `swipl` ; expected-fail case begins succeeding; oracle command exits nonzero. |
| `MCP-OP-EDIT-011` | Omitted `within` means root scope, or the JSON adapter may choose a location before source is frozen. | Clojure omission ; EDN omission; explicit malformed `within`; adapter output before source capture. |
| `MCP-OP-EDIT-012` | An exact namespace-name match may override an existing named owner, or lexical similarity is close enough. | One named owner ; duplicate named owners; exact unique namespace; wrong namespace; one-character typo. |
| `MCP-OP-EDIT-013` | A namespace-looking list anywhere under `ns` proves clause ownership, or a singleton file list alone authorizes inference. | Direct clause ; nested quoted clause; identical clause outside `ns`; mismatched clause kind; stale count; multiple files. |
| `MCP-OP-EDIT-014` | Matching owner kind and name are sufficient even when the old body is stale, or a nested quoted definition is a top-level owner. | Whole-owner fingerprint match ; body drift; metadata/comment drift; duplicate owner; nested lookalike; renamed replacement. |
| `MCP-OP-EDIT-015` | Successful sibling normalization may partially authorize a batch, or the generic CLI/direct selector may inherit the fallback. | Mixed proven/unproved edits ; generic `changes`; CLI `:forms`; no source in evidence; one frozen source map. |
| `MCP-OP-EDIT-016` | Synthetic happy paths are enough, or semantic equality may replace exact future-hash parity for the motivating cohort. | Eight retained calls ; owner-table expansion; 51 matches; nine files; exact future hashes; every falsifier family. |
| `MCP-OP-EDIT-017` | Familiar edit-field aliases require another model turn even when their mapping is exact and injective. | Canonical pair ; old/new; before/after; exact value preservation; canonical semantic hash. |
| `MCP-OP-EDIT-018` | Matching values make duplicate or mixed field pairs safe, or one valid sibling may authorize partial work. | All 64 field subsets ; equal duplicate values; one bad sibling; pre-source refusal evidence. |
| `MCP-OP-EDIT-019` | Generic unknown-field prose is sufficient, or an edit-only caller should be redirected to a heavier tool. | Public schema ; structured normalization evidence; exact mapping; edit_clojure-only remedy. |
| `MCP-OP-EDIT-020` | One relation object can stand alone, ordered file-set equality may be inferred after reading source, or an unknown field is harmless because the generic compiler will ignore it. | Missing pair ; null member; reordered files; duplicate row key; unknown nested key; relation mixed with a forbidden compact field. |
| `MCP-OP-EDIT-021` | Source-blind lowering may resolve paths or inspect owners to make the request more convenient, or it may leave relation fields for a later adapter to reinterpret. | Symlink spelling ; missing file; typo-like owner; repeated owner; exact preserve-name rows; consumed relation evidence. |
| `MCP-OP-EDIT-022` | Phase B may reread a file, widen the declared universe, guess which require clause to change, or treat a comment-bearing clause as an ordinary libspec list. | Canonical alias collision ; duplicate removal; target already required; reader conditional; comments between libspecs; changed file after capture. |
| `MCP-OP-EDIT-023` | Generated edits may bypass generic span accounting because they came from a trusted relation, or one safe generated edit may survive a sibling failure. | Generated/generated overlap ; generated/literal overlap; no-op replacement; stale snapshot; verifier rollback; recovery-required undo. |
| `MCP-OP-EDIT-024` | Sharing a request language requires sharing verifier policy, or successful normalization itself grants write authority. | `edit_clojure` relation success ; compact apply with exact verifier; relation refusal; evidence counts; unchanged generic and extraction routes. |
| `MCP-OP-EDIT-025` | Fewer JSON bytes prove the relation is faster, one pooled average may hide a losing block, or capture-only correctness may substitute for a real verified mutation. | Exact 51/9 corpus ; same public surface; two counterbalanced blocks; per-block emission gate; pooled verified wall; non-relation throw spy. |
| `MCP-OP-EDIT-026` | A parser may call the Clojure reader because the surrounding request will refuse unsafe syntax later. | `#=` in migration source ; `#=` in require lib ; no stdout or side effect. |
| `MCP-OP-EDIT-027` | Every lexically symbol-like token, including `nil`, `true`, and `false`, is eligible for migration. | Reserved literal in source ; target alias ; require lib. |
| `MCP-OP-EDIT-028` | Sorting request rows before source resolution is equivalent to canonicalizing proven effects, or hashes of normalized forms are lossless enough. | Exact before/after bytes ; source/result hashes ; outside-root file ; omitted address ; no public source body. |
| `MCP-OP-EDIT-029` | One successful permutation proves all orders commute, or overlap can be deduplicated after sorting. | Six and twenty-four permutation matrices ; same span ; parent/nested ; deletion/inside edit ; same-gap insertions ; non-cascading sequence. |
| `MCP-OP-EDIT-030` | Canonical effect SHA may replace a receipt hash, authorize retry, or silently become the identity for every transaction route. | Compact editor success ; compact apply exact verification ; relation parity ; generic/program/extraction/basis/CLI absence ; undo with distinct receipt hashes. |
| `MCP-OP-EDIT-031` | Creation is a separate side effect that may be written eagerly, a create-only request is empty work, or an existing path can be overwritten because the caller supplied content. | Create-only `.clj` and `.edn` ; create with a sibling edit ; existing target with an unapplied sibling edit ; unparsable content ; failed sibling guard ; absolute, traversal, wrong-extension, and duplicate paths ; receipt creation record ; injected write failure rollback ; undo deletes file and directories. |
| `MCP-OP-EDIT-032` | Two adjacent transactions are independent caller choices, the nudge may block or downgrade a commit, or fusing them is worth arguing as fewer payload bytes. | Both pair orders ; repeated shape ; mixed shape ; different workspace root ; expired and one-millisecond-inside memo ; refusal between ; refused transaction ; preview ; cross-session ; bounded eviction ; hint vocabulary ; real two-call handler pair. |
| `MCP-OP-EDIT-033` | Canonical identity is a pure edit projection and should have been extended to include created effects before publication. | `create-bearing-receipts-suppress-edit-only-canonical-identity` |
| `MCP-OP-EDIT-034` | Receipt publication failures can be treated as ordinary write failures and rolled back with a generic message only. | `receipt-publication-failure-rolls-back-create-only-and-mixed-effects` |
| `MCP-OP-EDIT-035` | Late file appearance is resolved through existence checks before a non-atomic write. | `atomic-create-refuses-a-file-that-appears-at-publication` |
| `MCP-OP-EDIT-036` | Ancestor confinement is enforced once during path planning. | `commit-rejects-a-planned-parent-replaced-by-a-symlink` |
| `MCP-OP-PLAN-001` | MCP should shell out to the CLI planner or retain an opaque write-capable plan. | Pure compiler parity ; source unchanged; no retained basis or mutation token. |
| `MCP-OP-PLAN-002` | A top-ranked caller sample is enough, or private future bytes may be returned because the caller already requested a plan. | Zero, one, and many callers ; quoted Vars; result budget overflow; private underscore-prefixed fields. |
| `MCP-OP-PLAN-003` | The kernel may guess caller rewrites or mark structural candidates as semantically complete. | Empty decision arrays ; exact candidate list; explicit ignored files; source hash in next call. |
| `MCP-OP-PLAN-004` | Named forms are sufficient stale guards across two calls, or a stale plan can be automatically recomputed during apply. | Source changed inside moved owner ; source changed elsewhere; destination appears after planning. |
| `MCP-OP-PLAN-005` | Derived aggregate counts weaken exact per-edit guards, or legacy explicit counts may be silently ignored. | No callers ; several caller edits; repeated caller file; explicit count too high or low. |
| `MCP-OP-PLAN-008` | A caller must invoke `plan-extraction` even when one frozen compiler snapshot proves every omitted fact. | Required private visibility with zero external callers ; omitted counts; same future sources as explicit input. |
| `MCP-OP-PLAN-009` | Empty or omitted caller arrays prove that no callers exist, or a ranked/fuzzy candidate may be ignored automatically. | One structural caller ; one quoted Var; several candidates; source unchanged and exact completed plan. |
| `MCP-OP-PLAN-010` | Mechanical derivation may overwrite a supplied empty visibility set or repair an incorrect supplied expectation. | Explicit `public_forms: []` ; exact correct expect; expect too high or low. |
| `MCP-OP-READ-DIAG-001` | One aggregate candidate list is enough even when several owners failed, or source bodies should accompany the refusal. | One missing owner ; several missing owners; ambiguous duplicate owner; successful siblings before failure. |
| `MCP-OP-READ-DIAG-002` | Structured evidence is sufficient when the visible summary says only `correct_request`. | Missing owner in a large test file ; candidate list truncated; no useful lexical hypothesis. |
| `MCP-OP-READ-DIAG-003` | A ranked list makes the complete owner vocabulary unnecessary, or returning source is required for useful evidence. | Small namespace ; semantic rename outside the top ten; repeated owner names; name-only vector over budget. |
| `MCP-OP-READ-HYP-001` | The highest-ranked owner can be selected automatically because the list is deterministic. | One-character typo ; semantic paraphrase; one candidate; tied candidates; candidate input permutation. |
| `MCP-OP-READ-HYP-002` | A top-ten presentation is the complete candidate universe, or a score gap proves intent. | Eleven or more owners ; intended owner at rank ten; intended owner outside the bound; one displayed candidate from many available owners. |

# #Deferred Surface

Transport-level exception envelopes, cancellation, deadlines, queue time
correlation IDs, internal phase telemetry, and CLI/MCP receipt convergence are
outside these requirements. They require their own reviewed intent before this
leaf expands to cover them.

Exact read correction authority, executable retries, explicit clue resolution
and declarative read missions remain deferred. Stateless hash guards and inline
successful-sibling continuation are the active bounded slice ; they preserve
proved read work without granting selector, retry, or write authority.
# Refusal Recoverability

## Owner mismatch vocabulary

- [x] **MCP-OP-OWNER-001**: **When** a write request scopes a change to a named form, defmethod
dispatch, or namespace owner and any implicated file resolves that selector to
zero or several owners, **the system shall** refuse before mutation with the
existing `change-owner-mismatch` error and a bounded `owner_diagnostic` that
names the rejected selector, every examined implicated file, each file's actual
match count, and deterministic name-and-kind-only owner candidates, including
explicit available, returned, and omitted counts.

The diagnostic shall contain no source text, current fingerprint, generated
request, retry authority, or write authority. It shall publish at most 128
candidate rows and remain subject to the ordinary result-size budget.

## Overlap containment

- [x] **MCP-OP-OWNER-002**: **When** two write intents overlap, **the system shall** refuse before
mutation with the existing `overlapping-intents` error and one closed
`containment` object that identifies the outer file, owner kind, owner name,
outer change ID, every contained conflicting change ID with kind and line
bounds, and exactly one relation from `replaced-owner-contains-edit`,
`deleted-owner-contains-replacement`, `duplicate-owner-target`, or
`same-boundary-insertion`.

The containment evidence shall contain no source text, current fingerprint,
generated request, retry authority, or write authority.

## Public commit cause type

- [x] **MCP-OP-OWNER-004**: **When** a rollback or write refusal carries an internal cause error type,
**the system shall** publish `cause_error_type` from the closed vocabulary
`source-hash-mismatch`, `read-back-hash-mismatch`,
`target-parent-create-failed`, `target-already-exists`,
`target-ancestor-changed`, `result-hash-mismatch`, `target-delete-failed`, or
`transaction-write-exception`; an unrecognized internal cause shall publish as
`transaction-write-exception`.

The public cause shall not expose exception text and shall not change success
results, the refusal error type, or next-action semantics.

## Refusal recoverability invariants

[ ] **While** any refusal above is returned, **the system shall** report
`mutation_attempted` false and `write_authority` false and shall leave every
workspace byte unchanged.

| Misreading | Permanent witness |
|---|---|
| Empty owner matches mean no useful candidates exist. | A wrong-owner write refusal names the bounded actual owner vocabulary. |
| The two change IDs in an overlap are enough to repair it. | An overlap refusal identifies outer ownership, inner changes, and their closed relation. |
| A generic transaction failure is sufficient for every create race. | The publication-race and changed-parent create probes expose distinct closed `cause_error_type` values. |
| Refusal evidence may be replayed as authority. | Refusal tests pin false mutation and write authority and unchanged bytes; no retry request or current fingerprint is emitted. |
