#!/usr/bin/env bash
# Builds the listening engine for Android: TinyASR (Rust, Apache-2.0) at one pinned commit, plus our small C bridge
# (native/listen_jni.c), into app/src/main/jniLibs/<abi>/libtinyasr_jni.so.
#
#   tools/build_native.sh [abi ...]        default: arm64-v8a armeabi-v7a x86_64 (x86_64 is only for the emulator)
#
# Needs git, rustup and the Android NDK (ANDROID_NDK_HOME, or the newest one in the Android SDK). CI runs it and keeps
# the result until this file or the bridge changes. Before moving the pin, read TinyASR's changes and its licence.
set -euo pipefail
PIN=c2e03f26442ab2e4b9e14c3919a85eede2f86d84
RUST=1.101.0
API=26

root="$(cd "$(dirname "$0")/.." && pwd)"
src="$root/third_party/tinyasr"
ndk="${ANDROID_NDK_HOME:-$(ls -d "${ANDROID_HOME:?set ANDROID_HOME}"/ndk/* | sort -V | tail -1)}"
bin="$(ls -d "$ndk"/toolchains/llvm/prebuilt/*/bin | head -1)"
[ $# -gt 0 ] || set -- arm64-v8a armeabi-v7a x86_64

if [ "$(git -C "$src" rev-parse HEAD 2>/dev/null || true)" != "$PIN" ]; then
  rm -rf "$src"; mkdir -p "$src"
  git -C "$src" init -q
  git -C "$src" remote add origin https://github.com/dkaraush/tinyasr.git
  # Only the code: the repo also holds hundreds of MB of models.
  git -C "$src" sparse-checkout set --no-cone /src/ /include/ /Cargo.toml /LICENSE
  git -C "$src" fetch -q --depth 1 --filter=blob:none origin "$PIN"
  git -C "$src" checkout -q FETCH_HEAD
fi
grep -q "Apache License" "$src/LICENSE" || { echo "TinyASR's licence is not Apache-2.0 at this commit" >&2; exit 1; }

rustup toolchain install "$RUST" --profile minimal --no-self-update
for abi in "$@"; do
  case "$abi" in
    arm64-v8a)   target=aarch64-linux-android ;         cc=aarch64-linux-android ;;
    armeabi-v7a) target=thumbv7neon-linux-androideabi ; cc=armv7a-linux-androideabi ;; # its 32-bit kernels need NEON
    x86_64)      target=x86_64-linux-android ;          cc=x86_64-linux-android ;;
    *) echo "unknown abi $abi" >&2; exit 1 ;;
  esac
  rustup target add --toolchain "$RUST" "$target"
  (cd "$src" && cargo "+$RUST" rustc --release --lib --features c-api --target "$target" --crate-type staticlib)
  out="$root/app/src/main/jniLibs/$abi"; mkdir -p "$out"
  "$bin/clang" --target="$cc$API" -O2 -Wall -Wextra -Werror -fPIC -shared -I"$src/include" \
    "$root/native/listen_jni.c" "$src/target/$target/release/libtinyasr.a" -o "$out/libtinyasr_jni.so" \
    -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,--no-undefined -Wl,-z,max-page-size=16384 -Wl,-soname,libtinyasr_jni.so -lm -ldl -llog
  "$bin/llvm-strip" "$out/libtinyasr_jni.so"
  ls -l "$out/libtinyasr_jni.so"
done
