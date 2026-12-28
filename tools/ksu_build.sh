#!/usr/bin/env bash
# Build KernelSU (kernelsu.ko) against the rebuilt munch-s-oss 4.19.157 tree.
#
# Prereq: tools/build_kernel.sh has completed (~/f4build/src has vmlinux).
# Usage (anywhere):  KSU_DIR=/workspaces/KernelSU bash tools/ksu_build.sh
set -uo pipefail

KDIR="${KDIR:-$HOME/f4build/src}"
KSU_DIR="${KSU_DIR:-$HOME/KernelSU}"
REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
LOG="$KDIR/../ksu_build_final.log"

if [ ! -f "$KDIR/vmlinux" ]; then
  echo "FATAL: $KDIR/vmlinux missing — run tools/build_kernel.sh first" >&2
  exit 1
fi

if [ ! -d "$KSU_DIR/kernel" ]; then
  # Pinned to the mainline commit the original Dec-22 module was built from.
  mkdir -p "$KSU_DIR"
  git -C "$KSU_DIR" init -q
  git -C "$KSU_DIR" remote add origin https://github.com/tiann/KernelSU.git
  git -C "$KSU_DIR" fetch --depth 1 origin "${KSU_COMMIT:-dc48a9d7b929957d5d0204390aaa1d4f6e37f8e6}"
  git -C "$KSU_DIR" checkout -q FETCH_HEAD
fi

# --- one-time source compatibility patches (idempotent) -------------------

# 1) 4.19 lacks include/linux/pgtable.h (5.8+ wrapper) — shim it.
if [ ! -f "$KDIR/include/linux/pgtable.h" ]; then
  printf '%s\n' \
    '#ifndef _LINUX_PGTABLE_SHIM_H' \
    '#define _LINUX_PGTABLE_SHIM_H' \
    '/* 4.19 shim for KernelSU (5.8+ expects linux/pgtable.h) */' \
    '#include <asm/pgtable.h>' \
    '#endif' > "$KDIR/include/linux/pgtable.h"
  echo "patched: include/linux/pgtable.h shim"
fi

# 1b) 4.19 lacks uapi/linux/mount.h — flags live in linux/fs.h there.
if [ ! -f "$KDIR/include/uapi/linux/mount.h" ]; then
  printf '%s\n' \
    '#ifndef _UAPI_LINUX_MOUNT_SHIM_H' \
    '#define _UAPI_LINUX_MOUNT_SHIM_H' \
    '/* 4.19 shim: mount flag constants live in linux/fs.h */' \
    '#include <linux/fs.h>' \
    '#endif' > "$KDIR/include/uapi/linux/mount.h"
  echo "patched: uapi/linux/mount.h shim"
fi

# 1c) 4.19 lacks linux/minmax.h (5.0 split of kernel.h) — shim it.
if [ ! -f "$KDIR/include/linux/minmax.h" ]; then
  printf '%s\n' \
    '#ifndef _LINUX_MINMAX_SHIM_H' \
    '#define _LINUX_MINMAX_SHIM_H' \
    '/* 4.19 shim: min/max/clamp macros live in linux/kernel.h */' \
    '#include <linux/kernel.h>' \
    '#endif' > "$KDIR/include/linux/minmax.h"
  echo "patched: linux/minmax.h shim"
fi

# 2) MODULE_IMPORT_NS var-args form is 6.13+; neutralize the <=6.12 branch
#    (kernel/core/init.c, both occurrences of the parenthesized namespace).
sed -i 's|^MODULE_IMPORT_NS(VFS_internal.*|/* MODULE_IMPORT_NS dropped: not in 4.19 */|' \
  "$KSU_DIR/kernel/core/init.c"

# 2c) dispatch.c uses tasklist_lock/init_task/task_pgrp which 4.19 exports
#     via the sched/task.h + sched/signal.h split headers.
grep -q 'poco-f4-nobl-root' "$KSU_DIR/kernel/supercall/dispatch.c" || \
  sed -i '1i #include <linux/sched/task.h>\n#include <linux/sched/signal.h> /* 4.19 compat: tasklist_lock/init_task/task_pgrp (poco-f4-nobl-root) */' \
    "$KSU_DIR/kernel/supercall/dispatch.c"

# 2d) allowlist.c: put_task_struct comes from linux/sched/task.h on 4.19.
grep -q 'poco-f4-nobl-root' "$KSU_DIR/kernel/policy/allowlist.c" || \
  sed -i '1i #include <linux/sched/task.h> /* 4.19 compat: put_task_struct (poco-f4-nobl-root) */' \
    "$KSU_DIR/kernel/policy/allowlist.c"

