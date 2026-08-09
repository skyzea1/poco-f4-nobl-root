# KernelSU module for POCO F4 (kernel 4.19.157-perf-g1f9b135a6fcc)

The official KernelSU releases ship prebuilt `kernelsu.ko` modules only for **GKI kernels**
(5.10 / 5.15 / 6.1 / 6.6 / 6.12). POCO F4 uses a **non-GKI 4.19 vendor kernel**, so the
Jailbreak button can give userspace root (Magica) but full KernelSU (app su grants, Zygisk,
modules) needs a custom module built for this exact kernel.

## Source: `MiCode/Xiaomi_Kernel_OpenSource` — branch `munch-s-oss`

- Kernel base: **4.19.157** — verified identical to the running kernel
  (`VERSION=4 PATCHLEVEL=19 SUBLEVEL=157` in the branch Makefile)
- Running kernel release: `4.19.157-perf-g1f9b135a6fcc`
- **Check**: the git commit `g1f9b135a6fcc` must be reachable from the branch HEAD so the
  built `UTS_RELEASE` (and thus module vermagic) matches exactly.
  ```sh
  git clone --filter=blob:none --single-branch --branch munch-s-oss \
      https://github.com/MiCode/Xiaomi_Kernel_OpenSource.git kernel
  cd kernel
  git merge-base --is-ancestor g1f9b135a6fcc HEAD && echo "HASH MATCHES" || echo "MISMATCH"
  ```

## Build plan

1. **Environment**: WSL2 (Ubuntu 22.04+) or Linux VM. ~30 GB free disk.
2. **Toolchain**: the `munch-s-oss` branch includes Xiaomi build scripts (`build.sh`) that
   download the matching Clang. Alternatively use AOSP clang-r450784e-ish era for 4.19.
3. **Defconfig**: use the device defconfig (`arch/arm64/configs/` — munch/vendor defconfig
   referenced by `build.sh`).
4. **KernelSU integration** (supports non-GKI kernels ≥ 4.14):
   ```sh
   cd kernel
   # add KernelSU as a module build (LKM mode)
   # KernelSU docs: https://kernelsu.org/guide/how-to-integrate-for-non-gki.html
   ```
   - patch `arch/arm64/configs/<munch_defconfig>` with `CONFIG_KSU=y` (or module)
   - build only the module to keep the step light:
     `make ... M=kernel/ksu modules` (exact target per KernelSU docs)
5. **Extract & strip** `kernelsu.ko`, confirm:
   ```sh
   modinfo kernelsu.ko | grep vermagic
   # expect: 4.19.157-perf-g1f9b135a6fcc SMP preempt mod_unload aarch64
   ```
6. **Embed into ksud** (late-load requires the module as an embedded asset):
   build `ksud` from the KernelSU repo with the module bundled, or keep the module separate
   and use a ksud build that accepts `--kmi`/module override.
7. **Drop the result** in `pc-tool/payloads/`:
   ```
   payloads/ksud
   payloads/magica
   ```
   The one-click tool then auto-pushes both and offers the late-load path.

## Verification

```sh
# after jailbreak:
adb shell su -c id          # uid=0(root)
adb shell ls /data/adb/modules   # module dir present
adb shell su -c setenforce 1     # restore enforcing
```

## Fallback if vermagic mismatch

If `g1f9b135a6fcc` is not in `munch-s-oss` history (Xiaomi sometimes ships later commits than
the OSS branch), options: build from the closest matching commit with
`CONFIG_LOCALVERSION="perf-g1f9b135a6fcc"` (works only if the source actually matches the
running binary — check `uname -a` fields and compare a few symbol addresses), or fetch the
full firmware kernel for exact analysis. The GhostLock port in `docs/research.md` is the
heavy fallback if this whole route fails.
