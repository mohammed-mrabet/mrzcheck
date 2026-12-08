#!/usr/bin/env bash
# Lance les tests Appium sur l'émulateur ou l'appareil connecté (adb).
# Prérequis : APK construit (./gradlew assembleDebug), Appium 2+ avec le pilote uiautomator2,
# dépendances Python de tests/e2e/requirements.txt.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export APP_PATH="${APP_PATH:-$ROOT/app/build/outputs/apk/debug/app-debug.apk}"
export APPIUM_URL="${APPIUM_URL:-http://127.0.0.1:4723}"
mkdir -p "$ROOT/tests/e2e/reports"

appium --log "$ROOT/tests/e2e/reports/appium.log" --log-no-colors &
APPIUM_PID=$!
trap 'kill $APPIUM_PID 2>/dev/null || true' EXIT

for _ in $(seq 1 60); do
  curl -sf "$APPIUM_URL/status" >/dev/null && break
  sleep 1
done
curl -sf "$APPIUM_URL/status" >/dev/null || { echo "Appium n'a pas démarré"; exit 1; }

cd "$ROOT/tests/e2e"
python -m pytest
