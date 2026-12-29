# KernelSU module for POCO F4 (kernel 4.19.157-perf-g1f9b135a6fcc)

**STATUS: `kernelsu.ko` LOADED, ksud/UAPI + manager VERIFIED ON DEVICE 2026-12-29** — vermagic `4.19.157-perf-g1f9b135a6fcc SMP preempt
mod_unload modversions aarch64` (exact match with the running kernel).

- Built from `tiann/KernelSU` @ `dc48a9d7b929` against the munch-s-oss tree built with `KEEP_KALLSYMS=1`; workflow `.github/workflows/build-ksu-module.yml` (kernel tree cached); compat patches in `tools/ksu_419_compat.py`; runtime symbol layer `tools/ksu_419_stubs/ksu_419_compat.c`.
- Output: `kernelsu/kernelsu.ko` (238 992 bytes, clang-14, MODVERSIONS on), sha256 `089703603068a550d825acf525979fbc229838ff93fab2673c31669d7ba3fc56`; `module_layout` CRC `0xcceeb794` (stock value, all 151 `__versions` CRCs rewritten to the stock crctab by `patch_ko_crc.py`).
- **App-driven late-load verified end-to-end (trial-14, alpha.19, boot `27c101a7`, release `v0.4.0-alpha.19`)**: RootMyPoco Session → `auto` → `sukisu /data/local/tmp/kernelsu.ko /data/local/tmp/ksu_setup.sh /data/local/tmp/kernelsu-manager.apk` → `r1-skip-already-permissive` → `r2-verified` → `insmod ret=0 eno=0` → `sukisu-done`; `/proc/modules` `kernelsu 126976 0 - Live`; dmesg `reboot syscall hook registered (no kprobes fallback)`, `Crowning manager: uid=10083`, `allow root for: 10083`; `ksu_setup.out` ksud UAPI output (version 32776, uapi 7, late_load true, runtime_mode late-load); manager UI **Working [Jailbreak mode] Version: 32776-7**. Anchor gate accepted on agreement 2/2 (3.38× → 3.30×) with the alpha.19 re-sampling fix.
- **Device evidence (trial-13, boot `1b36d3aa`, mode 52 `sukisu <ko> <setup.sh> <apk>`):** `init_module ret=0 eno=0`; `/proc/modules` shows `kernelsu 126976 0 - Live`; dmesg: `ksu419: compat symbols resolved`, `welcome to KernelSU version 32776`, `dispatcher installed at slot 42`, `registered syscall hook for nr=147/221/281/79/48`, `hook_manager: sys_enter tracepoint registered`, `reboot kprobe failed: -38` → `registered syscall hook for nr=142` → `reboot syscall hook registered (no kprobes fallback)`, `sha256: c371061b…, expected: c371061b…`, `Found manager base.apk … is_manager: 1`, `Crowning manager: uid=10083`, `allow root for: 10083`; `ksu_setup.out` shows uid 0, `context=u:r:kernel:s0`, `getenforce` Permissive.
- **KernelSU UAPI verified through `ksud`** (official v3.3.2 `ksud-aarch64-linux-android`, sha256 `6f8bea8e…`, staged at `/data/local/tmp/ksud`): `ksud 3.3.2 (uapi: 7)`; `ksud debug get-sign` → `size: 0x33b, hash: c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6`; `ksud debug info` → `version: 32776`, `flags: 0x5`, `uapi_version: 7`, `features: 0x7`, `lkm: true`, `bundled: false`, `late_load: true`, `runtime_mode: late-load`; `ksud debug version` → `Kernel Version: 32776`; `ksud debug mark get 1` → marked.
- **Manager integration verified**: official KernelSU v3.3.2 manager APK (`KernelSU_v3.3.2_32767-release.apk`, sha256 `6ec8cf9b…`) production-signature validated by the app (`KsuArtifacts.verifyApkV2Signer`: v2 signer cert `0x33b` / `c371061b…`), staged via Shizuku and passed to mode 52 (4th arg, `pm install -r` as uid 0); module crowns it; the manager UI shows **Working [Jailbreak mode] Version: 32776-7** (manager v3.3.2 (32767-7), POCO F4, SELinux Permissive) and its root shells / `ksud feature check` commands work.
- **4.19 reboot-hook fallback** (`tools/ksu_419_compat.py`): `CONFIG_KPROBES` is not set on munch, so `register_kprobe(&reboot_kp)` returns -ENOSYS and KernelSU's supercall fd install (`reboot(KSU_INSTALL_MAGIC1, KSU_INSTALL_MAGIC2, 0, &fd)`) never fired. `ksu_supercalls_init()` now falls back to `ksu_register_syscall_hook(__NR_reboot, ksu_hook_reboot)` on the existing dispatcher, and `ksu_sys_enter_handler()` redirects `__NR_reboot` for unmarked tasks too (ksud runs as uid 0 in `u:r:kernel:s0`, not a marked task). The hook schedules the same `ksu_install_fd_tw_func` task_work and returns -EINVAL for magic calls, otherwise calls the real `__arm64_sys_reboot`.
- **4.19 manager helpers (seccomp / fd inheritance)** (`tools/ksu_419_compat.py`): on 4.19 arm64 `secure_computing()` runs before `trace_sys_enter()`, so a seccomp-filtered `libksud` child cannot install the fd via `reboot(KSU_INSTALL_MAGIC*)`; `ksu_seccomp_allow_cache()` is made a no-op (4.19 `struct seccomp_filter` has no `action_cache`; the 6.x-layout write would clobber `prev`/`prog`). Because Android's process spawn also does not pass inherited fds to children, the manager fd is installed at **execve** time by the dispatcher execve hook (`hook/syscall_event_bridge.c`: `if (is_manager()) ksu_install_fd_inherit();`) so each manager helper image gets a non-CLOEXEC `[ksu_driver]` fd.
- **4.19 limitations review (SELinux / stubs)** — see the list below; the module keeps SELinux Permissive after late-load, the setup script and root shells run in `u:r:kernel:s0` (uid 0), `sepolicy.rule` / allow-rule injection / selinux-hide are stubbed, and `path_mount` / `path_umount` / `seccomp_filter_release` are no-op stubs.
- **Stability / reboot**: module stays live while loaded (manager, ksud and root shells all work, system_server healthy); every reboot unloads the module (`NO_KSU_MODULE` in `/proc/modules`) and restores Enforcing (`getenforce` → Enforcing) — verified on boot `1b36d3aa` and every earlier trial boot.

