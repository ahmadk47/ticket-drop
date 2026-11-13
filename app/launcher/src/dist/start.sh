#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[ -f config/keystores.env ] && source config/keystores.env
exec java ${JAVA_OPTS:-} -jar ticket-drop.jar --spring.config.additional-location=optional:file:config/ "$@"
