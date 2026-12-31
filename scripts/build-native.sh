#!/usr/bin/env bash
# Builds ByeDPI (executable packaged as libbyedpi.so) and hev-socks5-tunnel
# (shared library with JNI) for Android ABIs using the NDK, then places the
# results into app/src/main/jniLibs.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
NDK="${ANDROID_NDK_HOME:-${ANDROID_HOME:-$HOME/Android/Sdk}/ndk/27.2.12479018}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"

BYEDPI_COMMIT="306b65d4acb3d9b1bb253974867287fb677b13be"
HEV_COMMIT="7e0a318bb157b25f660fdf5477b8e89a13097065"

V="$ROOT/build/vendor"
mkdir -p "$V"

if [ ! -d "$V/byedpi" ]; then
  git clone https://github.com/hufrea/byedpi "$V/byedpi"
fi
git -C "$V/byedpi" checkout -q "$BYEDPI_COMMIT"

if [ ! -d "$V/hev-socks5-tunnel" ]; then
  git clone https://github.com/heiher/hev-socks5-tunnel "$V/hev-socks5-tunnel"
fi
git -C "$V/hev-socks5-tunnel" checkout -q "$HEV_COMMIT"
git -C "$V/hev-socks5-tunnel" submodule update --init --recursive

J="$ROOT/app/src/main/jniLibs"
ABIS="arm64-v8a armeabi-v7a x86_64"

for ABI in $ABIS; do
  case "$ABI" in
    arm64-v8a)    TRIPLE=aarch64-linux-android24 ;;
    armeabi-v7a)  TRIPLE=armv7a-linux-androideabi24 ;;
    x86_64)       TRIPLE=x86_64-linux-android24 ;;
  esac
  mkdir -p "$J/$ABI"
  B="$V/byedpi-$ABI"
  rm -rf "$B"
  cp -r "$V/byedpi" "$B"
  make -C "$B" -j4 CC="$TC/$TRIPLE-clang" \
    CFLAGS="-I. -std=c99 -O2 -D_DEFAULT_SOURCE -Wall -Wno-unused-parameter" \
    LDFLAGS="-Wl,-z,max-page-size=16384"
  cp "$B/ciadpi" "$J/$ABI/libbyedpi.so"
done

cd "$V/hev-socks5-tunnel"
"$NDK/ndk-build" NDK_PROJECT_PATH=. APP_BUILD_SCRIPT=Android.mk NDK_APPLICATION_MK=Application.mk \
  APP_ABI="$ABIS" APP_PLATFORM=android-24 APP_MODULES="hev-socks5-tunnel" -j4

for ABI in $ABIS; do
  cp "libs/$ABI/libhev-socks5-tunnel.so" "$J/$ABI/libhev-socks5-tunnel.so"
done

echo "Native libs ready:"
ls -la "$J"/*/
