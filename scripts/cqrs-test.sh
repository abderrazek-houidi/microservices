#!/usr/bin/env bash
# CQRS / Axon end-to-end test through the API Gateway:
# commands -> aggregate -> events (Axon Server) -> projection (MySQL) -> queries.
set -euo pipefail

API=${GATEWAY:-http://localhost:8080}/api/cqrs/products
H='Content-Type: application/json'
# Write requests need the API Gateway account (reads are public).
AUTH="${ACHAT_USER:-admin}:${ACHAT_PASSWORD:-achat2026}"
code="CQRS-$RANDOM"
pass=0; fail=0
check() { if [ "$2" = "$3" ]; then echo "  [PASS] $1"; pass=$((pass+1)); else echo "  [FAIL] $1 (expected $3, got $2)"; fail=$((fail+1)); fi; }
field() { python -c "import json,sys; print(json.load(sys.stdin)$1)"; }

echo "1) CreateProductCommand"
id=$(curl -s -u "$AUTH" -X POST "$API" -H "$H" -d "{\"code\":\"$code\",\"libelle\":\"Demo laptop\",\"prix\":1200,\"quantite\":10,\"categorie\":\"IT\"}" | field "['productId']")
echo "     productId=$id"
sleep 1
check "read model created by the projection" "$(curl -s "$API/$id" | field "['quantite']")" "10"

echo "2) UpdateProductCommand + UpdateProductStockCommand"
curl -s -u "$AUTH" -o /dev/null -X PUT "$API/$id" -H "$H" -d "{\"code\":\"$code\",\"libelle\":\"Demo laptop v2\",\"prix\":1300,\"quantite\":0}"
curl -s -u "$AUTH" -o /dev/null -X PUT "$API/$id/stock" -H "$H" -d '{"delta":-4,"reason":"order"}'
sleep 1
view=$(curl -s "$API/$id")
check "price updated in read model" "$(echo "$view" | field "['prix']")" "1300.0"
check "stock updated in read model" "$(echo "$view" | field "['quantite']")" "6"

echo "3) Business rules enforced by the aggregate"
check "consume more than available -> 400" "$(curl -s -u "$AUTH" -o /dev/null -w '%{http_code}' -X PUT "$API/$id/stock" -H "$H" -d '{"delta":-99}')" "400"
check "delete while stock > 0 -> 400" "$(curl -s -u "$AUTH" -o /dev/null -w '%{http_code}' -X DELETE "$API/$id")" "400"
check "unknown aggregate -> 404" "$(curl -s -u "$AUTH" -o /dev/null -w '%{http_code}' -X PUT "$API/does-not-exist/stock" -H "$H" -d '{"delta":1}')" "404"

echo "4) Event sourcing: history read from Axon Server"
curl -s "$API/$id/events" | python -c "import json,sys
for e in json.load(sys.stdin): print('     #%d %s' % (e['sequence'], e['type']))"
check "3 events stored" "$(curl -s "$API/$id/events" | field ".__len__()")" "3"

echo "5) GetAllProductsQuery with search"
check "found by search" "$(curl -s "$API?search=$code" | field ".__len__()")" "1"

echo "6) Clean up: empty stock then DeleteProductCommand"
curl -s -u "$AUTH" -o /dev/null -X PUT "$API/$id/stock" -H "$H" -d '{"delta":-6,"reason":"clearance"}'
check "delete -> 204" "$(curl -s -u "$AUTH" -o /dev/null -w '%{http_code}' -X DELETE "$API/$id")" "204"
sleep 1
check "removed from read model -> 404" "$(curl -s -o /dev/null -w '%{http_code}' "$API/$id")" "404"

echo
echo "Result: $pass passed, $fail failed"
[ "$fail" -eq 0 ]
