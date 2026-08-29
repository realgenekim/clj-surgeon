#!/usr/bin/env bash
set -u -o pipefail

# Frozen one-seat ABBA controller for the injective compact-location pilot.
# This script is shipped separately from the two product/harness refs so it
# cannot alter either measured checkout.

bundle=${1:?usage: run_injective_location_abba_anvil.sh BUNDLE OUTPUT_ROOT}
out=${2:?usage: run_injective_location_abba_anvil.sh BUNDLE OUTPUT_ROOT}

control_product=24056d28fc42f071fb8948bc339a03e716eac4ef
candidate_product=4904d4ea52c1e1330bc9f8a04c8a5e393af9a758
control_run=2d71669626e9804e57a6fae5edd486a6c6fabde4
candidate_run=b3f979c6a90adf587ae617c37dc0d32c18af3540
control_tree=bfc5c09753de843197bfb3da94431955d0becaef
candidate_tree=c7acd23c6aa4fd42d546f078f425164aa45a64e6
harness_sha=fa628f13280dd6b19fed735798c5f2b5c65c504246ddbfa35cd68d3f5c20b605
task_sha=789809060a52d647197cf1fb5ade2cc0a76992209a0223991c7a51179f44d8e1
capsule_sha=7d985f4d30acdf871f615b174e0f6c37338539253e6591cf898f96c26f39d4b9

root="$out/checkouts"
control="$root/control"
candidate="$root/candidate"
mkdir -p "$root" "$out/runs" "$out/logs"

git clone --quiet --branch experiment/anvil-location-control-run-4904 \
  "$bundle" "$control"
git clone --quiet --branch experiment/anvil-location-candidate-run-4904 \
  "$bundle" "$candidate"

fail() {
  printf 'ADMISSION REFUSAL: %s\n' "$*" >&2
  exit 2
}

test "$(git -C "$control" rev-parse HEAD)" = "$control_run" || fail control-run
test "$(git -C "$candidate" rev-parse HEAD)" = "$candidate_run" || fail candidate-run
test "$(git -C "$control" rev-parse HEAD^{tree})" = "$control_tree" || fail control-tree
test "$(git -C "$candidate" rev-parse HEAD^{tree})" = "$candidate_tree" || fail candidate-tree
test "$(git -C "$control" rev-parse HEAD^)" = "$control_product" || fail control-product
test "$(git -C "$candidate" rev-parse HEAD^)" = "$candidate_product" || fail candidate-product
test "$(sha256sum "$control/bench/run_clean_codex.sh" | awk '{print $1}')" = "$harness_sha" \
  || fail control-harness
test "$(sha256sum "$candidate/bench/run_clean_codex.sh" | awk '{print $1}')" = "$harness_sha" \
  || fail candidate-harness
cmp "$control/bench/run_clean_codex.sh" "$candidate/bench/run_clean_codex.sh" \
  || fail harness-difference
for checkout in "$control" "$candidate"; do
  test "$(sha256sum "$checkout/bench/fixtures/edit_portfolio/submission-row-extraction-cleanup/task.txt" | awk '{print $1}')" = "$task_sha" \
    || fail task-hash
  test "$(sha256sum "$checkout/bench/fixtures/edit_portfolio/submission-row-extraction-cleanup/capsule.edn" | awk '{print $1}')" = "$capsule_sha" \
    || fail capsule-hash
done
test "$(git -C "$control" diff --name-only "$control_product" HEAD | tr '\n' ' ')" = \
  'bench/run_clean_codex.sh docs/observations/2026-08-29-injective-compact-location-anvil-protocol.md ' \
  || fail control-derived-diff
test "$(git -C "$candidate" diff --name-only "$candidate_product" HEAD | tr '\n' ' ')" = \
  'bench/run_clean_codex.sh docs/observations/2026-08-29-injective-compact-location-anvil-protocol.md ' \
  || fail candidate-derived-diff

{
  printf 'host\t%s\n' "$(hostname)"
  printf 'user\t%s\n' "$(id -un)"
  printf 'started_at\t%s\n' "$(date -u +%FT%TZ)"
  printf 'control_product\t%s\n' "$control_product"
  printf 'candidate_product\t%s\n' "$candidate_product"
  printf 'control_run\t%s\n' "$control_run"
  printf 'candidate_run\t%s\n' "$candidate_run"
  printf 'harness_sha256\t%s\n' "$harness_sha"
  printf 'bundle_sha256\t%s\n' "$(sha256sum "$bundle" | awk '{print $1}')"
  printf 'controller_sha256\t%s\n' "$(sha256sum "$0" | awk '{print $1}')"
  printf 'codex\t%s\n' "$(codex --version)"
  printf 'clojure\t%s\n' "$(clojure --version)"
  printf 'bb\t%s\n' "$(bb --version)"
} > "$out/admission.tsv"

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
