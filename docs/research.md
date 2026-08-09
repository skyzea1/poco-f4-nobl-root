# Research trail & references

## The exploit chain used here (primary path)

1. **Qualcomm ABL fastboot cmdline injection** — `fastboot oem set-gpu-preemption-value 0
   androidboot.selinux=permissive` (also `set-gpu-preemption`, `set-hw-fence-value` variants).
   Patched by Xiaomi in the Feb 2026 security patch. munch is EOL and on SPL 2025-04-01 → open.
   - Fix references: `https://git.codelinaro.org/clo/la/abl/tianocore/edk2/-/commit/fb8e864254cdc370670233e3cb73a2b18ff33c9f`
     (`set-gpu-preemption`), `.../commit/78297e8cfe091fc59c42fc33d3490e2008910fe2` (`set-hw-fence-value`)
2. **Magica** (vvb2060) — userspace privilege escalation when seccomp is disabled
   (SELinux permissive), Android 10–16. Kernel-agnostic.
   - https://github.com/vvb2060/Magica (public domain)
3. **KernelSU Jailbreak** — integrated into official KernelSU ≥ 3.2.0 (PR #3268
   "feat: jailbreak by Magica", Mar 2026). Manager APK from official GitHub releases.
   - https://github.com/tiann/KernelSU/releases (v3.2.5 current)
   - Late-load docs: https://kernelsu.org/guide/module.html#late-load-mode
   - Known failure mode: mismatched module → freeze/reboot (issue #3468)

## XDA threads

- "The Holy Grail: Universal No-BL Root for Qualcomm Devices" —
  https://xdaforums.com/t/4782827
- "Universal Xiaomi/Redmi No-BL Root (No Unlock Needed!)" —
  https://xdaforums.com/t/4781589 (tool mirror in post #17 by pca017071)
- Original research: https://blog.erroro.moe/posts/xiaomi-root-privilege-escalation-exploit-with-shizuku/

## Reddit / device reports

- r/androidroot "I Root my phone (Bootloader locked) with CVE" — https://www.reddit.com/r/androidroot/comments/1vddzo5/
  (GhostLock-focused; the source of the original ask. Not needed for this device.)
- Device compat/risk list (zh): https://github.com/lokey0905/rootWithoutUnlockBootloaderList

## GhostLock (CVE-2026-43499) — fallback path, NOT required for POCO F4

- Research: https://nebusec.ai/research/ionstack-part-2 (futex-PI stack UAF, kernel 2.6.39–7.1)
- Original PoC: https://github.com/NebuSec/CyberMeowfia/tree/main/IonStack/CVE-2026-43499
- OnePlus port: https://github.com/JoinChang/ghostlock-oneplus (offsets + stack-layout feasibility notes)
- Old-kernel port (4.14, MediaTek): https://github.com/NothingFumo/ghostlock-aresin
- Samsung one-click app (reference for app architecture): https://github.com/BuSung-dev/Root-My-Galaxy
  (Apache-2.0; app/payload separation pattern)
- Porting procedure reference: Root-My-Galaxy-Payloads `docs/PORTING.md`
- **Why not for this phone**: no public 4.19 port exists; exploit feasibility depends on
  compiler stack layout, not just kernel version; multiple devices documented as infeasible.

## Kernel source

- Xiaomi official (only branch): `MiCode/Xiaomi_Kernel_OpenSource` **munch-s-oss** — 4.19.157 ✅
- Community: `munch-devs/android_kernel_xiaomi_munch`, `sandboXimi/android_kernel_xiaomi_munch`,
  `PixelExperience-Devices/kernel_xiaomi_sm8250`, `UtsavBalar1231/kernel_xiaomi_sm8250`

## CVE-2026-64560 — checked, NOT applicable

- posix-cpu-timers UAF, introduced kernel **v5.7** (2020) — POCO F4 (4.19) unaffected.
- Analysis: https://github.com/villager1314/CVE-2026-64560-Analysis
