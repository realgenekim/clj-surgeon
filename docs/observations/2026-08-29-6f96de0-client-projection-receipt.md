# `6f96de0` client projection receipt

Date: 2026-08-29

## Disposition

**GO for acceptance gap 4.** This receipt does not authorize a model cohort by
itself.

Candidate commit:
`6f96de06dba56d44ddb112877a5fc9c95a570cef`.

Candidate tree:
`87344839253be20bfe9ae45aac758a6065e886f6`.

The candidate differs from the previously qualified `7bf0d3d` product only in
durable retained corpus and acceptance witnesses. The rerun independently
proved the live projection instead of inferring parity from the diff.

## Exact result

The proof ran the candidate from a clean detached worktree and observed this
chain:

```text
candidate MCP tools/list
  -> MCP SDK
  -> fresh Codex enabled_tools projection
  -> Codex app-server mcpServerStatus/list
```

- The server advertised the canonical four tools.
- The fresh Codex client exposed exactly `edit_clojure`.
- `within` was optional in each advertised and client-observed edit shape.
- The entire input schema reached Codex with `projection-normalization=none`.
- The isolated MCP used `-Xms64m -Xmx512m`, an ephemeral port, and no nREPL.
- The MCP PID was gone after the runner completed.
- No model, thread, or turn request occurred. The transcript contains only
  initialization, `mcpServerStatus/list`, and client notifications.

| Evidence | MCP advertisement | Codex client |
|---|---|---|
| visible tools | four canonical server tools | `edit_clojure` only |
| full input-schema SHA-256 | `61700a7457da5e84eef49843b3b868f6ab52aba759af7c7c183b1657665664cb` | same |
| nested `within` SHA-256 | `4882d36a0b06be1e96f7a3b75840d355b79ad2ad356a3378fca4a344f8c92348` | same |
| `within` required | no | no |

These schema hashes are also identical to the `7bf0d3d` qualification.

## Immutable evidence

Result directory:
`bench/results/2026-08-29-candidate-edit-client-projection-6f96de0/`.

- advertised `tools/list` receipt SHA-256: `847b13c7af6648618241be035dcec0e070601706551eabca883be0edbf76b89d`
- Codex registry receipt SHA-256: `54ea5b365ea1054a28af8a03353ea610fc511583c9364f405bc6a41832e642f0`
- verifier receipt SHA-256: `c046be7f93b237d63938bd32c47df6cb8d9d5a829c1c23e528c95b61a98992eb`
- raw manifest SHA-256: `da636bb9db786780925c71f3f64fb102b5b6e023a31a95e4278715fa569c68a6`
- provenance SHA-256: `b2d5b6a2b9d48e07648f225e338bd318fa506ef9fe3ae521d7905eb5dcfec73c`
- client configuration SHA-256: `f54572a8b96b43c94076c3eb4d39d7d74edebf4a0584b699007c6a86af4002fa`

The run used harness head
`e2b0bebe5dae43384e1173bb651d08672e42e070`. The committed runner and
verifiers retained these file hashes:

- runner: `050b9697cac48971e7b1666be5c64bd66644273d02d4d8316fdc7c73036e6c0a`
- advertised capture: `c9f332db8672cc7a15d218f81195ed81a4b3aadefe4d2b91af9d8e500723fa2d`
- projection verifier: `175805bf45c285d1026db766c781e2374c273b5d20995fc3ce2a97dea59219b3`

No install, reload, shared port, shared runtime, or model action occurred.
