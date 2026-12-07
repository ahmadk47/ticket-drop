#!/usr/bin/env bash
# Writes the logs of every pod of a Helm release to <out-dir>/<component>-<pod>.log,
# so check-logs.sh can scan them the same way as the docker-compose process logs.
set -uo pipefail

NAMESPACE="${1:?namespace}"
OUT_DIR="${2:-logs}"
mkdir -p "$OUT_DIR"

kubectl -n "$NAMESPACE" get pods -o wide || true
for POD in $(kubectl -n "$NAMESPACE" get pods -o jsonpath='{.items[*].metadata.name}'); do
  COMPONENT=$(kubectl -n "$NAMESPACE" get pod "$POD" -o jsonpath='{.metadata.labels.app\.kubernetes\.io/name}')
  kubectl -n "$NAMESPACE" logs "$POD" --all-containers=true --prefix=false > "$OUT_DIR/${COMPONENT:-pod}-${POD}.log" 2>&1 || true
done
ls -l "$OUT_DIR"
