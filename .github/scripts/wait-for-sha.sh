#!/usr/bin/env bash
# Polls <base-url>/actuator/info until git.commit equals the expected SHA.
# Free instances can take a minute to wake, so failed requests are retried until the deadline.
set -euo pipefail

base_url="${1:?base URL}"
expected="${2:?expected SHA}"
timeout_seconds="${3:-900}"
deadline=$(( $(date +%s) + timeout_seconds ))

while [ "$(date +%s)" -lt "$deadline" ]; do
  commit="$(curl -fsS --max-time 30 "$base_url/actuator/info" | jq -r '.git.commit // empty' || true)"
  if [ "$commit" = "$expected" ]; then
    echo "$base_url serves $expected"
    exit 0
  fi
  echo "Waiting for $expected (currently: ${commit:-no answer})"
  sleep 15
done

echo "$base_url did not serve $expected within ${timeout_seconds}s" >&2
exit 1
