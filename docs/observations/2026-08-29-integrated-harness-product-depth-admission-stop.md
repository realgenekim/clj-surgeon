# Integrated-harness ABBA: product-depth admission stop

**Decision:** STOP before registry preflight and before model execution.

**Date:** 2026-08-29 UTC

**Seat:** `dev-a` on `anvil-server`

The fresh `A B B A` controller refused during immutable-ref admission with:

```text
ADMISSION REFUSAL: candidate-product
```

No isolated MCP server started, no Codex client registry was queried, no prompt
was generated, no model token was consumed, and no source mutation was
attempted. This is a controller metadata defect. It is not a product result and
does not falsify candidate `4904d4e`.

## Exact cause

The candidate run ref projects the final integrated harness as two commits:

```text
9b92d252bac342a74e1d9928bff8e35d69a65fb1  Exercise canonical MCP profile preflight
cbc2afaabcb44ac2850ba3912dda31168f80567f  Bind canonical client config to MCP profile
4904d4ea52c1e1330bc9f8a04c8a5e393af9a758  Product candidate
```

The control run ref projects the same final harness bytes in one commit:

```text
026d0356de64d28faea7acb5c3064adc3f785322  Project integrated location cohort harness
24056d28fc42f071fb8948bc339a03e716eac4ef  Product control
```

The controller incorrectly inferred `product_commit = HEAD^` for both arms.
That is true for the control projection and false for the candidate projection,
where the product is `HEAD^^`. Commit depth is not product identity.

## Evidence that the intended projection was otherwise equal

| Item | Exact identity |
|---|---|
| control product | `24056d28fc42f071fb8948bc339a03e716eac4ef` |
| candidate product | `4904d4ea52c1e1330bc9f8a04c8a5e393af9a758` |
| control derived run ref | `026d0356de64d28faea7acb5c3064adc3f785322` |
| candidate derived run ref | `9b92d252bac342a74e1d9928bff8e35d69a65fb1` |
| shared derived `bench` tree | `bb24490bccec7e6c77198d93f8eec0cdf0fad694` |
| per-arm binary harness diff | `58b082b1daff3c66f4b401462598383f351461e5878081f692279c559dc76976` |
| harness | `4ee4254fc6961a4dba6ae7b4a84a4797da9be01aa422e1e60a3addecda598a84` |
| profile preflight witness | `e5e7d89e119ca04e9c7e366f09c9cfddaa5315b503e4d9449864e943b2499bae` |
| config writer | `d6adcf57c4c5113a1b2b71e14991cc5fdd5e7339e2723a032e03a01992ffd361` |
| scorer | `ff2751e5c61c0eb8f6beebe7a2821d197973c356942d14942f0a4ce04cd2ce6b` |

The two product commits have byte-identical original `bench` trees. Both
derived refs change only `bench/run_clean_codex.sh` and add
`bench/run_mcp_profile_preflight_test.sh`. The final `bench` tree and binary
product-to-derived harness diff are identical. The refusal happened before the
controller reached those stronger checks.

## Required controller ratchet

Each arm needs explicit immutable metadata:

- `product_commit`
- `product_tree`
- `harness_commit`
- `harness_tree`
- exact allowed product-to-harness paths
- exact product-to-harness binary diff hash

Admission must verify these values directly. It must not infer product identity
from parent depth or require the two arms to use the same number of harness
commits.

A permanent token-free falsifier must use the real asymmetric shape—one harness
commit above control and two above candidate—and prove that admission:

1. accepts identical final harness projections with unequal commit depth;
2. rejects a wrong product commit;
3. rejects a wrong product tree;
4. rejects a wrong harness commit or tree; and
5. rejects a changed path set or binary projection hash.

## Raw evidence

Archive:

`/Users/genekim/src.local/clj-surgeon-bench-archive/2026-08-29/clj-surgeon-location-abba-admission-stop-20260829T055721Z.tar.gz`

SHA-256:

`d9d86a68a1002bb7cbf0839e73cd1794e9dfdd87993cad80093018b4932a112c`

The archive contains the exact two-ref Git bundle and the exact controller
executed on Anvil. No result artifacts exist because the refusal preceded MCP
and client-registry startup.
