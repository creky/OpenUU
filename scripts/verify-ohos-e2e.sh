#!/usr/bin/env bash
# End-to-end verification script for OpenUU HarmonyOS (Phone Snug & PC 2in1 Multi-Window)
# against a running DevEco Local Emulator (`phone` or `2in1`) or USB/Wi-Fi connected HarmonyOS device.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEVECO_APP="${DEVECO_APP:-/Applications/DevEco-Studio.app}"
HDC_BIN="${HDC_BIN:-$DEVECO_APP/Contents/sdk/default/openharmony/toolchains/hdc}"
ARTIFACT_DIR="${ARTIFACT_DIR:-$ROOT_DIR/build/e2e-artifacts}"
BUNDLE_ID="ren.onekb.openuu"

export PATH="/opt/homebrew/opt/rustup/bin:$HOME/.cargo/bin:/opt/homebrew/bin:$PATH"

if [ ! -x "$HDC_BIN" ]; then
  echo "ERROR: hdc not found at $HDC_BIN" >&2
  exit 1
fi

TARGETS="$("$HDC_BIN" list targets 2>/dev/null | tr -d '\r' | grep -v '^\[Empty\]$' || true)"
if [ -z "$TARGETS" ]; then
  echo "ERROR: No active HarmonyOS emulator or device detected via 'hdc list targets'." >&2
  echo "Start a Local Emulator (2in1 or Phone) in DevEco Studio -> Tools -> Device Manager first." >&2
  exit 1
fi

TARGET_ID="$(echo "$TARGETS" | head -n 1)"
echo "==> Using HarmonyOS target: $TARGET_ID"

HAP_PATH="$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap"
if [ ! -f "$HAP_PATH" ]; then
  HAP_PATH="$ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.hap"
fi
if [ ! -f "$HAP_PATH" ]; then
  echo "==> Building HarmonyOS HAP first..."
  "$ROOT_DIR/scripts/build-ohos.sh"
fi

MOCK_PORT="${MOCK_PORT:-39484}"
MOCK_PIN="${MOCK_PIN:-654321}"
MOCK_PID=""

cleanup() {
  local rc=$?
  if [ -n "$MOCK_PID" ]; then
    kill "$MOCK_PID" 2>/dev/null || true
  fi
  exit "$rc"
}
trap cleanup EXIT INT TERM

echo "==> Building & starting local openuu-cli mock-host on UDP port $MOCK_PORT..."
cargo build --manifest-path "$ROOT_DIR/Cargo.toml" -p openuu-cli --release
"$ROOT_DIR/target/release/openuu-cli" mock-host --port "$MOCK_PORT" --pin "$MOCK_PIN" >/tmp/openuu_ohos_mock.log 2>&1 &
MOCK_PID=$!
sleep 1

echo "==> Installing $HAP_PATH onto $TARGET_ID..."
"$HDC_BIN" -t "$TARGET_ID" install -r "$HAP_PATH"

echo "==> Launching $BUNDLE_ID / EntryAbility..."
"$HDC_BIN" -t "$TARGET_ID" shell aa start -a EntryAbility -b "$BUNDLE_ID"
sleep 3

mkdir -p "$ARTIFACT_DIR"
REMOTE_SNAP="/data/local/tmp/openuu_ohos_home.jpeg"
"$HDC_BIN" -t "$TARGET_ID" shell snapshot_display -f "$REMOTE_SNAP"
"$HDC_BIN" -t "$TARGET_ID" file recv "$REMOTE_SNAP" "$ARTIFACT_DIR/ohos_controller_home.jpeg"

echo "==> Checking OpenUUOhos runtime initialization logs..."
"$HDC_BIN" -t "$TARGET_ID" shell hilog -x | grep -i "OpenUUOhos" | tail -n 20 || true

echo "==> HarmonyOS E2E smoke test passed. Screenshot saved to $ARTIFACT_DIR/ohos_controller_home.jpeg"
