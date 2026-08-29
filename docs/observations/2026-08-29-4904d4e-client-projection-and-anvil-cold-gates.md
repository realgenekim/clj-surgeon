# `4904d4e` client projection and Anvil cold gates

Date: 2026-08-29

## Disposition

- **Gap 4: GO.** The exact client-visible schema proof passed.
- **Anvil cold environment: NO-GO for an unqualified `make test-fast` or
  `make mcp-test` claim.** Three environmental portability gaps prevent both
  aggregate targets from becoming green on the current image.
- **Candidate-specific ancillary gates: GO.** All five independent shell
  self-tests passed serially.

Candidate commit:
`4904d4ea52c1e1330bc9f8a04c8a5e393af9a758`.

Candidate tree:
`c47f1cce0b28696acebd29d0e66973621ea79e6e`.

Supplied binary diff SHA-256:
`790d9ae7b0f8623c5abf91b5dfea1ecdbf1937de06535186377a4c995bea1e5e`.

No model, install, reload, package installation, or shared runtime action
occurred.

## Gap 4: actual MCP to Codex

The proof ran the exact candidate in a clean detached worktree:

```text
candidate MCP tools/list
  -> MCP SDK
  -> fresh Codex enabled_tools projection
  -> Codex app-server mcpServerStatus/list
```

- The server advertised the canonical four tools.
- The Codex client exposed exactly `edit_clojure`.
- The full input schema reached Codex with no normalization.
- `within` remained optional in the per-edit shape.
- The isolated MCP used `-Xms64m -Xmx512m`, an ephemeral port, and no nREPL.
- The isolated MCP PID was gone after the proof.
- The transcript contains no model, thread, or turn request.

| Evidence | MCP advertisement | Codex client |
|---|---|---|
| full input-schema SHA-256 | `61700a7457da5e84eef49843b3b868f6ab52aba759af7c7c183b1657665664cb` | same |
| nested `within` SHA-256 | `4882d36a0b06be1e96f7a3b75840d355b79ad2ad356a3378fca4a344f8c92348` | same |
| `within` required | no | no |
| projection normalization | n/a | `none` |

Raw evidence:
`bench/results/2026-08-29-candidate-edit-client-projection-4904d4e/`.

- advertised receipt SHA-256: `66ed9f54e22fad1861b263a90381aa1248e01e29c7f1a031abf9ce77fb82f037`
- Codex registry SHA-256: `5c73e514b8c7b84551fb947fbed0dfb3861cb5abab7ba7b9893e7d8883973be7`
- verifier receipt SHA-256: `bf3354a4df9bced37c217fe9f43bbca6d34b4a2876dab92e0dc5eb9008ec22cc`
- manifest SHA-256: `502dfc65264f7a2a2702ac9eef2212a6762743bfe6ea72ce84bbb0a7412b0d4d`
- provenance SHA-256: `b8a0cc5a3ed9fc15afa7a226aab34254083c250c0b8109ece59263324656cc16`

## Exact Anvil transport

The deterministic candidate archive SHA-256 was
`f20599eed4d47fa0754211f9d2f1c2908299839bba99edc4df38f2522a66ae9c`.
Every remote runner verified it before extraction. All commands ran under
`dev-a` on `anvil-server`, strictly serially.

### `make test-fast`

Result: exit 2 after 53,593 ms; 636 tests / 5,467 assertions; zero failures and
one error; maximum RSS 218,012 KiB.

The one error is the existing
`sci-provides-pure-clojure-for-structural-computation` test. Anvil's Babashka
v1.13.219 expands `case` to `case*`, then the embedded SCI allow-list refuses
`case*`. Skiff uses Babashka v1.12.209. This is a Babashka/SCI compatibility
gap, not evidence against the compact-location candidate.

Raw manifest:
`8fd059a5aa9f930cd53ed647d1acd763e94ea2c7693e8e68c8bcc6642b2ea7cb`.

### `make mcp-test`

Result: the Makefile stopped before JVM tests after 946 ms because the Anvil
image has no `swipl`; `mcp-operation-oracle` exited 127. The local SWI-Prolog
oracle had already passed. No package was installed.

Raw manifest:
`be29cb19a2d0f5e3c53bede0037ed392637171806f39c0bc2f246a92826352fb`.

### Direct JVM body

The requested bypass of the unavailable Prolog executable ran exactly:

```text
clojure -J-Xms64m -J-Xmx512m -M:clj-surgeon/mcp-test
```

Result: 278 tests / 2,385 assertions; one failure and zero errors; exit 1 after
30,769 ms.

The sole failure hard-codes the Skiff/Homebrew analyzer path
`/opt/homebrew/bin/clj-kondo`; Anvil correctly resolved
`/usr/local/bin/clj-kondo`. This is a platform-path assertion defect. The
candidate-specific route and schema tests did not fail.

Raw manifest:
`35e11dc8ad16eec9c196915db42913eb9562fd9b764d0cae28eef63a70509787`.

### Independent ancillary gates

All five passed serially:

| Gate | Exit | Wall |
|---|---:|---:|
| `mcp-heap-config-self-test` | 0 | 16,569 ms |
| `clj-kondo-admission-path-self-test` | 0 | 2,189 ms |
| `analyzer-contract-target-self-test` | 0 | 2,891 ms |
| `cclsp-start-self-test` | 0 | 3,024 ms |
| `cclsp-client-audit-self-test` | 0 | 1,058 ms |

The cclsp start witness uses fake `curl`, `launchctl`, and `bun` executables in
a temporary directory. Its printed `:7890` URL is fixture output; it did not
touch a shared server or port.

Raw manifest:
`312d68d5bda1262ee8abc60fae55ec48410394ea591082315713b0d89c1e4c0c`.

## Recommendation

Accept `4904d4e` for gap 4. Keep the three Anvil portability defects separate:

1. Pin or make the SCI computation test compatible across supported Babashka
   versions.
2. Provision SWI-Prolog on a milestone image, or separate the locally proven
   oracle from the JVM aggregate without hiding the missing executable.
3. Replace the hard-coded Homebrew `clj-kondo` path assertion with a
   platform-neutral resolved-executable witness.

Do not weaken candidate safety criteria to make the Anvil image appear green.
