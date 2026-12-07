#!/usr/bin/env bash
# Post-deploy log check: counts ERROR and WARN lines in each process log under logs/
# (written by .github/actions/deploy-stack), prints them deduplicated and fails if any exist.
set -uo pipefail

LOG_DIR="${1:-logs}"
ERROR_PAT='(^|[[:space:]]|\[)ERROR(\]|[[:space:]]|:|$)'
WARN_PAT='(^|[[:space:]]|\[)WARN(ING)?(\]|[[:space:]]|:|$)'
# Drop the timestamp/thread prefix so the same message from many threads collapses to one line.
STRIP_PREFIX='s/^.*\][[:space:]]*//'

TOTAL_ERRORS=0
TOTAL_WARNS=0

echo "========================================================"
echo "  DEPLOYMENT LOG CHECK (${LOG_DIR})"
echo "========================================================"

for LOG in "$LOG_DIR"/*.log; do
  [ -f "$LOG" ] || continue
  SERVICE=$(basename "$LOG" .log)
  echo ""
  echo "  SERVICE: $SERVICE"
  echo "--------------------------------------------------------"

  E_RAW=$(grep -ciE "$ERROR_PAT" "$LOG" || true)
  W_RAW=$(grep -ciE "$WARN_PAT" "$LOG" || true)

  if [ "$E_RAW" -gt 0 ]; then
    echo "  ERRORs: $E_RAW occurrences"
    grep -iE "$ERROR_PAT" "$LOG" | sed "$STRIP_PREFIX" | sort | uniq -c | sort -rn
  else
    echo "  ERRORs: 0"
  fi
  if [ "$W_RAW" -gt 0 ]; then
    echo "  WARNs:  $W_RAW occurrences"
    grep -iE "$WARN_PAT" "$LOG" | sed "$STRIP_PREFIX" | sort | uniq -c | sort -rn
  else
    echo "  WARNs:  0"
  fi

  TOTAL_ERRORS=$((TOTAL_ERRORS + E_RAW))
  TOTAL_WARNS=$((TOTAL_WARNS + W_RAW))
done

echo ""
echo "========================================================"
echo "  Total ERRORs : $TOTAL_ERRORS"
echo "  Total WARNs  : $TOTAL_WARNS"
echo "========================================================"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "### Log check: ${TOTAL_ERRORS} errors, ${TOTAL_WARNS} warnings" >> "$GITHUB_STEP_SUMMARY"
fi

[ "$TOTAL_ERRORS" -eq 0 ] && [ "$TOTAL_WARNS" -eq 0 ]
