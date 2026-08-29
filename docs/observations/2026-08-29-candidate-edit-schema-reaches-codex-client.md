# Candidate edit schema reaches the Codex client

Date: 2026-08-29

## Result

Acceptance gap 4 is closed for candidate
`7bf0d3d4063454496d26d610d1a2ff09781ff0e2`, tree
`7cc68f3ed87db8fc42e092e371edf01ef9f25099`.

The proof used the real candidate MCP server, Streamable HTTP `tools/list`, the
MCP SDK, and Codex app-server `mcpServerStatus/list`. It did not call a model.

The server advertised its canonical four tools. The fresh Codex home enabled
only `edit_clojure`. The Codex client registry exposed exactly that one tool.
The entire advertised `edit_clojure` input schema reached the client without a
normalization:

| Evidence | Advertised | Codex client |
|---|---|---|
| tool names | `inspect_clojure`, `apply_clojure_changes`, `edit_clojure`, `transform_clojure` | `edit_clojure` |
| full input-schema SHA-256 | `61700a7457da5e84eef49843b3b868f6ab52aba759af7c7c183b1657665664cb` | same |
| nested `within` SHA-256 | `4882d36a0b06be1e96f7a3b75840d355b79ad2ad356a3378fca4a344f8c92348` | same |
| `within` required by each edit | no | no |
| projection normalization | n/a | `none` |

This distinction is important: `:tool-profile :edit` does not change the
server's `tools/list` response. The one-tool model surface is the Codex
`enabled_tools` projection. The proof therefore retains both sides instead of
mistaking the server registry for the caller-visible catalog.

## Provenance

Harness commit:
`21111c279882a7e9ec831d414fd1dcd314e8bad2`.

Harness files:

- runner SHA-256: `050b9697cac48971e7b1666be5c64bd66644273d02d4d8316fdc7c73036e6c0a`
- advertised-surface capture SHA-256: `c9f332db8672cc7a15d218f81195ed81a4b3aadefe4d2b91af9d8e500723fa2d`
- projection verifier SHA-256: `175805bf45c285d1026db766c781e2374c273b5d20995fc3ce2a97dea59219b3`

Final evidence directory:
`bench/results/2026-08-29-candidate-edit-client-projection-7bf0d3d/`.

- advertised `tools/list` receipt SHA-256: `c3bdf61d177a129693c22a71a074dad386feaf7e961cbc2c8b7853a6cffa493b`
- Codex registry receipt SHA-256: `4200e989316a2a1151578f45b15495296bd430108a93ac12eeabe533be884d31`
- verifier receipt SHA-256: `5a4501f7adb0fc39bdba42f92d5d90e2a03185625cc4d7fa003b9d0ef6bef5a5`
- raw manifest SHA-256: `cc2df93d54549e82576f58f23ff3570dfa740fe141f03b18307bf518b13210e2`

The Codex transcript contains `initialize`, `initialized`, and
`mcpServerStatus/list` plus client notifications. It contains no thread, turn,
or model request. The isolated candidate MCP used `-Xms64m -Xmx512m`, an
ephemeral port, and no nREPL. Its PID was gone after the runner completed.

## Attempt history

All material attempts are retained beside the final result.

1. The first invocation stopped before server launch because the production
   candidate checkout gained tracked acceptance changes after the candidate
   hash was issued. The rerun used a clean detached worktree.
2. `attempt-01-server-four-tools` refused because the first harness version
   incorrectly expected `:tool-profile :edit` to reduce server `tools/list`.
   It revealed the actual server/client boundary.
3. `attempt-02-jq-key` produced a green semantic verifier receipt, then the
   shell wrapper refused on `within_optional` versus `within-optional`.
4. `attempt-03-green-uncommitted-harness` passed but was retained rather than
   promoted because its harness bytes were not yet committed.
5. The final result reran the complete proof from the committed harness.

Fresh Codex runtime SQLite files were generated in temporary directories and
were not retained. They do not carry schema or transcript authority.

## Rerun

The runner requires a clean tracked worktree at the supplied exact commit. It
starts an isolated MCP, captures both surfaces, verifies them, stops the MCP,
and writes a hash manifest:

```text
bench/run_candidate_edit_projection_proof.sh \
  CANDIDATE_WORKTREE EXPECTED_COMMIT RESULT_DIRECTORY
```

The same command can qualify a forthcoming candidate hash. A changed schema,
extra client-visible tool, missing optional `within`, dirty tracked worktree,
or wrong commit fails before a model arm is allowed.

## Disposition

This receipt closes only candidate acceptance gap 4. The earlier Anvil ABBA
model protocol remains stopped. A new model cohort still requires a candidate
that closes the other independent safety/evidence gaps.
