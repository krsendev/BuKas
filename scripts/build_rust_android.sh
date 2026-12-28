#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export PATH="$HOME/.cargo/bin:$PATH"

NDK_HOME="${ANDROID_NDK_HOME:-$HOME/Android/Sdk/ndk/28.2.13676358}"
if [ ! -d "$NDK_HOME" ]; then
  echo "Android NDK not found at $NDK_HOME" >&2
  exit 1
fi

TOOLCHAIN="$NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
API_LEVEL=26

export CC_aarch64_linux_android="$TOOLCHAIN/aarch64-linux-android${API_LEVEL}-clang"
export AR_aarch64_linux_android="$TOOLCHAIN/llvm-ar"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$TOOLCHAIN/aarch64-linux-android${API_LEVEL}-clang"

export CC_x86_64_linux_android="$TOOLCHAIN/x86_64-linux-android${API_LEVEL}-clang"
export AR_x86_64_linux_android="$TOOLCHAIN/llvm-ar"
export CARGO_TARGET_X86_64_LINUX_ANDROID_LINKER="$TOOLCHAIN/x86_64-linux-android${API_LEVEL}-clang"

export RUSTFLAGS="-C link-arg=-Wl,-z,max-page-size=16384"

echo "Building bukas_core for arm64-v8a..."
cargo build --manifest-path "$ROOT_DIR/rust-core/Cargo.toml" --release --target aarch64-linux-android

echo "Building bukas_core for x86_64..."
cargo build --manifest-path "$ROOT_DIR/rust-core/Cargo.toml" --release --target x86_64-linux-android

mkdir -p "$ROOT_DIR/app/src/main/jniLibs/arm64-v8a" "$ROOT_DIR/app/src/main/jniLibs/x86_64"
cp "$ROOT_DIR/rust-core/target/aarch64-linux-android/release/libbukas_core.so" \
   "$ROOT_DIR/app/src/main/jniLibs/arm64-v8a/libbukas_core.so"
cp "$ROOT_DIR/rust-core/target/x86_64-linux-android/release/libbukas_core.so" \
   "$ROOT_DIR/app/src/main/jniLibs/x86_64/libbukas_core.so"

echo "Done! Native libraries copied to app/src/main/jniLibs/:"
ls -lh "$ROOT_DIR/app/src/main/jniLibs/arm64-v8a/libbukas_core.so" \
       "$ROOT_DIR/app/src/main/jniLibs/x86_64/libbukas_core.so"
