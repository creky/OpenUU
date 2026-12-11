#!/usr/bin/env bash
# Builds the universal HarmonyOS NEXT / HarmonyOS PC native controller HAP
# (`phone` Snug Touch Workbench + `tablet` + `2in1` HarmonyOS PC Multi-Window Workbench).
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OHOS_APP_DIR="$ROOT_DIR/apps/ohos"
BUILD_MODE="${OHOS_BUILD_MODE:-release}"

export PATH="/opt/homebrew/opt/rustup/bin:$HOME/.cargo/bin:/opt/homebrew/bin:/usr/local/bin:$PATH"

DEVECO_APP="${DEVECO_APP:-/Applications/DevEco-Studio.app}"
if [ ! -d "$DEVECO_APP" ]; then
  echo "ERROR: DevEco Studio not found at $DEVECO_APP" >&2
  exit 1
fi

export DEVECO_SDK_HOME="${DEVECO_SDK_HOME:-$DEVECO_APP/Contents/sdk}"
NODE_HOME="$DEVECO_APP/Contents/tools/node"
OHPM_BIN="$DEVECO_APP/Contents/tools/ohpm/bin/ohpm"
HVIGORW_BIN="$DEVECO_APP/Contents/tools/hvigor/bin/hvigorw"
OHOS_LLVM="$DEVECO_SDK_HOME/default/openharmony/native/llvm/bin"

export NODE_HOME
export PATH="$NODE_HOME/bin:$DEVECO_APP/Contents/tools/ohpm/bin:$DEVECO_APP/Contents/tools/hvigor/bin:$DEVECO_SDK_HOME/default/openharmony/toolchains:$PATH"

echo "==> [1/4] Ensuring Rust target aarch64-unknown-linux-ohos is installed..."
if ! rustup target list --installed | grep -q "^aarch64-unknown-linux-ohos$"; then
  rustup target add aarch64-unknown-linux-ohos
fi

echo "==> [2/4] Cross-compiling openuu-core -> aarch64-unknown-linux-ohos (release)..."
export CC_aarch64_unknown_linux_ohos="$OHOS_LLVM/aarch64-unknown-linux-ohos-clang"
export CXX_aarch64_unknown_linux_ohos="$OHOS_LLVM/aarch64-unknown-linux-ohos-clang++"
export AR_aarch64_unknown_linux_ohos="$OHOS_LLVM/llvm-ar"
export RANLIB_aarch64_unknown_linux_ohos="$OHOS_LLVM/llvm-ranlib"
export CARGO_TARGET_AARCH64_UNKNOWN_LINUX_OHOS_LINKER="$OHOS_LLVM/aarch64-unknown-linux-ohos-clang"

cargo build --manifest-path "$ROOT_DIR/Cargo.toml" -p openuu-core --target aarch64-unknown-linux-ohos --release

echo "==> [3/4] Installing HarmonyOS ohpm package links..."
(
  cd "$OHOS_APP_DIR"
  "$OHPM_BIN" install --all
)

echo "==> [4/5] Building HarmonyOS HAP ($BUILD_MODE) via hvigorw..."
(
  cd "$OHOS_APP_DIR"
  "$HVIGORW_BIN" assembleHap --mode module -p product=default -p buildMode="$BUILD_MODE" --no-daemon
)

echo "==> [5/5] Building HarmonyOS AppGallery Connect APP bundle ($BUILD_MODE) via hvigorw..."
(
  cd "$OHOS_APP_DIR"
  "$HVIGORW_BIN" assembleApp --mode project -p product=default -p buildMode="$BUILD_MODE" --no-daemon
)

HAP_OUT="$OHOS_APP_DIR/entry/build/default/outputs/default/entry-default-unsigned.hap"
SIGNED_HAP_OUT="$OHOS_APP_DIR/entry/build/default/outputs/default/entry-default-signed.hap"
APP_OUT="$OHOS_APP_DIR/build/outputs/default/ohos-default-unsigned.app"
SIGNED_APP_OUT="$OHOS_APP_DIR/build/outputs/default/ohos-default-signed.app"
mkdir -p "$ROOT_DIR/build"

SIGN_DIR="${OHOS_SIGN_DIR:-$HOME/.openuu-ohos-signing}"
SIGN_TOOL="$DEVECO_SDK_HOME/default/openharmony/toolchains/lib/hap-sign-tool.jar"
JAVA_BIN="$DEVECO_APP/Contents/jbr/Contents/Home/bin/java"
HAS_LOCAL_SIGN=0
if [ -f "$SIGN_DIR/openuu_release.p12" ] && [ -f "$SIGN_DIR/OpenUU_Release.cer" ] && [ -f "$SIGN_DIR/OpenUU_Release_ProfileRelease.p7b" ] && [ -f "$SIGN_TOOL" ]; then
  HAS_LOCAL_SIGN=1
