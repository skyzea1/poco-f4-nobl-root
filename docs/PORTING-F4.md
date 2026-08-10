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
- [x] **Kernel Image recovered** (`extracted/kernel.Image`, 50,628,624 bytes raw ARM64)
- [x] **Kernel release verified: `4.19.157-perf-g1f9b135a6fcc` — EXACT MATCH with device**
      (clang 10.0.7, GNU ld 2.27, SMP PREEMPT, built Fri Apr 17 04:51:17 UTC 2026)
- [x] **BTF check: NONE** (as expected for 4.19 vendor kernel) → manual offsets route
- [x] **kallsyms extraction: BLOCKED in-image.** No classic kallsyms tables found despite
      exhaustive search (token table candidates verified, no names/markers/offsets/
      relative_base anywhere; the one self-consistent token_table+index pair at
      0x023d30fd/0x023d34ff is orphaned). **Shipped Image has kallsyms stripped or patched.**
- [ ] **PIVOT: rebuild munch-s-oss (4.19.157, same base + same clang 10.0.7) to recover
      symbols, then align the built vmlinux to the shipped Image via string references**
      (e.g. "Kernel command line: %s\n" @ 0x023d3745) to get true shipped addresses.
      Verify by matching function byte patterns between build and shipped Image.
- [ ] Offsets table for 4.19.157 (symbols + task_struct/rt_mutex_waiter layouts)
- [ ] Stack-layout feasibility verdict (the gate)
- [ ] Exploit builds (standalone + .so)
- [ ] App fork + payload wiring
- [ ] Device test

## Key artifacts

```
f4-root-work/extracted/boot.img        # from miui_MUNCHGlobal_OS1.0.12.0.ULMMIXM_6af849fdcc_14.0_2.zip
f4-root-work/extracted/kernel.Image    # decompressed ARM64 Image, exact device kernel
f4-root-work/firmware/munch_global_*.tgz  # fastboot package (super-only; boot.img NOT present —
                                          # boot lives in the recovery payload instead)
```
