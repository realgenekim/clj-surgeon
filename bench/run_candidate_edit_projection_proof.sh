#!/usr/bin/env bash
set -euo pipefail

script_root=$(cd "$(dirname "$0")/.." && pwd)
candidate_root=${1:?Usage: run_candidate_edit_projection_proof.sh CANDIDATE_ROOT EXPECTED_COMMIT RESULT_DIR}
expected_commit=${2:?Usage: run_candidate_edit_projection_proof.sh CANDIDATE_ROOT EXPECTED_COMMIT RESULT_DIR}
result_dir=${3:?Usage: run_candidate_edit_projection_proof.sh CANDIDATE_ROOT EXPECTED_COMMIT RESULT_DIR}
candidate_root=$(cd "$candidate_root" && pwd)
runtime_root=$(mktemp -d)
runtime_codex_home="$runtime_root/codex-home"

actual_commit=$(git -C "$candidate_root" rev-parse HEAD^{commit})
actual_tree=$(git -C "$candidate_root" rev-parse HEAD^{tree})
test "$actual_commit" = "$expected_commit" || {
  echo "Candidate commit mismatch: expected=$expected_commit actual=$actual_commit" >&2
  exit 2
}
git -C "$candidate_root" diff --quiet
git -C "$candidate_root" diff --cached --quiet

mkdir -p "$runtime_codex_home" "$result_dir/workspace" "$result_dir/telemetry"
ready_file="$result_dir/mcp-ready.edn"
advertised_file="$result_dir/advertised-tools-list.json"
registry_file="$result_dir/codex-mcp-registry.json"
verification_file="$result_dir/verification.json"
mcp_pid=""

cleanup() {
  if [ -n "${mcp_pid:-}" ]; then
    kill "$mcp_pid" 2>/dev/null || true
    wait "$mcp_pid" 2>/dev/null || true
  fi
  rm -rf "$runtime_root"
}
trap cleanup EXIT INT TERM

(
  cd "$candidate_root"
  exec clojure -J-Xms64m -J-Xmx512m -X:clj-surgeon/mcp \
    :tool-profile :edit \
    :project-dir "$(jq -Rn --arg value "$result_dir/workspace" '$value')" \
    :telemetry :full \
    :telemetry-dir "$(jq -Rn --arg value "$result_dir/telemetry" '$value')" \
    :run-id '"candidate-edit-client-projection"' \
    :nrepl-port :none :port 0 \
    :ready-file "$(jq -Rn --arg value "$ready_file" '$value')"
) >"$result_dir/mcp-server.stdout" 2>"$result_dir/mcp-server.stderr" &
mcp_pid=$!

for _ in $(seq 1 240); do
  [ -s "$ready_file" ] && break
  kill -0 "$mcp_pid" 2>/dev/null || {
    cat "$result_dir/mcp-server.stderr" >&2
    exit 2
  }
  sleep 0.25
done
test -s "$ready_file" || { echo "MCP readiness timeout" >&2; exit 2; }
mcp_url=$(bb -e '(-> *command-line-args* first slurp clojure.edn/read-string :url println)' "$ready_file")

(
  cd "$candidate_root"
  clojure -J-Xms32m -J-Xmx256m \
    -Sdeps "{:paths [\"src\" \"$script_root/dev/experiments\"]}" -M \
    -m capture-advertised-edit-surface \
    --url "$mcp_url" --output "$advertised_file"
) >"$result_dir/advertised.stdout" 2>"$result_dir/advertised.stderr"

bb "$script_root/bench/write_mcp_config.clj" \
  "$runtime_codex_home/config.toml" --url "$mcp_url" \
  --enabled-tools-edn '["edit_clojure"]' >"$result_dir/config.stdout"
cp "$runtime_codex_home/config.toml" "$result_dir/client-config.toml"

(
  cd "$candidate_root"
  CODEX_HOME="$runtime_codex_home" \
    clojure -J-Xms32m -J-Xmx256m \
      -Sdeps "{:paths [\"src\" \"$script_root/bench\"]}" -M \
      -m capture-codex-mcp-registry \
      --codex "$(command -v codex)" \
      --output "$registry_file" --server clj-surgeon
) >"$result_dir/registry.stdout" 2>"$result_dir/registry.stderr"

(
  cd "$candidate_root"
  clojure -J-Xms32m -J-Xmx256m \
    -Sdeps "{:paths [\"src\" \"$script_root/bench\" \"$script_root/dev/experiments\"]}" -M \
    -m verify-candidate-edit-projection \
    --advertised "$advertised_file" --registry "$registry_file" \
    --commit "$actual_commit" --tree "$actual_tree"
) >"$verification_file"

jq -e '.ok == true and ."within-optional" == true' "$verification_file" >/dev/null
jq -e '."tool-names" == ["edit_clojure"]' "$registry_file" >/dev/null
jq -e '."tool-names" == ["inspect_clojure","apply_clojure_changes","edit_clojure","transform_clojure"]
       and ."selected-tool-name" == "edit_clojure"' "$advertised_file" >/dev/null

{
  printf 'candidate_commit\t%s\n' "$actual_commit"
  printf 'candidate_tree\t%s\n' "$actual_tree"
  printf 'harness_commit\t%s\n' "$(git -C "$script_root" rev-parse HEAD^{commit})"
  printf 'runner_sha256\t%s\n' "$(shasum -a 256 "$script_root/bench/run_candidate_edit_projection_proof.sh" | awk '{print $1}')"
  printf 'advertised_capture_sha256\t%s\n' "$(shasum -a 256 "$script_root/dev/experiments/capture_advertised_edit_surface.clj" | awk '{print $1}')"
  printf 'projection_verifier_sha256\t%s\n' "$(shasum -a 256 "$script_root/dev/experiments/verify_candidate_edit_projection.clj" | awk '{print $1}')"
  printf 'codex_binary\t%s\n' "$(command -v codex)"
  printf 'mcp_pid\t%s\n' "$mcp_pid"
} >"$result_dir/provenance.tsv"

find "$result_dir" -type f ! -name SHA256SUMS -print0 \
  | sort -z \
  | xargs -0 shasum -a 256 >"$result_dir/SHA256SUMS"
printf 'Candidate client projection proof passed: %s\n' "$verification_file"
