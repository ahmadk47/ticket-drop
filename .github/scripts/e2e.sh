#!/usr/bin/env bash
# End-to-end checks against a deployed stack (see .github/actions/deploy-stack).
# Walks the flows from the README: list events, reserve, double-booking, pay, decline.
set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8090}"
EVENT_ID="${EVENT_ID:-1}"
PASSED=0
FAILED=0

pass() { echo "  PASS  $1"; PASSED=$((PASSED + 1)); }
fail() { echo "  FAIL  $1"; FAILED=$((FAILED + 1)); }

# request METHOD PATH [BODY] -> sets STATUS and BODY
request() {
  local out
  out=$(curl -s -w '\n%{http_code}' -X "$1" "${BASE_URL}$2" -H 'Content-Type: application/json' ${3:+-d "$3"})
  STATUS=$(tail -n1 <<< "$out")
  BODY=$(sed '$d' <<< "$out")
}

# wait_for_status ORDER_ID EXPECTED -> 0 when the order reaches EXPECTED within 30 s
wait_for_status() {
  local status=""
  for _ in $(seq 1 30); do
    status=$(curl -s "${BASE_URL}/orders/$1" | jq -r '.status')
    [ "$status" = "$2" ] && return 0
    sleep 1
  done
  echo "    order $1 is $status, expected $2"
  return 1
}

echo "E2E against ${BASE_URL}"

# Use seats that are still free, so the checks also pass on a deployment that was tested before.
read -r SEAT_A SEAT_B SEAT_C <<< "$(curl -s "${BASE_URL}/events/${EVENT_ID}/seats" | jq -r '[.[] | select(.status == "FREE") | .id][:3] | map(tostring) | join(" ")')"
if [ -z "${SEAT_C:-}" ]; then echo "  FAIL  event ${EVENT_ID} has fewer than 3 free seats"; exit 1; fi

request GET /events
if [ "$STATUS" = 200 ] && [ "$(jq 'length' <<< "$BODY")" -gt 0 ]; then pass "events are listed"; else fail "events are listed (HTTP $STATUS)"; fi

request POST "/events/${EVENT_ID}/reservations" "{\"customerRef\":\"customer1\",\"seatIds\":[${SEAT_A},${SEAT_B}]}"
ORDER_OK=$(jq -r '.orderId // empty' <<< "$BODY" 2>/dev/null)
if [ "$STATUS" = 201 ] && [ -n "$ORDER_OK" ]; then pass "seats ${SEAT_A},${SEAT_B} reserved (order $ORDER_OK)"; else fail "reserve seats ${SEAT_A},${SEAT_B} (HTTP $STATUS)"; fi

request POST "/events/${EVENT_ID}/reservations" "{\"customerRef\":\"customer3\",\"seatIds\":[${SEAT_B}]}"
if [ "$STATUS" = 409 ]; then pass "held seat cannot be booked twice"; else fail "double booking rejected (HTTP $STATUS)"; fi

if [ -n "$ORDER_OK" ]; then
  request POST "/orders/${ORDER_OK}/payment"
  if [ "$STATUS" = 202 ]; then pass "payment accepted"; else fail "payment accepted (HTTP $STATUS)"; fi
  if wait_for_status "$ORDER_OK" PAID; then pass "order $ORDER_OK is PAID"; else fail "order $ORDER_OK reaches PAID"; fi
fi

request POST "/events/${EVENT_ID}/reservations" "{\"customerRef\":\"customer2\",\"seatIds\":[${SEAT_C}]}"
ORDER_DECLINED=$(jq -r '.orderId // empty' <<< "$BODY" 2>/dev/null)
if [ "$STATUS" = 201 ] && [ -n "$ORDER_DECLINED" ]; then
  pass "seat ${SEAT_C} reserved for customer2 (order $ORDER_DECLINED)"
  request POST "/orders/${ORDER_DECLINED}/payment"
  if wait_for_status "$ORDER_DECLINED" FAILED; then pass "customer2 payment is declined"; else fail "customer2 payment is declined"; fi
else
  fail "reserve seat ${SEAT_C} for customer2 (HTTP $STATUS)"
fi

request GET "/admin/events/${EVENT_ID}/stats"
if [ "$STATUS" = 200 ]; then pass "admin stats available"; else fail "admin stats available (HTTP $STATUS)"; fi

echo ""
echo "E2E result: ${PASSED} passed, ${FAILED} failed"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "### E2E: ${PASSED} passed, ${FAILED} failed" >> "$GITHUB_STEP_SUMMARY"
fi
[ "$FAILED" -eq 0 ]
