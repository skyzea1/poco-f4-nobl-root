# Porting GhostLock (CVE-2026-43499) to POCO F4 — plan & status

Goal: full **no-PC, one-click APK** root for POCO F4 (munch_global) on a locked bootloader,
same UX as Root-My-Galaxy on Samsung. That requires the GhostLock kernel exploit compiled
for kernel `4.19.157-perf-g1f9b135a6fcc`, wrapped in a Root-My-Galaxy-style app.

## Device identity

| Field | Value |
|---|---|
| Model | 22021211RG / POCO F4 (munch / munch_global) |
| SoC | Qualcomm Snapdragon 870 (SM8250-AC, Kryo 585, Adreno 650) |
| OS | HyperOS 2.0 (V816.0.12.0.ULMMIXM), Android 14 (U) |
| SPL | 2025-04-01 (EOL device — no more OTAs; ABL injection hole stays open) |
| Kernel | 4.19.157-perf-g1f9b135a6fcc (aarch64) |

## Firmware (the boot.img source)

- Final global fastboot build: `munch_global_images_OS1.0.12.0.ULMMIXM_20260417.0000.00_14.0_global_a238bf55b5.tgz`
- Direct CDN: `https://bigota.d.miui.com/OS1.0.12.0.ULMMIXM/<filename>` (6,120,339,087 bytes)
- MD5: `a238bf55b5b14eb15a0c5fe196f15c57` (per mifirm.net/download/21656)
- Mirror page: https://mifirm.net/download/21656
- Note: verify the extracted `boot.img` kernel release == `4.19.157-perf-g1f9b135a6fcc`.
  Xiaomi re-releases the same version string; if the hash differs, offsets must be taken
  from the actual shipped kernel (see verification step).

## Kernel source

- Official OSS branch: `MiCode/Xiaomi_Kernel_OpenSource` **munch-s-oss** (VERSION 4.19.157 — matches)
- Check pending: is commit `g1f9b135a6fcc` reachable? (drives exact vermagic match)
- Community fallbacks: `munch-devs/android_kernel_xiaomi_munch`, `sandboXimi/android_kernel_xiaomi_munch`

## Port recipe (from aresin 4.14 + Root-My-Galaxy-Payloads PORTING.md)

1. **Extract boot.img** from the tgz (images/boot.img)
2. **Recover vmlinux**: magiskboot unpack → decompress kernel → `vmlinux-to-elf`
3. **Check BTF**: 4.19 vendor kernels usually lack BTF → plan for manual offsets via
   ADRP-disassembly analysis (aresin method) + kernel source struct layouts
