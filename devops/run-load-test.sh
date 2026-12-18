#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

port="${KATA7_PORT:-8080}"
base_url="http://127.0.0.1:$port"
reports="target/locust"
jar="applications/videogame-service/target/videogame-service-1.0.jar"
mkdir -p "$reports"

if curl --silent --max-time 1 --output /dev/null "$base_url/health"; then
    echo "Port $port already serves HTTP. Choose a free port with KATA7_PORT." >&2
    exit 1
fi

java -jar "$jar" load-test 127.0.0.1 "$port" > "$reports/service.log" 2>&1 &
service_pid=$!
trap 'kill "$service_pid" 2>/dev/null || true; wait "$service_pid" 2>/dev/null || true' EXIT

ready=false
for attempt in {1..30}; do
    if ! kill -0 "$service_pid" 2>/dev/null; then
        break
    fi
    if curl --fail --silent --max-time 1 --output /dev/null "$base_url/health"; then
        ready=true
        break
    fi
    sleep 1
done

if [[ "$ready" != true ]]; then
    echo "The videogame service failed to start. See $reports/service.log." >&2
    cat "$reports/service.log" >&2
    exit 1
fi

python -m locust --locustfile devops/locust/locustfile.py --headless --host "$base_url" \
    --users 25 --spawn-rate 5 --run-time 30s --stop-timeout 5 --exit-code-on-error 1 \
    --csv "$reports/catalog" --html "$reports/catalog.html" --only-summary
