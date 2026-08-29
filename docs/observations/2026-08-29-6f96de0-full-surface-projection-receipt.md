# `6f96de0` full-surface projection receipt

Date: 2026-08-29

## Disposition

**GO for the exact client-surface projection gate.** This receipt does not
authorize a model cohort.

Candidate commit:
`6f96de06dba56d44ddb112877a5fc9c95a570cef`.

Candidate tree:
`87344839253be20bfe9ae45aac758a6065e886f6`.

## Result

The retained Codex registry contains exactly one tool: `edit_clojure`.
The complete normalized tool projection is byte-equivalent on both sides of
the MCP-to-Codex boundary. The observer accepted no projection normalization.

```text
verdict                    ok
client tools               [edit_clojure]
permitted normalizations   []
normalized tool SHA-256    7d3d76dbf63b422ef3a9e90dfe924dc62baf25836cc8d582ed73fed19e356470
description SHA-256        f07852af105220c31522d08a087b9b2750b47b4719c92173615359936ae336be
input schema SHA-256       61700a7457da5e84eef49843b3b868f6ab52aba759af7c7c183b1657665664cb
output schema SHA-256      b90a418f11a156dd98183bfd6ad8b16d6646b137fb5b9fe7f12eb0357f647d64
annotations SHA-256        ca3d163bab055381827226140568f3bef7eaac187cebd76878e0b63e9e442356
```

The observer compares the tool name, description, input schema, output schema,
and annotations. It permits only these transformations:

- Drop the top-level input-schema `anyOf`.
- Convert annotations between `null` and an empty object.

Neither transformation occurred.

## Method

The comparison reused the committed candidate-specific receipts. It did not
start another MCP server or Codex model turn.

The MCP wire receipt uses `inputSchema` and `outputSchema`. The retained
observer uses `input-schema` and `output-schema`. A bounded adapter renamed
only those two keys. It did not change their values.

The candidate-specific live proof had already established this chain:

```text
candidate MCP tools/list
  -> MCP SDK
  -> fresh Codex enabled_tools projection
  -> Codex app-server mcpServerStatus/list
```

The companion observer then compared the complete retained tool objects.

## Immutable evidence

Primary candidate-proof manifest SHA-256:
`da636bb9db786780925c71f3f64fb102b5b6e023a31a95e4278715fa569c68a6`.

Companion result directory:
`bench/results/2026-08-29-candidate-edit-client-projection-6f96de0-full-surface/`.

Companion manifest SHA-256:
`ce35008493a6a6f08507f1ffdca4d60cf67f5cb450bd59336330ce92ad043372`.

Retained observer SHA-256:
`a3b8fc5b8259f14fb5ea0f306c24a013b78e9f8a1989adb1eee1a62c9160bc18`.

The comparison ran from harness commit
`5893b0eb441a4300d9b1057bde412a5ed25f47e3`.

No product file changed. The comparison did not start a model, install or
reload software, or use a shared port or runtime.
