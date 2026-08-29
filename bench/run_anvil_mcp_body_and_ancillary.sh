#!/usr/bin/env bash
set -euo pipefail

archive=${1:?Usage: run_anvil_mcp_body_and_ancillary.sh ARCHIVE ARCHIVE_SHA COMMIT TREE RESULT_DIR}
expected_archive_sha=${2:?Usage: run_anvil_mcp_body_and_ancillary.sh ARCHIVE ARCHIVE_SHA COMMIT TREE RESULT_DIR}
expected_commit=${3:?Usage: run_anvil_mcp_body_and_ancillary.sh ARCHIVE ARCHIVE_SHA COMMIT TREE RESULT_DIR}
expected_tree=${4:?Usage: run_anvil_mcp_body_and_ancillary.sh ARCHIVE ARCHIVE_SHA COMMIT TREE RESULT_DIR}
result_dir=${5:?Usage: run_anvil_mcp_body_and_ancillary.sh ARCHIVE ARCHIVE_SHA COMMIT TREE RESULT_DIR}

case "$result_dir" in
  /tmp/clj-surgeon-*) ;;
  *) echo "Result directory must be a bounded /tmp/clj-surgeon-* path" >&2; exit 2 ;;
esac

actual_archive_sha=$(sha256sum "$archive" | awk '{print $1}')
test "$actual_archive_sha" = "$expected_archive_sha" || {
  echo "Candidate archive hash mismatch" >&2
  exit 2
}

work_root=$(mktemp -d /tmp/clj-surgeon-mcp-body.XXXXXX)
cleanup() {
  rm -rf "$work_root"
}
trap cleanup EXIT INT TERM

mkdir -p "$result_dir" "$work_root/repo"
tar -xzf "$archive" -C "$work_root/repo"
{
  printf 'candidate_commit\t%s\n' "$expected_commit"
  printf 'candidate_tree\t%s\n' "$expected_tree"
  printf 'archive_sha256\t%s\n' "$actual_archive_sha"
  printf 'host\t%s\n' "$(hostname)"
  printf 'user\t%s\n' "$(id -un)"
  printf 'babashka\t%s\n' "$(bb --version)"
  printf 'started_utc\t%s\n' "$(date -u +%FT%TZ)"
} >"$result_dir/provenance.tsv"

run_step() {
  local step=$1
  shift
  local started_ns ended_ns exit_code
  started_ns=$(date +%s%N)
  set +e
  (
    cd "$work_root/repo"
    /usr/bin/time -f 'real_seconds=%e\nuser_seconds=%U\nsystem_seconds=%S\nmax_rss_kb=%M' \
      -o "$result_dir/$step.time" \
      "$@"
  ) >"$result_dir/$step.stdout" 2>"$result_dir/$step.stderr"
  exit_code=$?
  set -e
  ended_ns=$(date +%s%N)
  {
    printf 'step\t%s\n' "$step"
    printf 'exit_code\t%s\n' "$exit_code"
    printf 'started_ns\t%s\n' "$started_ns"
    printf 'ended_ns\t%s\n' "$ended_ns"
    printf 'wall_ms\t%s\n' "$(((ended_ns - started_ns) / 1000000))"
  } >"$result_dir/$step.status.tsv"
  return "$exit_code"
}

run_step mcp-jvm-body \
  clojure -J-Xms64m -J-Xmx512m -M:clj-surgeon/mcp-test
run_step mcp-heap-config-self-test \
  make --no-print-directory mcp-heap-config-self-test
run_step clj-kondo-admission-path-self-test \
  make --no-print-directory clj-kondo-admission-path-self-test
run_step analyzer-contract-target-self-test \
  make --no-print-directory analyzer-contract-target-self-test
run_step cclsp-start-self-test \
  make --no-print-directory cclsp-start-self-test
run_step cclsp-client-audit-self-test \
  make --no-print-directory cclsp-client-audit-self-test

printf 'finished_utc\t%s\n' "$(date -u +%FT%TZ)" \
  >>"$result_dir/provenance.tsv"
find "$result_dir" -type f ! -name SHA256SUMS -print0 \
  | sort -z \
  | xargs -0 sha256sum >"$result_dir/SHA256SUMS"
