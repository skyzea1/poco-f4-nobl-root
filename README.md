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

- [x] One-click PC tool (`pc-tool/`)
- [x] Private repo + docs
- [x] Kernel source identified (`MiCode/Xiaomi_Kernel_OpenSource` **munch-s-oss** = 4.19.157, matches)
- [x] Firmware located (mifirm.net/download/21656, direct CDN verified)
- [x] **Symbol-recovery kernel build** (`tools/build_kernel.sh`): munch-s-oss rebuilt
      with the shipped config on GitHub Actions/Codespace → 125k symbols + string-anchor
      alignment onto the shipped Image (whose kallsyms Xiaomi stripped)
- [x] **Struct offsets extracted** (`tools/offsets_probe/`): task_struct/rt_mutex_waiter/
      selinux_state/cred layouts for this exact config
- [x] **KernelSU `.ko` BUILT** (`kernelsu/kernelsu.ko`, vermagic exact match) —
      on-device load test pending (phone not connected). See `kernelsu/README.md`
- [x] **Shipped-kernel kallsyms RECOVERED** (the "stripped kallsyms" result was an artifact
      of a 3-byte-shifted kernel extraction; corrected carve + `vmlinux-to-elf` = 135k symbols)
- [x] **GhostLock feasibility verdict: INFEASIBLE on this firmware** — freed waiter lands at
      pselect word 15 (needs ≤ word limit of 3); no NFDS works (see `docs/PORTING-F4.md`).
      Same infeasibility class as documented OPPO/realme PGO-layout devices.
- [ ] ~~**No-PC one-click APK**~~ — **blocked by the verdict**: no kernel exploit path exists
      on OS1.0.12.0.ULMMIXM. Revisit only on a different firmware build. The no-PC goal
      remains open via other userspace paths (none currently known for locked BL + this SPL).
- [ ] Device test of fastboot injection (run the tool, tell us the output) + kernelsu.ko load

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
