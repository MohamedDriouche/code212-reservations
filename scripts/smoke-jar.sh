#!/usr/bin/env bash
set -euo pipefail
port="${1:-18080}"
sha256sum -c artifact.sha256
java -jar reservations-1.0.0.jar "$port" > smoke.log 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true' EXIT
for i in $(seq 1 30); do
    kill -0 "$pid" || { cat smoke.log; exit 1; }
    code=$(curl -s --max-time 2 -o health.txt -w '%{http_code}' "http://127.0.0.1:$port/health" || true)
    if [[ "$code" == 200 && "$(cat health.txt)" == ok ]]; then
        echo "HTTP 200, body=ok, SHA-256 vérifié"; exit 0
    fi
    sleep 1
done
cat smoke.log; exit 1
