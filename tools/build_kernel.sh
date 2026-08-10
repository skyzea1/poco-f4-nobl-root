#!/usr/bin/env bash
# Build munch-s-oss (4.19.157) using the SHIPPED kernel config from the device
# Image, to recover the symbol table for the GhostLock port.
#
# Run inside WSL Ubuntu (wsl -d Ubuntu):
#   bash /mnt/c/Users/athif/f4-root-work/tools/build_kernel.sh
set -euo pipefail

SRC=~/munch-s-oss
SHIPPED_CONFIG=/mnt/c/Users/athif/f4-root-work/extracted/kernel.config
OUT=~/munch-out

echo "==> installing cross toolchain"
sudo apt-get install -y -qq gcc-aarch64-linux-gnu binutils-aarch64-linux-gnu 2>/dev/null || \
apt-get install -y -qq gcc-aarch64-linux-gnu binutils-aarch64-linux-gnu

cd "$SRC"

echo "==> preparing .config from shipped config"
cp "$SHIPPED_CONFIG" .config
# The shipped Image has kallsyms built in; keep that for symbol recovery.
# Disable LOCALVERSION_AUTO so UTS_RELEASE is stable (we don't need the git hash).
scripts/config --disable LOCALVERSION_AUTO 2>/dev/null || \
  sed -i 's/^CONFIG_LOCALVERSION_AUTO=y/# CONFIG_LOCALVERSION_AUTO is not set/' .config || true

echo "==> olddefconfig"
make ARCH=arm64 CC=clang-14 CROSS_COMPILE=aarch64-linux-gnu- olddefconfig

echo "==> building Image + vmlinux ($(nproc) jobs)"
make ARCH=arm64 CC=clang-14 CROSS_COMPILE=aarch64-linux-gnu- -j"$(nproc)" Image vmlinux

echo "==> collecting outputs"
mkdir -p "$OUT"
cp arch/arm64/boot/Image "$OUT/Image"
cp vmlinux "$OUT/vmlinux"
echo "==> BUILD DONE"
ls -la "$OUT"
