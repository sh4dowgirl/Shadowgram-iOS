#!/usr/bin/env bash
#
# Builds TDLib (the JSON client library) for Android and copies the resulting
# shared objects into app/src/main/jniLibs/<abi>/.
#
# TDLib needs OpenSSL, so this script builds OpenSSL for the same ABI first
# (unless OPENSSL_ROOT_DIR already points at a ready-made Android build).
#
# Requirements: git, cmake >= 3.22, ninja, perl, Android NDK r27, ~40 GB of
# free disk space and 1-3 hours per ABI on a laptop.
#
#   ANDROID_NDK=/path/to/ndk ./scripts/build-tdlib.sh
#   ./scripts/build-tdlib.sh arm64-v8a            # single ABI, much faster
#   OPENSSL_ROOT_DIR=/path/to/openssl ./scripts/build-tdlib.sh arm64-v8a
#
set -euo pipefail

# Pinned TDLib revision: the JSON field set used by TelegramRepository.kt was
# taken from this exact commit, so keep the two in sync when bumping it.
TD_COMMIT="b29c8c09a51ca05c7e74b075be5a275c597a0e32"
# Pinned OpenSSL revision (TDLib links against libssl/libcrypto).
OPENSSL_TAG="openssl-3.5.9"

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
CPU_COUNT="$(nproc 2>/dev/null || sysctl -n hw.ncpu 2>/dev/null || echo 4)"

# Both OpenSSL and the NDK's toolchain file look these up in the environment,
# and OpenSSL's generated Makefile calls the clang wrappers by bare name.
export ANDROID_NDK_ROOT="$NDK"
export ANDROID_NDK_HOME="$NDK"
export PATH="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin:$PATH"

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

# TDLib does not commit its generated sources, and the generators cannot run
# while cross-compiling — build them once with the host compiler first (the
# same trick as TDLib's own example/android/build-tdlib.sh).
if [[ ! -f "$WORK_DIR/td/tdutils/generate/auto/mime_type_to_extension.cpp" ]]; then
  echo "==> Generating TDLib source files (native build)"
  cmake -S "$WORK_DIR/td" -B "$WORK_DIR/build-native" \
    -DCMAKE_BUILD_TYPE=Release \
    -DTD_GENERATE_SOURCE_FILES=ON >"$WORK_DIR/native-configure.log" 2>&1 \
    || { tail -40 "$WORK_DIR/native-configure.log"; exit 1; }
  cmake --build "$WORK_DIR/build-native" -j "$CPU_COUNT" >"$WORK_DIR/native-build.log" 2>&1 \
    || { tail -60 "$WORK_DIR/native-build.log"; exit 1; }
fi

abi_arch() {
  case "$1" in
    arm64-v8a) echo "aarch64-linux-android" ;;
    armeabi-v7a) echo "arm-linux-androideabi" ;;
    x86_64) echo "x86_64-linux-android" ;;
    *) echo "Unsupported ABI: $1" >&2; exit 1 ;;
  esac
}

# OpenSSL "./Configure" target name for the ABI.
openssl_target() {
  case "$1" in
    arm64-v8a) echo "android-arm64" ;;
    armeabi-v7a) echo "android-arm" ;;
    x86_64) echo "android-x86_64" ;;
    *) echo "Unsupported ABI: $1" >&2; exit 1 ;;
  esac
}

