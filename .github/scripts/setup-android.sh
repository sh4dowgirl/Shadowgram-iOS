#!/usr/bin/env bash
# Prepares Android NDK + CMake on a GitHub runner and exports ANDROID_NDK.
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
export PATH="$SDK/cmdline-tools/latest/bin:$SDK/platform-tools:$SDK/cmake/bin:$PATH"

echo "SDK: $SDK"
echo "Preinstalled NDKs:"
ls "$SDK/ndk" 2>/dev/null || echo "  (none)"

NDK_DIR=""
if [ -d "$SDK/ndk" ]; then
  NDK_DIR="$(ls -d "$SDK"/ndk/* 2>/dev/null | sort -V | tail -1 || true)"
fi

need_install=""
if [ -z "$NDK_DIR" ] || [ ! -d "$NDK_DIR/toolchains/llvm/prebuilt" ]; then
  need_install="yes"
fi
if [ ! -x "$SDK/cmake/3.22.1/bin/cmake" ]; then
  need_install="yes"
fi

if [ -n "$need_install" ]; then
  echo "Installing NDK 27.0.12077973 and CMake 3.22.1"
  yes | "$SDK/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null 2>&1 || true
  "$SDK/cmdline-tools/latest/bin/sdkmanager" --install "ndk;27.0.12077973" "cmake;3.22.1" >/dev/null
  NDK_DIR="$SDK/ndk/27.0.12077973"
fi

echo "Using NDK: $NDK_DIR"
echo "ANDROID_HOME=$SDK" >> "$GITHUB_ENV"
echo "ANDROID_SDK_ROOT=$SDK" >> "$GITHUB_ENV"
echo "ANDROID_NDK=$NDK_DIR" >> "$GITHUB_ENV"
echo "ANDROID_NDK_HOME=$NDK_DIR" >> "$GITHUB_ENV"
