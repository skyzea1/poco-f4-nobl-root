# RootMyPoco — POCO F4 No-BL Root Tool

One-click root tooling for **POCO F4 (munch / munch_global, 22021211RG, Snapdragon 870 SM8250)**
on a **locked bootloader**, via the Qualcomm fastboot cmdline-injection (SELinux permissive) +
KernelSU Jailbreak (Magica) chain. No bootloader unlock, no boot.img patching, no GhostLock
kernel exploit required.

> ⚠️ **Temporary root.** Root is lost on a full reboot (cold boot). A *soft reboot* preserves it.
> Modules persist in `/data/adb/modules` and reactivate after re-rooting + soft reboot.

## What this does (the exploit chain)

1. `fastboot oem set-gpu-preemption-value 0 androidboot.selinux=permissive` (Qualcomm ABL cmdline
   injection — patched by Xiaomi in the **Feb 2026** security patch; device must be on an older SPL)
2. Boot with SELinux permissive → press **Jailbreak** in KernelSU Manager (≥ 3.2.0) — Magica
   (userspace, Android 10–16, kernel-agnostic) escalates to uid 0
3. KernelSU late-load → root shell + module support
4. Restore `setenforce 1`

## Device requirements (verified against munch_global)

| Check | Value needed | Your device |
|---|---|---|
| Model | POCO F4 (munch) | 22021211RG ✅ |
| SoC | Qualcomm (SD870 SM8250) | ✅ |
| Android | 10–16 (Magica) | 14 ✅ |
| Security patch | before **2026-02** (ABL fix) | 2025-04-01 ✅ |
| Kernel | any (exploit is userspace) | 4.19.157-perf ✅ |

## Status