# 2b) replace 5.18+-only selinux sources with 4.19 stubs (see stub headers).
cp "$REPO_DIR/tools/ksu_419_stubs/rules.c"        "$KSU_DIR/kernel/selinux/rules.c"
cp "$REPO_DIR/tools/ksu_419_stubs/sepolicy.c"     "$KSU_DIR/kernel/selinux/sepolicy.c"
cp "$REPO_DIR/tools/ksu_419_stubs/selinux_hide.c" "$KSU_DIR/kernel/feature/selinux_hide.c"
cp "$REPO_DIR/tools/ksu_419_stubs/ksu_419_compat.c" "$KSU_DIR/kernel/infra/ksu_419_compat.c"
cp "$REPO_DIR/tools/ksu_419_stubs/ksu_419_compat.h" "$KSU_DIR/kernel/include/ksu_419_compat.h"

# 2e) 4.19 API guards for KernelSU mainline sources (file_wrapper, pkg_observer,
#     app_profile). Idempotent; see tools/ksu_419_compat.py.
python3 "$REPO_DIR/tools/ksu_419_compat.py" "$KSU_DIR/kernel"

# 3) strncpy_from_user_nofault is 5.8+; 4.19 has strncpy_from_unsafe.
#    (re-append from scratch in case an earlier run left a mangled line)
sed -i '/# 4.19 compat (added by poco-f4-nobl-root porting)/,$d' "$KSU_DIR/kernel/Kbuild"
printf '%s\n' \
  '' \
  '# 4.19 compat (added by poco-f4-nobl-root porting)' \
  'ccflags-y += "-Dstrncpy_from_user_nofault(dst,src,n)=ksu419_strncpy_from_unsafe(dst,src,n)"' \
  'kernelsu-objs += infra/ksu_419_compat.o' \
  'ccflags-y += "-Dcopy_to_kernel_nofault(dst,src,n)=probe_kernel_write(dst,src,n)"' \
  'ccflags-y += "-Dcopy_from_kernel_nofault(dst,src,n)=probe_kernel_read(dst,src,n)"' \
  'ccflags-y += "-Dcopy_from_user_nofault(dst,src,n)=ksu419_strncpy_from_unsafe((char *)(dst),(const void *)(src),(n))"' \
  'ccflags-y += "-Dcopy_to_user_nofault(dst,src,n)=probe_kernel_write(dst,src,n)"' \
  'ccflags-y += -DSECCOMP_ARCH_NATIVE=0x8000B700' \
  'ccflags-y += -DSECCOMP_ARCH_NATIVE_NR=0x8000B700' \
  'ccflags-y += -DTWA_RESUME=true' \
  'ccflags-y += "-Dfallthrough=__attribute__((__fallthrough__))"' \
  'ccflags-y += -I$(srctree)/security/selinux/include' \
  'ccflags-y += -I$(src)/include' \
  'ccflags-y += "-Dselinux_cred(c)=((struct task_security_struct *)((c)->security))"' \
  >> "$KSU_DIR/kernel/Kbuild"
echo "patched: Kbuild 4.19 compat defines"

# --- module build ----------------------------------------------------------
# Exact vermagic: the shipped kernel is 4.19.157-perf-g1f9b135a6fcc — Xiaomi
# got the -g<hash> suffix from git-describe (LOCALVERSION_AUTO). We reproduce
# the full suffix via CONFIG_LOCALVERSION so insmod accepts the module.
grep -q 'CONFIG_LOCALVERSION="-perf-g1f9b135a6fcc"' "$KDIR/.config" || {
  sed -i 's|^CONFIG_LOCALVERSION=.*|CONFIG_LOCALVERSION="-perf-g1f9b135a6fcc"|' "$KDIR/.config"
  rm -f "$KDIR/localversion-munch"
  make -C "$KDIR" ARCH=arm64 CC=clang-14 CROSS_COMPILE=aarch64-linux-gnu- \
       prepare > /dev/null 2>&1 || true
}

# CONFIG_KSU is passed on the command line (obj-$(CONFIG_KSU) in their Kbuild;
# our .config has no KSU Kconfig entry, olddefconfig would drop it).
cd "$KSU_DIR/kernel"
make -C "$KDIR" M="$KSU_DIR/kernel" src="$KSU_DIR/kernel" \
     ARCH=arm64 CC=clang-14 CROSS_COMPILE=aarch64-linux-gnu- \
     CONFIG_KSU=m modules > "$LOG" 2>&1
rc=$?

if [ $rc -ne 0 ]; then
  echo "== KSU BUILD FAILED (rc=$rc); unique errors:"
  grep -E "error:" "$LOG" | sort -u | head -20
  exit $rc
fi

if [ ! -f kernelsu.ko ]; then
  echo "== no kernelsu.ko produced; log tail:"
  tail -20 "$LOG"
  exit 1
fi

ls -la kernelsu.ko
echo "== vermagic:"
modinfo kernelsu.ko 2>/dev/null | grep -E "vermagic|depends" || \
  aarch64-linux-gnu-objdump -j .modinfo -s kernelsu.ko | head -8
echo "== KSU BUILD DONE"