fi

if [ -f "$SIGNED_HAP_OUT" ]; then
  cp -f "$SIGNED_HAP_OUT" "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap"
  echo "==> Built signed HarmonyOS HAP: $ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap"
elif [ -f "$HAP_OUT" ]; then
  cp -f "$HAP_OUT" "$ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.hap"
  echo "==> Built unsigned HarmonyOS HAP: $ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.hap"

  if [ "$HAS_LOCAL_SIGN" -eq 1 ]; then
    echo "==> Signing HarmonyOS HAP with local Release certificate..."
    "$JAVA_BIN" -jar "$SIGN_TOOL" sign-app \
      -mode localSign \
      -keyAlias openuu_release \
      -keyPwd "${OHOS_SIGN_PWD:-OpenUU2026!}" \
      -appCertFile "$SIGN_DIR/OpenUU_Release.cer" \
      -profileFile "$SIGN_DIR/OpenUU_Release_ProfileRelease.p7b" \
      -inFile "$ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.hap" \
      -signAlg SHA256withECDSA \
      -keystoreFile "$SIGN_DIR/openuu_release.p12" \
      -keystorePwd "${OHOS_SIGN_PWD:-OpenUU2026!}" \
      -outFile "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap"
    echo "==> Signed HarmonyOS HAP ready: $ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap"
  fi
else
  echo "ERROR: Expected HAP output not found under $OHOS_APP_DIR/entry/build/default/outputs/default/" >&2
  exit 1
fi

if [ -f "$SIGNED_APP_OUT" ]; then
  cp -f "$SIGNED_APP_OUT" "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.app"
  echo "==> Built signed AppGallery Connect APP: $ROOT_DIR/build/OpenUU-HarmonyOS-arm64.app"
elif [ -f "$APP_OUT" ]; then
  cp -f "$APP_OUT" "$ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.app"
  echo "==> Built unsigned AppGallery Connect APP: $ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.app"

  if [ "$HAS_LOCAL_SIGN" -eq 1 ]; then
    echo "==> Signing AppGallery Connect APP bundle with local Release certificate..."
    # Ensure the inner module HAP inside the .app archive is also Release-signed before signing the outer .app
    APP_STAGE_DIR="$(mktemp -d)"
    unzip -q "$ROOT_DIR/build/OpenUU-HarmonyOS-unsigned-arm64.app" -d "$APP_STAGE_DIR"
    INNER_HAP="$(find "$APP_STAGE_DIR" -maxdepth 2 -name '*.hap' | head -n 1)"
    if [ -n "$INNER_HAP" ] && [ -f "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap" ]; then
      cp -f "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.hap" "$INNER_HAP"
    fi
    REPACK_APP="$APP_STAGE_DIR/repacked.app"
    (cd "$APP_STAGE_DIR" && zip -q -r "$REPACK_APP" . -x "repacked.app")
    "$JAVA_BIN" -jar "$SIGN_TOOL" sign-app \
      -mode localSign \
      -keyAlias openuu_release \
      -keyPwd "${OHOS_SIGN_PWD:-OpenUU2026!}" \
      -appCertFile "$SIGN_DIR/OpenUU_Release.cer" \
      -profileFile "$SIGN_DIR/OpenUU_Release_ProfileRelease.p7b" \
      -inFile "$REPACK_APP" \
      -inForm zip \
      -signAlg SHA256withECDSA \
      -keystoreFile "$SIGN_DIR/openuu_release.p12" \
      -keystorePwd "${OHOS_SIGN_PWD:-OpenUU2026!}" \
      -outFile "$ROOT_DIR/build/OpenUU-HarmonyOS-arm64.app"
    rm -rf "$APP_STAGE_DIR"
    echo "==> Signed AppGallery Connect APP ready: $ROOT_DIR/build/OpenUU-HarmonyOS-arm64.app"
  fi
fi

if [ -f "$SIGN_DIR/OpenUU_Release.cer" ] && command -v openssl >/dev/null 2>&1; then
  echo ""
  echo "==> Release Certificate Fingerprints (for MIIT ICP APP Filing / AGC):"
  openssl x509 -in "$SIGN_DIR/OpenUU_Release.cer" -noout -fingerprint -sha256
  openssl x509 -in "$SIGN_DIR/OpenUU_Release.cer" -noout -fingerprint -md5
fi

ls -lh "$ROOT_DIR"/build/OpenUU-HarmonyOS*.hap "$ROOT_DIR"/build/OpenUU-HarmonyOS*.app 2>/dev/null || ls -lh "$ROOT_DIR"/build/OpenUU-HarmonyOS*.hap