build_openssl() {
  local abi="$1"
  local ssl_dir="$WORK_DIR/openssl-$abi"
  local target build_dir
  target="$(openssl_target "$abi")"

  if [[ -f "$ssl_dir/lib/libcrypto.a" && -f "$ssl_dir/lib/libssl.a" ]]; then
    echo "==> OpenSSL for $abi is already built: $ssl_dir"
    return
  fi

  if [[ ! -d "$WORK_DIR/openssl/.git" ]]; then
    git clone --depth 1 --branch "$OPENSSL_TAG" https://github.com/openssl/openssl "$WORK_DIR/openssl"
  fi

  build_dir="$WORK_DIR/openssl-build-$abi"
  mkdir -p "$build_dir"
  echo "==> Building OpenSSL ($target) for $abi"

  (
    cd "$build_dir"
    "$WORK_DIR/openssl/Configure" "$target" \
        -D__ANDROID_API__=24 \
        no-shared no-tests no-ui-console \
        --prefix="$ssl_dir" --openssldir="$ssl_dir/ssl"
  ) >"$WORK_DIR/openssl-configure-$abi.log" 2>&1 \
    || { tail -30 "$WORK_DIR/openssl-configure-$abi.log"; exit 1; }

  make -C "$build_dir" -j "$CPU_COUNT" >"$WORK_DIR/openssl-make-$abi.log" 2>&1 \
    || { tail -40 "$WORK_DIR/openssl-make-$abi.log"; exit 1; }
  make -C "$build_dir" install_sw >/dev/null

  echo "==> OpenSSL for $abi installed into $ssl_dir"
}

for ABI in "${ABIS[@]}"; do
  ARCH="$(abi_arch "$ABI")"
  SSL_DIR="${OPENSSL_ROOT_DIR:-$WORK_DIR/openssl-$ABI}"
  if [[ -z "${OPENSSL_ROOT_DIR:-}" ]]; then
    build_openssl "$ABI"
  fi

  BUILD_DIR="$WORK_DIR/build-$ABI"
  INSTALL_DIR="$WORK_DIR/install-$ABI"
  echo "==> Building TDLib for $ABI (OpenSSL: $SSL_DIR)"

  cmake -S "$WORK_DIR/td" -B "$BUILD_DIR" -G Ninja \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$ABI" \
    -DANDROID_PLATFORM=android-24 \
    -DANDROID_STL=c++_shared \
    -DTD_ENABLE_LTO=OFF \
    -DTD_ENABLE_PCH=ON \
    -DOPENSSL_ROOT_DIR="$SSL_DIR" \
    -DOPENSSL_INCLUDE_DIR="$SSL_DIR/include" \
    -DOPENSSL_CRYPTO_LIBRARY="$SSL_DIR/lib/libcrypto.a" \
    -DOPENSSL_SSL_LIBRARY="$SSL_DIR/lib/libssl.a" \
    -DCMAKE_INSTALL_PREFIX="$INSTALL_DIR"

  cmake --build "$BUILD_DIR" --target tdjson -j "$CPU_COUNT"

  # Only the tdjson target was built, so "cmake --install" would fail on the
  # missing static library — pick the shared object straight from the build tree.
  TDJSON_SO="$(find "$BUILD_DIR" -name 'libtdjson.so' -type f -print -quit)"
  if [[ -z "$TDJSON_SO" || ! -f "$TDJSON_SO" ]]; then
    echo "libtdjson.so was not produced by the build" >&2
    exit 1
  fi

  JNI_DIR="$ROOT_DIR/app/src/main/jniLibs/$ABI"
  mkdir -p "$JNI_DIR"
  cp "$TDJSON_SO" "$JNI_DIR/libtdjson.so"

  # The NDK compiles with -g even in Release, so drop the debug sections. They
  # are never needed at run time; skipping this makes the APK twice as big.
  STRIP="$NDK/toolchains/llvm/prebuilt/$HOST_TAG/bin/llvm-strip"
  if [[ -x "$STRIP" ]]; then
    "$STRIP" --strip-debug "$JNI_DIR/libtdjson.so" || echo "warning: could not strip libtdjson.so"
  fi
  cp "$NDK/toolchains/llvm/prebuilt/$HOST_TAG/sysroot/usr/lib/$ARCH/libc++_shared.so" \
    "$JNI_DIR/libc++_shared.so"
  ls -la "$JNI_DIR"
  echo "==> $ABI done: $JNI_DIR"
done

echo
echo "TDLib is in place. Now build the app: ./gradlew assembleDebug"
