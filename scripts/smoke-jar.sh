#!/usr/bin/env bash
set -euo pipefail
port="${1:-18080}"
[[ "$port" =~ ^[0-9]{4,5}$ ]] && (( 10#$port >= 1024 && 10#$port <= 65535 )) || { echo "Port invalide"; exit 1; }
if (echo > "/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
    echo "Port déjà occupé : $port"; exit 1
fi
sha256sum -c artifact.sha256
sha256sum reservations-1.0.0.jar > promoted.sha256
cmp artifact.sha256 promoted.sha256
echo "TP6_RECETTE_START port=$port"
java -jar reservations-1.0.0.jar "$port" > smoke.log 2>&1 &
pid=$!
cleanup() {
    if kill -0 "$pid" 2>/dev/null; then
        kill "$pid" 2>/dev/null || true
        for i in $(seq 1 10); do
            kill -0 "$pid" 2>/dev/null || break
            sleep 0.2
        done
        if kill -0 "$pid" 2>/dev/null; then kill -KILL "$pid" 2>/dev/null || true; fi
    fi
    wait "$pid" 2>/dev/null || true
    echo "TP6_PROCESS_STOPPED"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
for i in $(seq 1 30); do
    kill -0 "$pid" || { cat smoke.log; exit 1; }
    code=$(curl -s --max-time 2 -o health.txt -w '%{http_code}' "http://127.0.0.1:$port/health" || true)
    printf '%s\n' "$code" > http-status.txt
    if [[ "$code" == 200 && "$(cat health.txt)" == ok ]]; then
        echo "TP6_HTTP_STATUS=200"
        echo "TP6_HEALTH=ok"
        echo "SHA-256 vérifié, HTTP 200, body=ok"
        exit 0
    fi
    sleep 1
done
cat smoke.log
exit 1
