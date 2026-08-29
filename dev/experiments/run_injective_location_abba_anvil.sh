#!/usr/bin/env bash
set -u -o pipefail

# Frozen one-seat ABBA controller for the injective compact-location pilot.
# This script is shipped separately from the two product/harness refs so it
# cannot alter either measured checkout.

bundle=${1:?usage: run_injective_location_abba_anvil.sh BUNDLE OUTPUT_ROOT}
out=${2:?usage: run_injective_location_abba_anvil.sh BUNDLE OUTPUT_ROOT}

control_product=24056d28fc42f071fb8948bc339a03e716eac4ef
candidate_product=4904d4ea52c1e1330bc9f8a04c8a5e393af9a758
control_run=026d0356de64d28faea7acb5c3064adc3f785322
candidate_run=9b92d252bac342a74e1d9928bff8e35d69a65fb1
control_tree=7fe335a1109ef869af79ab009f56953df448a515
candidate_tree=6ab9847c5cbc420f6bf88cc406448027fe9b312a
bench_tree=bb24490bccec7e6c77198d93f8eec0cdf0fad694
harness_sha=4ee4254fc6961a4dba6ae7b4a84a4797da9be01aa422e1e60a3addecda598a84
preflight_test_sha=e5e7d89e119ca04e9c7e366f09c9cfddaa5315b503e4d9449864e943b2499bae
config_writer_sha=d6adcf57c4c5113a1b2b71e14991cc5fdd5e7339e2723a032e03a01992ffd361
scorer_sha=ff2751e5c61c0eb8f6beebe7a2821d197973c356942d14942f0a4ce04cd2ce6b
harness_diff_sha=58b082b1daff3c66f4b401462598383f351461e5878081f692279c559dc76976
task_sha=789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1
capsule_sha=7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9

root="$out/checkouts"
control="$root/control"
candidate="$root/candidate"
mkdir -p "$root" "$out/runs" "$out/logs"

git clone --quiet --branch experiment/anvil-location-control-run-9b92 \
  "$bundle" "$control"
git clone --quiet --branch experiment/anvil-location-candidate-run-9b92 \
  "$bundle" "$candidate"

fail() {
  printf 'ADMISSION REFUSAL: %s\n' "$*" >&2
  exit 2
}

test "$(git -C "$control" rev-parse HEAD)" = "$control_run" || fail control-run
test "$(git -C "$candidate" rev-parse HEAD)" = "$candidate_run" || fail candidate-run
test "$(git -C "$control" rev-parse HEAD^{tree})" = "$control_tree" || fail control-tree
test "$(git -C "$candidate" rev-parse HEAD^{tree})" = "$candidate_tree" || fail candidate-tree
test "$(git -C "$control" rev-parse HEAD:bench)" = "$bench_tree" || fail control-bench-tree
test "$(git -C "$candidate" rev-parse HEAD:bench)" = "$bench_tree" || fail candidate-bench-tree
test "$(git -C "$control" rev-parse HEAD^)" = "$control_product" || fail control-product
test "$(git -C "$candidate" rev-parse HEAD^)" = "$candidate_product" || fail candidate-product
test "$(sha256sum "$control/bench/run_clean_codex.sh" | awk '{print $1}')" = "$harness_sha" \
  || fail control-harness
test "$(sha256sum "$candidate/bench/run_clean_codex.sh" | awk '{print $1}')" = "$harness_sha" \
  || fail candidate-harness
cmp "$control/bench/run_clean_codex.sh" "$candidate/bench/run_clean_codex.sh" \
  || fail harness-difference
for checkout in "$control" "$candidate"; do
  test "$(sha256sum "$checkout/bench/run_mcp_profile_preflight_test.sh" | awk '{print $1}')" = "$preflight_test_sha" \
    || fail preflight-test-hash
  test "$(sha256sum "$checkout/bench/write_mcp_config.clj" | awk '{print $1}')" = "$config_writer_sha" \
    || fail config-writer-hash
  test "$(sha256sum "$checkout/bench/edit_portfolio_run_score.clj" | awk '{print $1}')" = "$scorer_sha" \
    || fail scorer-hash
