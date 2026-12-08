#!/usr/bin/env bash
set -euo pipefail

repo_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
cd -- "$repo_dir"

compose=(docker compose --project-name "todomanager-smoke-$$")
base_url=http://127.0.0.1:8080
curl_local=(curl --noproxy '*' --fail --silent --show-error --max-time 3
  --retry 20 --retry-all-errors --retry-delay 1 --retry-max-time 30)

cleanup() {
  local status=$?
  if (( status != 0 )); then
    "${compose[@]}" logs --no-color app || true
  fi
  if ! "${compose[@]}" down --timeout 5; then
    if (( status == 0 )); then status=1; fi
  fi
  exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

"${compose[@]}" up --build --detach

health=$("${curl_local[@]}" "$base_url/health")
if [[ "$health" != UP ]]; then
  printf 'Unexpected response from /health.\n' >&2
  exit 1
fi

home=$("${curl_local[@]}" "$base_url/")
if [[ "$home" != *'>All lists</h1>'* ]]; then
  printf 'The home page did not render the todo list overview.\n' >&2
  exit 1
fi

test "$("${compose[@]}" port app 8080)" = '127.0.0.1:8080'
test "$("${compose[@]}" exec -T app id -u)" = '10001'
printf 'Health, todo list overview, loopback publishing and runtime UID verified.\n'
