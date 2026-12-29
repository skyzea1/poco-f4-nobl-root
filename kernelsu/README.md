# KernelSU module for POCO F4 (kernel 4.19.157-perf-g1f9b135a6fcc)

**STATUS: `kernelsu.ko` LOADED ON DEVICE 2026-12-28** — vermagic `4.19.157-perf-g1f9b135a6fcc SMP preempt
mod_unload modversions aarch64` (exact match with the running kernel).

- Built from `tiann/KernelSU` @ `dc48a9d7b929` against the munch-s-oss tree built with `KEEP_KALLSYMS=1`; workflow `.github/workflows/build-ksu-module.yml` (kernel tree cached); compat patches in `tools/ksu_419_compat.py`; runtime symbol layer `tools/ksu_419_stubs/ksu_419_compat.c`.
- Output: `kernelsu/kernelsu.ko` (238 856 bytes, clang-14, MODVERSIONS on), sha256 `33d43b2f76df97e18d98b5b9a1141a95f3e321b69d7f9354d4f2a9519dcea37b`; `module_layout` CRC `0xcceeb794` (stock value, all 151 `__versions` CRCs rewritten to the stock crctab by `patch_ko_crc.py`).
- **Device evidence (trial-11, boot `43a2bea1`, mode 52 `sukisu`):** `init_module ret=0 eno=0`; `/proc/modules` shows `kernelsu 126976 0 - Live`; dmesg: `ksu419: compat symbols resolved`, `welcome to KernelSU version 32776`, `found variant: sys_call_table`, `dispatcher installed at slot 42`, `registered syscall hook for nr=147/221/281/79/48`, `hook_manager: sys_enter tracepoint registered`, `Crowning manager: uid=10278` (me.weishu.kernelsu); `ksu_setup.out` shows `uid=0(root) context=u:r:kernel:s0`, `getenforce` Permissive.
- **4.19 reboot-hook fallback** (`tools/ksu_419_compat.py`): `CONFIG_KPROBES` is not set on munch, so `register_kprobe(&reboot_kp)` returns -ENOSYS and KernelSU's supercall fd install (`reboot(KSU_INSTALL_MAGIC1, KSU_INSTALL_MAGIC2, 0, &fd)`) never fired. `ksu_supercalls_init()` now falls back to `ksu_register_syscall_hook(__NR_reboot, ksu_hook_reboot)` on the existing dispatcher, and `ksu_sys_enter_handler()` redirects `__NR_reboot` for unmarked tasks too (ksud runs as uid 0 in `u:r:kernel:s0`, not a marked task). The hook schedules the same `ksu_install_fd_tw_func` task_work and returns -EINVAL for magic calls, otherwise calls the real `__arm64_sys_reboot`.
- **4.19 manager children**: Android seccomp runs before the sys_enter tracepoint on 4.19 arm64, so a seccomp-filtered libksud child cannot install the fd via eboot(KSU_INSTALL_MAGIC*); ksu_seccomp_allow_cache() is a no-op (4.19 struct seccomp_filter has no action_cache) and the manager fd is installed without O_CLOEXEC (ksu_install_fd_inherit()) so children inherit [ksu_driver].
- Known limits on 4.19 (stubbed): no `u:r:ksu:s0` SELinux domain (`security_secctx_to_secid` -> -EINVAL; setup runs in `u:r:kernel:s0`), `sepolicy.rule` unsupported, `apply_kernelsu_rules` no-op, selinux-hide disabled, `path_mount`/`path_umount`/`seccomp_filter_release` missing (no-op stubs), no kprobes (kretprobe tracking of tracepoint changes unavailable; syscall tracing stays enabled for all tasks), SELinux left Permissive after late-load.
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