done
for checkout in "$control" "$candidate"; do
  test "$(sha256sum "$checkout/bench/fixtures/edit_portfolio/submission-row-extraction-cleanup/task.txt" | awk '{print $1}')" = "$task_sha" \
    || fail task-hash
  test "$(sha256sum "$checkout/bench/fixtures/edit_portfolio/submission-row-extraction-cleanup/capsule.edn" | awk '{print $1}')" = "$capsule_sha" \
    || fail capsule-hash
done
test "$(git -C "$control" diff --name-only "$control_product" HEAD | tr '\n' ' ')" = \
  'bench/run_clean_codex.sh bench/run_mcp_profile_preflight_test.sh ' \
  || fail control-derived-diff
test "$(git -C "$candidate" diff --name-only "$candidate_product" HEAD | tr '\n' ' ')" = \
  'bench/run_clean_codex.sh bench/run_mcp_profile_preflight_test.sh ' \
  || fail candidate-derived-diff
control_harness_diff=$(git -C "$control" diff --binary "$control_product" HEAD -- bench \
  | sha256sum | awk '{print $1}')
candidate_harness_diff=$(git -C "$candidate" diff --binary "$candidate_product" HEAD -- bench \
  | sha256sum | awk '{print $1}')
test "$control_harness_diff" = "$harness_diff_sha" || fail control-harness-diff-hash
test "$candidate_harness_diff" = "$harness_diff_sha" || fail candidate-harness-diff-hash

{
  printf 'host\t%s\n' "$(hostname)"
  printf 'user\t%s\n' "$(id -un)"
  printf 'started_at\t%s\n' "$(date -u +%FT%TZ)"
  printf 'control_product\t%s\n' "$control_product"
  printf 'candidate_product\t%s\n' "$candidate_product"
  printf 'control_run\t%s\n' "$control_run"
  printf 'candidate_run\t%s\n' "$candidate_run"
  printf 'harness_sha256\t%s\n' "$harness_sha"
  printf 'bench_tree\t%s\n' "$bench_tree"
  printf 'harness_diff_sha256\t%s\n' "$harness_diff_sha"
  printf 'bundle_sha256\t%s\n' "$(sha256sum "$bundle" | awk '{print $1}')"
  printf 'controller_sha256\t%s\n' "$(sha256sum "$0" | awk '{print $1}')"
  printf 'codex\t%s\n' "$(codex --version)"
  printf 'clojure\t%s\n' "$(clojure --version)"
  printf 'bb\t%s\n' "$(bb --version)"
} > "$out/admission.tsv"

run_registry_preflight() {
  local arm=$1
  local checkout=$2
  local product=$3
  local result_dir="$out/preflight/$arm"
  mkdir -p "$result_dir"
  (
    cd "$checkout"
    BENCH_PRE_COMMIT="$control_product" \
    BENCH_POST_COMMIT="$product" \
    BENCH_RUN_MATRIX='mcp:no-skill' \
    BENCH_TASKS='submission-row-extraction-cleanup' \
    BENCH_INCLUDE_COMPACT=false \
    BENCH_REPLICATES=1 \
    BENCH_PARALLELISM=1 \
    BENCH_RETENTION=local \
    BENCH_RESULT_DIR="$result_dir" \
    BENCH_MCP_TOOL_PROFILE=edit \
    BENCH_MCP_JAVA_OPTS='-J-Xms64m -J-Xmx512m' \
    BENCH_MCP_REGISTRY_PREFLIGHT_ONLY=true \
    CODEX_AUTH_FILE="$HOME/.codex/auth.json" \
    bash bench/run_clean_codex.sh
  ) >"$out/logs/preflight-$arm.stdout" 2>"$out/logs/preflight-$arm.stderr" \
    || fail "$arm-edit-registry-preflight"
  local receipt run_dir actual
  receipt=$(find "$result_dir" -name codex-mcp-registry.json -type f -print -quit)
  test -n "$receipt" || fail "$arm-registry-receipt"
  actual=$(jq -c '."tool-names" | sort' "$receipt")
  test "$actual" = '["edit_clojure"]' || fail "$arm-edit-only-registry"
  run_dir=$(dirname "$receipt")
  test "$(awk -F '\t' '$1 == "state" {print $2}' "$run_dir/terminal.tsv")" = completed \
    || fail "$arm-preflight-terminal"
  test -f "$run_dir/codex-client-surface-preflight.txt" \
    || fail "$arm-client-surface-receipt"
  test ! -e "$run_dir/prompt.txt" || fail "$arm-preflight-created-prompt"
  test ! -e "$run_dir/events.jsonl" || fail "$arm-preflight-created-events"
}

