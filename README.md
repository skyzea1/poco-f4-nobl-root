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

- Do **not** take any OTA (munch is EOL so there are none; if you ever flash a newer ROM, the
  injection dies). The ABL hole is fixed in the Feb-2026 SPL.
- This is a real privilege-escalation chain. Only run binaries built from source you trust.
- You cannot write to `/system`; `/data` is fully writable while permissive.
- If the fastboot injection fails (`FAILED` on all variants), the phone still boots normally —
  nothing is modified.

## References

See `docs/research.md` for the full source trail (XDA, KernelSU, Magica, NebuSec).

**Use only on devices you own.**
