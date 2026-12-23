#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CRATE_DIR="$ROOT_DIR/rust/launcher-core"
JNI_DIR="$ROOT_DIR/app/src/main/jniLibs"

export PATH="$HOME/.cargo/bin:$PATH"

if [ -z "${ANDROID_NDK_HOME:-}" ]; then
  SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
  if [ -d "$SDK_DIR/ndk" ]; then
    ANDROID_NDK_HOME="$(find "$SDK_DIR/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
  fi
fi

if [ -z "${ANDROID_NDK_HOME:-}" ] || [ ! -d "$ANDROID_NDK_HOME" ]; then
  echo "error: Android NDK not found. Set ANDROID_NDK_HOME or install an NDK via sdkmanager." >&2
  exit 1
fi

HOST_TAG="linux-x86_64"
TOOLCHAIN="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$HOST_TAG/bin"
if [ ! -d "$TOOLCHAIN" ]; then
  echo "error: NDK toolchain not found at $TOOLCHAIN" >&2
  exit 1
fi

API_LEVEL="${ANDROID_MIN_SDK:-26}"

build_target() {
  local triple="$1"
  local abi="$2"
  local cc_prefix="$3"
  local linker="$TOOLCHAIN/${cc_prefix}${API_LEVEL}-clang"
  local target_env
  target_env="$(echo "$triple" | tr '[:lower:]-' '[:upper:]_')"

  if [ ! -f "$linker" ]; then
    echo "error: linker not found: $linker" >&2
    exit 1
  fi

  echo "==> Building launcher-core for $triple ($abi)"
  env \
    "CARGO_TARGET_${target_env}_LINKER=$linker" \
    "CC_${triple//-/_}=$linker" \
    "AR_${triple//-/_}=$TOOLCHAIN/llvm-ar" \
    cargo build \
      --manifest-path "$CRATE_DIR/Cargo.toml" \
      --release \
      --target "$triple"

  mkdir -p "$JNI_DIR/$abi"
  cp "$CRATE_DIR/target/$triple/release/liblauncher_core.so" \
    "$JNI_DIR/$abi/liblauncher_core.so"
}

build_target "aarch64-linux-android" "arm64-v8a" "aarch64-linux-android"
build_target "armv7-linux-androideabi" "armeabi-v7a" "armv7a-linux-androideabi"
build_target "x86_64-linux-android" "x86_64" "x86_64-linux-android"

echo "Rust core built successfully."
