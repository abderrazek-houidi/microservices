#!/usr/bin/env bash
# Load balancing test: sends requests through the API Gateway and counts which
# instance answered each one (X-Instance header), then checks the Feign calls
# from product-service to stock-service using the Prometheus metrics.
#
# Usage: scripts/load-balancing-test.sh [requests]   (default 20)
set -euo pipefail

GATEWAY=${GATEWAY:-http://localhost:8080}
PROMETHEUS=${PROMETHEUS:-http://localhost:9090}
N=${1:-20}
PAUSE=0.25   # stay under the rate limiter (5 req/s per instance)

count_instances() {
  local url=$1
  for _ in $(seq 1 "$N"); do
    curl -s -o /dev/null -D - "$url" | tr -d '\r' | awk -F': ' 'tolower($1)=="x-instance" {print $2}'
    sleep "$PAUSE"
  done | sort | uniq -c | awk '{printf "    %-45s %3d requests\n", $2, $1}'
}

stock_calls_by_instance() {
  curl -s "$PROMETHEUS/api/v1/query" \
    --data-urlencode 'query=sum by (instance) (http_server_requests_seconds_count{application="stock-service",uri="/stocks/{stockId}"})' \
    | python -c 'import json,sys
for r in json.load(sys.stdin)["data"]["result"]:
    print(r["metric"]["instance"], int(float(r["value"][1])))'
}

echo "1) Gateway -> product-service ($N x GET /api/produits/1)   [1 replica: all on the same instance]"
count_instances "$GATEWAY/api/produits/1"

echo
echo "2) Gateway -> stock-service ($N x GET /api/stocks/1)"
count_instances "$GATEWAY/api/stocks/1"

echo
echo "3) product-service -> stock-service through OpenFeign ($N x GET /api/produits/3)"
sleep 7   # let Prometheus scrape the calls of step 2 first
before=$(stock_calls_by_instance)
for _ in $(seq 1 "$N"); do curl -s -o /dev/null "$GATEWAY/api/produits/3"; sleep "$PAUSE"; done
sleep 7   # wait for the next Prometheus scrape (every 5 s)
after=$(stock_calls_by_instance)
join <(echo "$before" | sort) <(echo "$after" | sort) \
  | awk '{printf "    %-45s %3d calls\n", $1, $3 - $2}'

echo
echo "Expected: stock-service (2 replicas) gets an even split (round robin), from the gateway and from Feign."
echo "Grafana: http://localhost:3000/d/achat-overview (row 'Load balancing')"
