#!/usr/bin/env bash
# End-to-end scenario against a running stack (docker compose up): two invoices go through the hub.
#  1. FA-2026-0042 matches its order and is posted in Sage X3.
#  2. FI-2026-0107 is 4 % above the order price: it is disputed, the buyer is e-mailed, accepts it,
#     and it is posted.
# Needs curl and jq. Exits with a non-zero status as soon as a step does not happen in time.
set -euo pipefail

GATEWAY=${GATEWAY:-http://localhost:8080}
KEYCLOAK=${KEYCLOAK:-http://localhost:8180}
DEMO_DIR=$(cd "$(dirname "$0")" && pwd)
TIMEOUT_SECONDS=${TIMEOUT_SECONDS:-90}

step() { printf '\n\033[1m== %s\033[0m\n' "$*"; }

token() {
  curl -fsS "$KEYCLOAK/realms/invoice-hub/protocol/openid-connect/token" \
    -d client_id=invoice-hub-cli -d grant_type=password \
    -d username="$1" -d password=demo | jq -r .access_token
}

upload() {
  curl -fsS -X POST "$GATEWAY/api/v1/invoices" \
    -H "Authorization: Bearer $AP_CLERK" -H 'Content-Type: application/xml' \
    --data-binary @"$DEMO_DIR/invoices/$1" | jq -r .id
}

# wait_for <description> <token> <path> <jq filter that must print "true">
wait_for() {
  local description=$1 bearer=$2 path=$3 filter=$4 body
  for ((i = 0; i < TIMEOUT_SECONDS; i++)); do
    body=$(curl -sS "$GATEWAY$path" -H "Authorization: Bearer $bearer" || true)
    if [[ $(jq -r "$filter" <<<"$body" 2>/dev/null) == "true" ]]; then
      echo "   $description"
      LAST_BODY=$body
      return 0
    fi
    sleep 1
  done
  echo "   FAILED: $description did not happen within $TIMEOUT_SECONDS s. Last answer: $body" >&2
  exit 1
}

step "Tokens for the accounts payable clerk and the buyer ACH02 (Keycloak, realm invoice-hub)"
AP_CLERK=$(token ap.clerk)
BUYER=$(token buyer.ach02)
echo "   ok"

step "1. FA-2026-0042, Cartonnages du Centre SA, order CF26000123"
FIRST=$(upload FA-2026-0042.xml)
echo "   accepted by invoice-intake, id $FIRST"
wait_for "matched against the order and the receipt" "$AP_CLERK" "/api/v1/matches/$FIRST" \
  '.status == "MATCHED" or .status == "POSTED"'
wait_for "posted in Sage X3" "$AP_CLERK" "/api/v1/postings/$FIRST" '.status == "POSTED"'
echo "   Sage X3 document: $(jq -r .x3DocumentNumber <<<"$LAST_BODY")"

step "2. FI-2026-0107, Imprimerie Démo SARL, order CF26000124, price 12.90 instead of 12.40"
SECOND=$(upload FI-2026-0107.xml)
echo "   accepted by invoice-intake, id $SECOND"
wait_for "disputed: price above the 2 % tolerance" "$BUYER" "/api/v1/matches/$SECOND" '.status == "DISPUTED"'
jq -r '.discrepancies[] | "   - line \(.lineNumber): \(.kind), \(.actual) vs \(.expected) (+\(.variancePercent) %)"' <<<"$LAST_BODY"
wait_for "buyer ACH02 e-mailed" "$AP_CLERK" "/api/v1/notifications?invoiceId=$SECOND" \
  'any(.[]; .status == "SENT" and .kind == "DISPUTE_TO_DECIDE")'

step "The buyer accepts the new price"
curl -fsS -X POST "$GATEWAY/api/v1/matches/$SECOND/decision" \
  -H "Authorization: Bearer $BUYER" -H 'Content-Type: application/json' \
  -d '{"decision":"ACCEPT","comment":"Hausse du prix du film négociée en novembre"}' >/dev/null
wait_for "posted in Sage X3 after the decision" "$AP_CLERK" "/api/v1/postings/$SECOND" '.status == "POSTED"'
echo "   Sage X3 document: $(jq -r .x3DocumentNumber <<<"$LAST_BODY")"

step "Done. E-mails: http://localhost:8025, traces: http://localhost:16686"