4. **Symbols**: `init_task`, `init_cred`, `selinux_enforcing`, `root_task_group`,
   `kmalloc_caches`, `pipe_buf_ops`, etc. — statically from vmlinux (NO /proc/kallsyms —
   the device is not rooted; aresin had that advantage, we don't)
5. **Memory layout**: `P0_KERNEL_PHYS_LOAD`, `phys_offset`, `KIMAGE_TEXT_BASE` for SM8250
6. **KASLR slide anchors**: nf_nat/logger/boot_id style oracles valid on 4.19
7. **rt_mutex_waiter layout** on 4.19 + **stack-layout feasibility** (pselect6 overlay —
   the make-or-break; where the freed waiter lands vs the user-controlled fd_set words)
8. **Build**: NDK r25+ standalone binary + preload .so (aresin Makefile pattern)
9. **App**: fork Root-My-Galaxy (Apache-2.0) → strip Samsung → add munch profile +
   embedded payload. Shizuku-based trigger, Jailbreak-style one-click.
10. **KernelSU**: 4.19 non-GKI LKM build (see kernelsu/README.md) for module support

## Status

- [x] Firmware located + direct CDN URL verified (download in progress)
- [x] Kernel source identified (munch-s-oss = 4.19.157; **commit g1f9b135a6fcc NOT in OSS branch** —
      Xiaomi only released Android 12-era source; shipped kernel is newer. Source is
      cross-reference only; the shipped Image is authoritative.)
- [x] **boot.img extracted** from recovery ROM (user download, mifirm.net/downloadzip/27884)
      — 134,217,728 bytes
- [x] **boot.img v3 header re-parsed: kernel correctly carved from file offset 4096**
      (`kernel_size=0x3048810`). The original `kernel.Image` was a 3-byte-shifted slice
      (`boot.img[3:]`) — replaced in `firmware/kernel.Image` with the correct carve.
- [x] **kallsyms RECOVERED from the shipped Image** (2026-08-16): the earlier "stripped"
      conclusion was an artifact of analyzing the 3-byte-shifted slice.
      `vmlinux-to-elf firmware/kernel.Image` finds `kallsyms_offsets` @ 0x02180600 and
      reconstructs 135k symbols (`_text=0xffffff8008080000`). Cross-check: recovered
      `init_task` (0xffffff800ae1c1c0) == independent "swapper" landmark — EXACT match.
- [x] **Symbol-recovery rebuild DONE anyway** (`tools/build_kernel.sh`, Actions+Codespace,
      clang-14, 125k symbols): provides struct layouts + source cross-reference.
      (`make mrproper` deletes vendor `*.i` firmware includes — the script re-fetches
      `drivers/input/touchscreen/*/include/` if you ever mrproper.)
- [x] **Struct offsets extracted** (`tools/offsets_probe/`): task_struct
      (prio 0xac, real_cred 0x7e0, cred 0x7e8, comm 0x7f0, pi_lock 0x8b4, pi_waiters 0x8c0,
      pi_top_task 0x8d0, pi_blocked_on 0x8d8, size 0xf00), rt_mutex_waiter
      (tree 0x0, pi_tree 0x18, task 0x30, lock 0x38, prio 0x40, deadline 0x48, size 0x50),
      selinux_state.enforcing +1, cred (uid 0x4, euid 0x14, caps 0x30/0x38).
- [x] **Stack-layout feasibility verdict: INFEASIBLE on this shipped kernel** (see below).
- [x] KernelSU `.ko` built instead (see README) — the practical root path for this device.
- [ ] ~~Exploit builds~~ / ~~App fork~~ — **blocked by the verdict below**; no-PC APK is
      not achievable on this firmware via GhostLock. Revisit only if a different firmware
      (older SPL with a different kernel build) is flashed.
- [ ] Device test of the fastboot-injection chain (PC tool) + on-device kernelsu.ko load

## Feasibility verdict — full arithmetic (shipped OS1.0.12.0.ULMMIXM kernel)

All frames from the shipped Image disassembly (symbols from recovered kallsyms):

```
pselect6 path:  __arm64_sys_pselect6 @0xffffff80082e15a8  sub sp,#0xa0
                core_sys_select        @0xffffff80082e0950  sub sp,#0x1c0; stack_fds @ sp+0x50
futex path:     __arm64_sys_futex      @0xffffff800819a200  sub sp,#0x70
                do_futex               @0xffffff8008196858  stp -0x60; sub sp,#0x1c0
                  (FUTEX_WAIT_REQUEUE_PI handler inlined; waiter = x29-0xc8
                   via `sub x0,x29,#0xc8` before `bl rt_mutex_init_waiter` @+0x1120)
```

With both syscalls entered at the same SP0 (same thread, same dispatch depth):

```
waiter_abs  = SP0 - 0x70 - 0x60 - 0xc8           = SP0 - 0x198
stack_fds   = SP0 - 0xa0 - 0x1c0 + 0x50          = SP0 - 0x210
waiter_word = (0x210 - 0x198)/8                  = 15
```

GhostLock needs `waiter_word + 11 ≤ last_user_controlled_word` (11 = fake-waiter
lock field, 0x58/8). NFDS sweep (stack route requires 6·n·8 < 0x180 → n ≤ 7):

| n | controlled words | need ≤ | verdict |
|---|---|---|---|
| 5 (NFDS=320) | 0–14 | 14 | ✗ (15 > 14) |
| 7 (max stack) | 0–20 | 20 | ✗ (15+11=26 > 20) |
| 8+ | heap path — no stack_fds | — | ✗ |

**No NFDS works. The freed rt_mutex_waiter lands at word 15, with its lock field
at word 26 — at or beyond the edge of the kernel-zeroed region for every stack-
allocatable size. Same class of infeasibility as OPPO Find X9 Ultra / realme
RMX5070 (PGO-era compiler layout differences), just more extreme.**

## Key artifacts

```
f4-root-work/extracted/boot.img        # from miui_MUNCHGlobal_OS1.0.12.0.ULMMIXM_6af849fdcc_14.0_2.zip
f4-root-work/extracted/kernel_blob.bin # correctly carved kernel (boot.img[4096:+kernel_size])
firmware/kernel.Image                  # same carve, committed (md5 e4cdc1cb2a88e63515fef2676ef03fc4)
shipped.elf                            # vmlinux-to-elf reconstruction w/ 135k symbols (Codespace)
```