run_registry_preflight A "$control" "$control_product"
run_registry_preflight B "$candidate" "$candidate_product"
printf 'EDIT-ONLY PREFLIGHT COMPLETE %s\n' "$(date -u +%FT%TZ)" \
  | tee -a "$out/controller.log"

prompt_suffix='Use the single available Clojure mutation tool for the complete supplied decision. Do not inspect source or use shell or native file tools. If the tool safely refuses before write, use only its exact evidence for at most one corrected call. Treat verification_complete=true as terminal mutation proof.'
arms=(A B B A)
statuses=()
n=0

for arm in "${arms[@]}"; do
  n=$((n + 1))
  case "$arm" in
    A) checkout=$control; product=$control_product ;;
    B) checkout=$candidate; product=$candidate_product ;;
    *) fail "unknown-arm-$arm" ;;
  esac
  run=$(printf '%02d-%s' "$n" "$arm")
  printf 'START %s %s\n' "$run" "$(date -u +%FT%TZ)" | tee -a "$out/controller.log"
  (
    cd "$checkout"
    BENCH_PRE_COMMIT="$control_product" \
    BENCH_POST_COMMIT="$product" \
    BENCH_RUN_MATRIX='mcp:no-skill' \
    BENCH_TASKS='submission-row-extraction-cleanup' \
    BENCH_INCLUDE_COMPACT=false \
    BENCH_REPLICATES=1 \
    BENCH_PARALLELISM=1 \
    BENCH_RETENTION=local \
    BENCH_RESULT_DIR="$out/runs/$run" \
    BENCH_MCP_TOOL_PROFILE=edit \
    BENCH_MCP_JAVA_OPTS='-J-Xms64m -J-Xmx512m' \
    BENCH_SANDBOX_MODE=workspace-write \
    BENCH_MODEL=gpt-5.6-sol \
    BENCH_REASONING=high \
    BENCH_PROMPT_SUFFIX="$prompt_suffix" \
    CODEX_AUTH_FILE="$HOME/.codex/auth.json" \
    make benchmark-edit-portfolio
  ) >"$out/logs/$run.stdout" 2>"$out/logs/$run.stderr"
  status=$?
  statuses+=("$status")
  printf 'END %s status=%s %s\n' "$run" "$status" "$(date -u +%FT%TZ)" | tee -a "$out/controller.log"
done

{
  printf 'run\tarm\texit\n'
  for i in 0 1 2 3; do
    printf '%02d-%s\t%s\t%s\n' "$((i + 1))" "${arms[$i]}" "${arms[$i]}" "${statuses[$i]}"
  done
} > "$out/attempts.tsv"

printf 'COMPLETE %s\n' "$(date -u +%FT%TZ)" | tee -a "$out/controller.log"
find "$out" -type f \
  -not -path "$out/checkouts/*" \
  -not -path "$out/raw.sha256" \
  -print0 \
  | sort -z \
  | xargs -0 sha256sum > "$out/raw.sha256"