- [x] One-click PC tool (`pc-tool/`) — Route B fastboot injection + Magica + KernelSU Jailbreak (temp root, EOL `2025-04-01` `SPL < 2026-02` open)
- [x] Kernel source identified (`MiCode/Xiaomi_Kernel_OpenSource` **munch-s-oss** = 4.19.157, matches `4.19.157-perf-g1f9b135a6fcc`)
- [x] Firmware located + verified carve (mifirm.net/download/21656, `firmware/kernel.Image` `49 MB` `boot.img[4096:+0x3048810]` `e4cdc1`)
- [x] **Kallsyms recovered** `135,664 syms` (`vmlinux-to-elf` `shipped.elf` `55 MB`, `init_task ffffff800ae1c1c0 OFF 0x02d9c1c0` landmark PASS, Codespace `special-umbrella` verified; earlier “stripped” was `3-byte-shift` artifact)
- [x] **Symbol-recovery kernel build** (`tools/build_kernel.sh`, Actions `build-kernel-symbols` + Codespace `8c/32GB`, `munch-s-oss` + shipped `firmware/kernel.config`, `125k syms`) — `5edeab7` `32007329457` green `52s`
- [x] **Struct offsets extracted** (`tools/offsets_probe/` + `tools/munch_port/offset.h` `57 fields` `VA39` + `PLAIN rt_mutex` `0x08/0x10/0x18`): `task_struct` `rt_mutex_waiter` `selinux_state` `cred` layouts for this config
- [x] **KernelSU `.ko` BUILT** `160 KB` `kernelsu/kernelsu.ko` `vermagic 4.19.157-perf-g1f9b135a6fcc` exact match (`kernelsu/README.md`) — load test pending (phone not connected)
- [x] **GhostLock POC port — Wtrwx T878U `gts7l` `4.19.113` base** → **munch `word 15` res-race** `task@21/lock@22/prio@23=res_out[1/2/3]` (`ghostlock/src/fops.c` `out[1/2/3]` one earlier than `T878U 2/3/4`), `SLIDE` anchors `nfulnl_logger 0x02d92478 loggers 0x02d923a0 sysctl_bootid 0x032ea2c4` derived (`shipped.elf` `DATA` fast path `OFF=VA-KIMAGE`), `CFG_* 0x0..0x70` `32B mutex`, `PSELECT/SLIDE shift 15`
- [x] **NDK r29 `munch` artifacts built** `32044916169` green `1m01s` `6c41a88→240797a`: `pc-tool/payloads/munch` `PIE` `133 KB` `cbf421f5…` (`ELF 64-bit LSB pie ARM aarch64 /system/bin/linker64 Android 31`) + `preload.so` `160 KB` `d79c394a…` `baked` `BUILD_FINGERPRINT` `POCO/munch_global/munch:14/UKQ1.240116.001/V816.0.12.0.ULMMIXM:user/release-keys` (`strings` ok), staged flags `--dry/--slide-only/--ks-probe` + `fingerprint-mismatch … aborting no-write exit 2`
- [x] **Cloud-only infra** `.devcontainer` `setup-ndk-r29.sh` `build-munch-poc.yml` `nttld/setup-ndk r29 linux-x86_64 API 31` `PIE` `DYN` `aarch64` verify + `Codespace` `special-umbrella` `4c/16GB` baked `PIE` synced to `pc-tool/payloads/`
- [x] **Docs** `docs/GITHUB-REPO-INDEX.md` 5 sections (every turn's GitHub links), `docs/SLIDE-DERIVATION-PLAN.md` + `tools/munch_port/derive-slide.sh` + `docs/NEXT-STAGE-PLAN.md`, `ghostlock/README.md` + `safety` blockquote `RAM-only` `leak-only` `stale-tag`, `docs/STAGED-ADB-TEST-KIT.md` + `docs/ADB-HANDOFF.md` `S0 dry → S3 full` handoff
- [ ] **SLIDE `__ex_table` TEXT interpolation** (optional refinement via `target_extract.py` full `out/vmlinux` rebuild) — `DATA` fast-path addresses already patch `ghostlock/src/targets/munch/target.h:133-144`
- [ ] Device test **S0 dry** (no-write `waiter_word=15` `overlap 21,22,23/res_out` + `fingerprint-ok`) → `S1 slide` `boot_id` `KASLR` → `S2 ks-probe` `1-D [52] bucket 11` → `S3 full` last (notify you before any `adb`)

## Quick start

```bat
pc-tool\run.bat
```

The tool will:
1. Find (or auto-download) adb/fastboot platform-tools
2. Reboot your phone to bootloader, inject permissive (tries all known command variants), boot
3. Verify SELinux is permissive
4. Install the official KernelSU Manager APK (v3.2.5)
5. Tell you to press **Jailbreak** in the app, then restore enforcing

## Safety notes

> ⚠️ **RAM-only — panic = reboot, not brick. Back up data.**
> The locked bootloader rejects unsigned partition writes. A failed kernel write (GhostLock future path) **cannot brick** the device — worst case is a kernel panic → automatic reboot. 4.19 munch has **no KDP/DEFEX/RKP**, so a false-positive oracle base can corrupt memory and panic **minutes later** (even during an unrelated download) — see skill `references/on-device-exploit-failure-run6.md` run #4. Expect panics while iterating, reboot cleanly between runs, stop and reassess rather than pushing through repeated panics.

- **Temp-root (soft vs cold).** Root is **lost on cold boot** (full `reboot`/`reboot -p`); it **survives soft reboot** (`setprop ctl.restart zygote` / KernelSU soft-reboot). Modules persist in `/data/adb/modules` and reactivate after re-rooting + soft reboot. Do **not** take any OTA (munch is EOL so there are none; if you ever flash a newer ROM, the injection dies). The ABL hole is fixed in the Feb-2026 SPL.
- This is a real privilege-escalation chain. Only run binaries built from source you trust.
- You cannot write to `/system`; `/data` is fully writable while permissive.
- If the fastboot injection fails (`FAILED` on all variants), the phone still boots normally — nothing is modified.
- **Leak-only pattern (GhostLock future path):** before any kernel write, ship a `KS_LEAK_ONLY=1` diagnostic that stops after the KernelSnitch `mm_struct` leak. The child **must** `write(pipe_result_write_fd, &base, …)` before `_exit()` or the parent reads EOF → `status 255` misreports a good leak as failure (Lesson A, fix `9f6cd76`). Bound the leak with `APP_MAX_DIRECT_RAM_OFFSET` / `APP_IS_PLAUSIBLE_MM_BASE` — `is_direct_ptr()` alone passes 38 GiB false positives that panic no-KDP kernels (Lesson B). See `ghostlock/README.md` and `references/on-device-exploit-failure-run6.md`.
- **Stale-tag trap (CI):** `release.yml` creates tag `v<versionName>` **before** building. A failed run leaves a stale tag that poisons every re-run with the same error even after a code fix. Diagnose `gh api …/git/ref/tags/vX.Y.Z --jq .object.sha` vs `git rev-parse HEAD`; fix `gh api -X DELETE …/git/refs/tags/vX.Y.Z`. Delete locally too.
- **Future APK signing:** each ephemeral runner mints a fresh debug keystore → every APK has a different signature → Android refuses updates ("package conflicts with an existing package"). For a stable release fork, create **one** PKCS12 keystore (Python `cryptography`; **store password == key password** or `Given final block not properly padded`), store as `RELEASE_KEYSTORE_B64`/`RELEASE_KEYSTORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD`, add `signingConfigs.create("release")` + `buildTypes.release`, build `assembleRelease` (NOT debug). `lintVitalRelease` runs on release — `ExtraTranslation` fails release while debug passes. Verify with `scripts/apk_v2_cert.py` (pair `0x7109871a`). First hop after switching keys needs **one uninstall**, then updates are direct. Back up the keystore outside the repo.

## References

See `docs/research.md` for the full source trail (XDA, KernelSU, Magica, NebuSec).

**Use only on devices you own.**