## 4.19 compatibility (what `tools/ksu_build.sh` does)

The module targets 5.10+ APIs; the script applies a compat layer:

- header shims: `linux/pgtable.h`, `uapi/linux/mount.h`, `linux/minmax.h`
- `-D` remaps: `strncpy_from_user_nofault`→`strncpy_from_unsafe`,
  `copy_{to,from}_kernel_nofault`→`probe_kernel_{write,read}`,
  `copy_{to,from}_user_nofault`, `TWA_RESUME`, `fallthrough`,
  `SECCOMP_ARCH_NATIVE(_NR)`, `selinux_cred(c)`→`c->security`
- `file_wrapper.c`: version guards for `.iopoll`/`.remap_file_range`/
  `security_inode_init_security_anon` + 4.19 `selinux_inode()` inline
- `pkg_observer.c`: 4.19 fsnotify `handle_event` variant
- `allowlist.c` / `dispatch.c`: sched split-header includes
- `app_profile.c`: guard `seccomp.filter_count`

## Degraded features on 4.19 (stubbed, see `tools/ksu_419_stubs/`)

- `sepolicy.rule` module commands (`handle_sepolicy` → `-EOPNOTSUPP`)
- KSU's own allow-rule injection (`apply_kernelsu_rules` no-op — root still
  works via the Jailbreak/permissive-boot path)
- SELinux-hide (policy-detection countermeasures)

Working: su grants + manager, sucompat, module mounting, throne tracking.

## Device test (pending phone)

After Jailbreak (userspace root via the fastboot-injection chain):

```sh
adb push kernelsu.ko /data/local/tmp/
adb shell su -c "insmod /data/local/tmp/kernelsu.ko"
dmesg | grep -i ksu
```

If `MODVERSIONS` CRC checks reject a symbol (our tree is A12-era source vs the
shipped A14-era kernel), retry with `insmod -f` (busybox) or
`modprobe --force-vermagic --force-modversion`.

## Verification

```sh
adb shell su -c id          # uid=0(root)
adb shell ls /data/adb/modules
adb shell su -c setenforce 1
```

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