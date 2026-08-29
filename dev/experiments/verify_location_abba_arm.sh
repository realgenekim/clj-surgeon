#!/usr/bin/env bash
set -euo pipefail

repo=${1:?usage: verify_location_abba_arm.sh REPO PRODUCT PRODUCT_TREE HARNESS HARNESS_TREE BENCH_TREE DIFF_SHA PATHS}
product=${2:?}
product_tree=${3:?}
harness=${4:?}
harness_tree=${5:?}
bench_tree=${6:?}
diff_sha=${7:?}
allowed_paths=${8:?}

refuse() {
  printf 'REFUSED\t%s\n' "$1" >&2
  exit 2
}

test "$(git -C "$repo" cat-file -t "$product")" = commit \
  || refuse product-not-commit
test "$(git -C "$repo" cat-file -t "$harness")" = commit \
  || refuse harness-not-commit
test "$(git -C "$repo" rev-parse "$product^{tree}")" = "$product_tree" \
  || refuse product-tree
test "$(git -C "$repo" rev-parse "$harness^{tree}")" = "$harness_tree" \
  || refuse harness-tree
git -C "$repo" merge-base --is-ancestor "$product" "$harness" \
  || refuse product-not-ancestor
test "$(git -C "$repo" rev-parse "$harness:bench")" = "$bench_tree" \
  || refuse bench-tree

actual_paths=$(git -C "$repo" diff --name-only "$product" "$harness" \
  | paste -sd ':' -)
test "$actual_paths" = "$allowed_paths" || refuse changed-path-set

actual_diff_sha=$(git -C "$repo" diff --binary "$product" "$harness" -- bench \
  | sha256sum | awk '{print $1}')
test "$actual_diff_sha" = "$diff_sha" || refuse harness-diff

printf 'product_commit\t%s\n' "$product"
printf 'product_tree\t%s\n' "$product_tree"
printf 'harness_commit\t%s\n' "$harness"
printf 'harness_tree\t%s\n' "$harness_tree"
printf 'harness_depth\t%s\n' \
  "$(git -C "$repo" rev-list --count "$product..$harness")"
printf 'bench_tree\t%s\n' "$bench_tree"
printf 'allowed_paths\t%s\n' "$allowed_paths"
printf 'harness_diff_sha256\t%s\n' "$diff_sha"
