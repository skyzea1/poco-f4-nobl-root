#!/usr/bin/env bash
# Fetch Android NDK r29 for poco-f4-nobl-root (Codespace + Actions).
# Mirrors the workflow's nttld/setup-ndk@v1 but works inside devcontainer.
set -euo pipefail
NDK_VER="29.0.13599879"
NDK_DIR="${ANDROID_NDK_HOME:-$HOME/.android-ndk-r29}"
# Also support workspace-local path used by devcontainer.json
WS_LOCAL="${PWD}/.android-ndk-r29"
TARGET_DIR="${NDK_DIR}"
if [[ "$PWD" == *"/workspaces/"* ]]; then
  TARGET_DIR="$WS_LOCAL"
fi
if [[ -x "$TARGET_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android31-clang" ]]; then
  echo "NDK r29 already at $TARGET_DIR"
  exit 0
fi
echo "Fetching NDK r29 ($NDK_VER) -> $TARGET_DIR"
mkdir -p "$(dirname "$TARGET_DIR")"
TMP_ZIP="/tmp/android-ndk-r29-linux.zip"
URL="https://dl.google.com/android/repository/android-ndk-r${NDK_VER:0:2}-linux.zip"
# r29 URL is ...android-ndk-r29-linux.zip regardless of patch
URL="https://dl.google.com/android/repository/android-ndk-r29-linux.zip"
if [[ ! -f "$TMP_ZIP" ]]; then
  curl -fsSL -o "$TMP_ZIP" "$URL"
fi
rm -rf "$TARGET_DIR"
mkdir -p "$TARGET_DIR"
unzip -q "$TMP_ZIP" -d /tmp
# zip contains android-ndk-r29/
mv /tmp/android-ndk-r29/* "$TARGET_DIR"/
rm -rf /tmp/android-ndk-r29
echo "NDK r29 ready: $TARGET_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android31-clang"
"$TARGET_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android31-clang" --version | head -1
