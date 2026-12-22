#!/usr/bin/env sh
# Copyright (c) 2026 Rain的Java大神之路
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)

if [ ! -d "$ROOT/frontend/node_modules" ]; then
  (cd "$ROOT/frontend" && npm install)
fi

(cd "$ROOT/backend" && mvn spring-boot:run) &
BACKEND_PID=$!
(cd "$ROOT/frontend" && npm run dev -- --host 127.0.0.1) &
FRONTEND_PID=$!

cleanup() {
  kill "$BACKEND_PID" "$FRONTEND_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

printf '%s\n' '后端健康检查: http://localhost:8080/actuator/health'
printf '%s\n' '演示页面:     http://localhost'

wait
