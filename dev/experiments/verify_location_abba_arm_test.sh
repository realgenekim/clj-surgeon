#!/usr/bin/env bash
set -euo pipefail

script_dir=$(cd "$(dirname "$0")" && pwd)
verifier="$script_dir/verify_location_abba_arm.sh"
root=$(mktemp -d /tmp/clj-surgeon-location-ref-falsifier.XXXXXX)
trap 'rm -rf "$root"' EXIT
repo="$root/repo"

git init -q "$repo"
git -C "$repo" config user.name 'Location Admission Test'
git -C "$repo" config user.email location-admission@example.invalid
mkdir -p "$repo/bench" "$repo/src"
printf '%s\n' baseline > "$repo/bench/run_clean_codex.sh"
printf '%s\n' control > "$repo/src/product.txt"
git -C "$repo" add .
git -C "$repo" commit -qm 'control product'
control_product=$(git -C "$repo" rev-parse HEAD)
control_product_tree=$(git -C "$repo" rev-parse HEAD^{tree})

printf '%s\n' treatment > "$repo/src/product.txt"
git -C "$repo" commit -qam 'candidate product'
candidate_product=$(git -C "$repo" rev-parse HEAD)
candidate_product_tree=$(git -C "$repo" rev-parse HEAD^{tree})

printf '%s\n' intermediate > "$repo/bench/run_clean_codex.sh"
git -C "$repo" commit -qam 'candidate harness one'
printf '%s\n' final > "$repo/bench/run_clean_codex.sh"
printf '%s\n' witness > "$repo/bench/run_mcp_profile_preflight_test.sh"
git -C "$repo" add bench
git -C "$repo" commit -qm 'candidate harness two'
candidate_harness=$(git -C "$repo" rev-parse HEAD)
candidate_harness_tree=$(git -C "$repo" rev-parse HEAD^{tree})

git -C "$repo" checkout -q -b control-harness "$control_product"
printf '%s\n' final > "$repo/bench/run_clean_codex.sh"
printf '%s\n' witness > "$repo/bench/run_mcp_profile_preflight_test.sh"
git -C "$repo" add bench
git -C "$repo" commit -qm 'control harness one'
control_harness=$(git -C "$repo" rev-parse HEAD)
control_harness_tree=$(git -C "$repo" rev-parse HEAD^{tree})

bench_tree=$(git -C "$repo" rev-parse "$control_harness:bench")
test "$bench_tree" = "$(git -C "$repo" rev-parse "$candidate_harness:bench")"
allowed_paths='bench/run_clean_codex.sh:bench/run_mcp_profile_preflight_test.sh'
control_diff=$(git -C "$repo" diff --binary "$control_product" "$control_harness" -- bench \
  | sha256sum | awk '{print $1}')
candidate_diff=$(git -C "$repo" diff --binary "$candidate_product" "$candidate_harness" -- bench \
  | sha256sum | awk '{print $1}')
test "$control_diff" = "$candidate_diff"

"$verifier" "$repo" "$control_product" "$control_product_tree" \
  "$control_harness" "$control_harness_tree" "$bench_tree" \
  "$control_diff" "$allowed_paths" > "$root/control.tsv"
"$verifier" "$repo" "$candidate_product" "$candidate_product_tree" \
  "$candidate_harness" "$candidate_harness_tree" "$bench_tree" \
  "$candidate_diff" "$allowed_paths" > "$root/candidate.tsv"
test "$(awk -F '\t' '$1 == "harness_depth" {print $2}' "$root/control.tsv")" = 1
test "$(awk -F '\t' '$1 == "harness_depth" {print $2}' "$root/candidate.tsv")" = 2

expect_refusal() {
  local name=$1
  shift
  if "$verifier" "$@" >"$root/$name.stdout" 2>"$root/$name.stderr"; then
    printf 'Expected refusal: %s\n' "$name" >&2
    exit 1
  fi
}

expect_refusal wrong-product \
  "$repo" "$candidate_product" "$candidate_product_tree" \
  "$control_harness" "$control_harness_tree" "$bench_tree" \
  "$control_diff" "$allowed_paths"
expect_refusal wrong-product-tree \
  "$repo" "$control_product" "$candidate_product_tree" \
  "$control_harness" "$control_harness_tree" "$bench_tree" \
  "$control_diff" "$allowed_paths"
expect_refusal wrong-harness-tree \
  "$repo" "$control_product" "$control_product_tree" \
  "$control_harness" "$candidate_harness_tree" "$bench_tree" \
  "$control_diff" "$allowed_paths"
expect_refusal wrong-harness \
  "$repo" "$control_product" "$control_product_tree" \
  "$candidate_harness" "$candidate_harness_tree" "$bench_tree" \
  "$control_diff" "$allowed_paths"
expect_refusal changed-paths \
  "$repo" "$control_product" "$control_product_tree" \
  "$control_harness" "$control_harness_tree" "$bench_tree" \
  "$control_diff" 'bench/run_clean_codex.sh'
expect_refusal changed-diff \
  "$repo" "$control_product" "$control_product_tree" \
  "$control_harness" "$control_harness_tree" "$bench_tree" \
  "${control_diff%?}0" "$allowed_paths"

printf '%s\n' 'location ABBA immutable-ref falsifier passed'
