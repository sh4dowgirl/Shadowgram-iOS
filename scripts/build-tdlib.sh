#!/usr/bin/env bash
#
# Builds TDLib (the JSON client library) for Android and copies the resulting
# shared objects into app/src/main/jniLibs/<abi>/.
#
# Requirements: git, cmake >= 3.22, ninja or make, Android NDK r27, ~40 GB of
# free disk space and 1-3 hours per ABI on a laptop.
#
#   ANDROID_NDK=/path/to/ndk ./scripts/build-tdlib.sh
#   ./scripts/build-tdlib.sh arm64-v8a            # single ABI, much faster
#
set -euo pipefail

# Pinned TDLib revision: the JSON field set used by TelegramRepository.kt was
# taken from this exact commit, so keep the two in sync when bumping it.
TD_COMMIT="b29c8c09a51ca05c7e74b075be5a275c597a0e32"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
NDK="${ANDROID_NDK:-${ANDROID_NDK_HOME:-}}"
if [[ -z "$NDK" || ! -d "$NDK" ]]; then
  echo "ANDROID_NDK is not set. Point it at the NDK directory (r27 recommended)." >&2
  exit 1
fi
NDK="$(cd "$NDK" && pwd)"
HOST_TAG="linux-x86_64"
case "$(uname -s)" in
  Darwin) HOST_TAG="darwin-x86_64" ;;
esac

if [[ $# -gt 0 ]]; then
  ABIS=("$@")
else
  ABIS=(arm64-v8a armeabi-v7a x86_64)
fi

WORK_DIR="${TD_WORK_DIR:-$ROOT_DIR/.tdlib-build}"
mkdir -p "$WORK_DIR"

if [[ ! -d "$WORK_DIR/td/.git" ]]; then
  git clone --filter=blob:none https://github.com/tdlib/td.git "$WORK_DIR/td"
fi
git -C "$WORK_DIR/td" fetch --all --tags
git -C "$WORK_DIR/td" checkout --force "$TD_COMMIT"

abi_arch() {
  case "$1" in
    arm64-v8a) echo "aarch64-linux-android" ;;
    armeabi-v7a) echo "arm-linux-androideabi" ;;
    x86_64) echo "x86_64-linux-android" ;;
    *) echo "Unsupported ABI: $1" >&2; exit 1 ;;
  esac
}

for ABI in "${ABIS[@]}"; do
  ARCH="$(abi_arch "$ABI")"
  BUILD_DIR="$WORK_DIR/build-$ABI"
  INSTALL_DIR="$WORK_DIR/install-$ABI"
  echo "==> Building TDLib for $ABI"

  cmake -S "$WORK_DIR/td" -B "$BUILD_DIR" -G Ninja \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$ABI" \
    -DANDROID_PLATFORM=android-24 \
    -DANDROID_STL=c++_shared \
    -DTD_ENABLE_LTO=OFF \
    -DCMAKE_INSTALL_PREFIX="$INSTALL_DIR"

  cmake --build "$BUILD_DIR" --target tdjson -j "$(nproc 2>/dev/null || sysctl -n hw.ncpu)"
  cmake --install "$BUILD_DIR"

  JNI_DIR="$ROOT_DIR/app/src/main/jniLibs/$ABI"
  mkdir -p "$JNI_DIR"
  cp "$INSTALL_DIR/lib/libtdjson.so" "$JNI_DIR/libtdjson.so"
  cp "$NDK/toolchains/llvm/prebuilt/$HOST_TAG/sysroot/usr/lib/$ARCH/libc++_shared.so" \
    "$JNI_DIR/libc++_shared.so"
  echo "==> $ABI done: $JNI_DIR"
done

echo
echo "TDLib is in place. Now build the app: ./gradlew assembleDebug"
