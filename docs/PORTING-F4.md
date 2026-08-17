# Porting GhostLock (CVE-2026-43499) to POCO F4 — plan & status

> ⚠️ **Safety (applies to this doc's future binaries): RAM-only — panic = reboot, not brick.**
> The locked bootloader rejects unsigned partition writes. A failed kernel write / bad oracle base **cannot brick** the device — worst case is a panic → reboot (`references/on-device-exploit-failure-run6.md` run #4: a 38 GiB false-positive base panicked **minutes later** during an unrelated download on a no-KDP 4.19 kernel). **Back up data**, reboot cleanly between runs. **Leak-only first** (`KS_LEAK_ONLY=1`, stops after `mm_struct` leak, before any oracle/page prep; child must `write()` base to the result pipe before `_exit()` or parent reads EOF → `status 255` harness bug — Lesson A, fix `9f6cd76`) and **RAM-bound the leak** (`APP_MAX_DIRECT_RAM_OFFSET` / `APP_IS_PLAUSIBLE_MM_BASE` — `is_direct_ptr()` alone passes 38 GiB false positives — Lesson B). **Temp-root:** lost on **cold boot**, survives **soft reboot** (`setprop ctl.restart zygote`); modules in `/data/adb/modules` persist. **Stale-tag trap:** `release.yml` creates `v<versionName>` **before** building — a failed run leaves it and poisons re-runs; delete via `gh api -X DELETE …/git/refs/tags/vX.Y.Z`. **Future APK signing:** ephemeral runners mint fresh debug keystores → "package conflicts"; fix = **one** PKCS12 keystore (store pw == key pw) in `RELEASE_KEYSTORE_*` secrets + `signingConfigs.release` + `assembleRelease` (`lintVitalRelease` / `ExtraTranslation` trap), verify with `scripts/apk_v2_cert.py` pair `0x7109871a`, **one uninstall** on first hop then direct updates (see `ghostlock/README.md`). **No phone test in this patch — docs only.** Current munch SLIDE anchors (`0x31a3e70` etc) are **T878U placeholders** (`tools/munch_port/offset.h:159-163` `#warning`); derive real munch values via `firmware/kernel.Image` kallsyms + `llvm-objdump` in Codespace per `docs/SLIDE-DERIVATION-PLAN.md` (≤10 workers). Validate via `docs/STAGED-ADB-TEST-KIT.md` S0 (no-write) → S1 (leak-only) → S2 (`SLIDE` placeholder note below) → S3 last.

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
- [x] **Stack-layout word: 15 (pselect6 res-race vehicle — see Feasibility verdict)** — `waiter_word=15`, `task@21/lock@22/prio@23 = res_out[1/2/3]` via `PSELECT_WAITER_WORD_SHIFT=15` (`tools/munch_port/offset.h:39-41`, `ghostlock/src/slide.c:8-10,31-95`). Direct `in/out/ex` is infeasible at 15; res-race makes the NFDS table moot pending on-device S0 dry.
- [x] KernelSU `.ko` built instead (see README) — the practical root path for this device (GhostLock S0/S1 remain measurable).
- [x] **PoC builds GREEN** — `build-munch-poc.yml` `5edeab7` / run `32007329457` produced `munch-preload.so` 76KB arm64 (`ghostlock/build/munch/bin/preload.so`, `PROJECT=munch API=31 NDK r29 linux-x86_64`).
- [ ] **SLIDE anchors (nfulnl_logger / boot_id)** — T878U placeholders `0x31a3e70` still pending real munch derivation via `firmware/kernel.Image` kallsyms + `llvm-objdump` in Codespace (see `docs/SLIDE-DERIVATION-PLAN.md` — cloud-only, ≤10 parallel workers). No local heavy build. **⚠️ SLIDE placeholder note (staged kit):** `ghostlock/src/targets/munch/target.h:133-138` (`SLIDE_NFULNL_LOGGER_OFF 0x31a3e70` …) and `tools/munch_port/offset.h:159-163` are **not munch values** — they are carried T878U placeholders that produce plausible alias math only; any S2/S3 run with them is a **no-write / leak-only placeholder check**, not a real KASLR derivation. Real values must be derived per `docs/SLIDE-DERIVATION-PLAN.md` and `ghostlock/README.md` before a full-route attempt; `docs/STAGED-ADB-TEST-KIT.md` S1 validates them on-device as `slide-kaslr-ok`.
- [ ] Device test of the fastboot-injection chain (PC tool) + on-device kernelsu.ko load + staged S0 dry → S1 slide → S2 ks-probe → S3 full per `docs/STAGED-ADB-TEST-KIT.md`.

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

**No NFDS works — for the classic `in/out/ex` direct-overwrite vehicle.**
The freed `rt_mutex_waiter` lands at word 15, lock at word 26 — beyond the
`in/out/ex` zeroed region (`0..14` at NFDS=320) for every stack-allocatable
size. Same class as OPPO Find X9 Ultra / realme RMX5070 (PGO layout), more
extreme — *for that vehicle*.

> **Reconciliation 2026-08-17 — res-race makes the table moot.** The munch port
> does **not** use direct `in/out/ex` overwrite. It uses the **res-race**
> vehicle (`tools/munch_port/offset.h:28-41`, `PATCH_LIST.md §1`): with
> `PSELECT_WAITER_WORD_SHIFT=15`, `words_per_set=(320+63)/64=5`,
> `global = 15..24` → `task@21=res_out[1]`, `lock@22=res_out[2]`,
> `prio@23=res_out[3]` painted via the all-OUT-ready timerfd `res_out[1/2/3]`
> shadow (not the zeroed `in/out/ex` words). `pselect_fake_waiter_user_reachable()`
> is *intentionally* false at 15 — res-race bypasses that guard. Feasibility now
> hinges on **res_out shadow overlap + consumer `sched_setattr` timing**, not on
> `waiter_word+11 ≤ 14`. Verdict reverts to **feasible-conditional** pending
> on-device S0 dry measurement (`docs/STAGED-ADB-TEST-KIT.md` S0:
> `dry-ok waiter_word=15 overlap=21,22,23/res_out`). See `ghostlock/src/slide.c:31-95`
> (`slide_pselect_*` global-word helpers) and `ghostlock/src/common.h:130-149`.

## Key artifacts

```
f4-root-work/extracted/boot.img        # from miui_MUNCHGlobal_OS1.0.12.0.ULMMIXM_6af849fdcc_14.0_2.zip
f4-root-work/extracted/kernel_blob.bin # correctly carved kernel (boot.img[4096:+kernel_size])
firmware/kernel.Image                  # same carve, committed (md5 e4cdc1cb2a88e63515fef2676ef03fc4)
shipped.elf                            # vmlinux-to-elf reconstruction w/ 135k symbols (Codespace)
```
