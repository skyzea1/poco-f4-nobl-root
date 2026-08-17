# GitHub Repo Index — poco-f4-nobl-root (local-only collection)

> Collected 2026-08-17 without network fetch — from `docs/research.md`, `docs/PORTING-F4.md`, `README.md`, `tools/build_kernel.sh`, `tools/ksu_build.sh`, `kernelsu/README.md`, `.github/workflows/*.yml` comments, skill `android-locked-bootloader-root` (`SKILL.md` + `references/poco-f4-munch-assessment.md`), and local clones under `C:/Users/athif/f4-root-work/glcheck` (10) + `C:/Users/athif/f4-root-work/aresin` + `C:/Users/athif/f4-root-work/munch-s-oss` (remotes via `git remote -v`).

## 1 — Upstream IonStack / GhostLock (CVE-2026-43499)

| Repo | URL | Role | Local clone |
|------|-----|------|-------------|
| `NebuSec/CyberMeowfia` | https://github.com/NebuSec/CyberMeowfia/tree/main/IonStack/CVE-2026-43499 | Original IonStack GhostLock PoC (futex PI stack UAF); research https://nebusec.ai/research/ionstack-part-2 | `C:/Users/athif/f4-root-work/glcheck/NebuSec_CyberMeowfia` |
| `suominen/ghostlock` | https://github.com/suominen/ghostlock | Patch-status tracker site (frozen 2026-08-06) — records fix commits/CVE ranges | `C:/Users/athif/f4-root-work/glcheck/suominen_ghostlock` |
| `Linuxoid-cn/CVE-2026-43499-Poc-Analysis` | https://github.com/Linuxoid-cn/CVE-2026-43499-Poc-Analysis | Generic arm64 framework: boot.img+profile → `generate_target.py` → `target.h`/`preload.so` | `C:/Users/athif/f4-root-work/glcheck/Linuxoid-cn_CVE-2026-43499-Poc-Analysis` |
| `villager1314/CVE-2026-64560-Analysis` | https://github.com/villager1314/CVE-2026-64560-Analysis | posix-cpu-timers UAF (v5.7+) — checked, **NOT** applicable to 4.19 (POCO F4) | — (research.md ref only) |
| `JoinChang/ghostlock-oneplus` | https://github.com/JoinChang/ghostlock-oneplus | OPLUS 6.6/6.12 reference port — best feasibility + feasibility-table docs; `extract_btf.py`/`check_feasibility.py` | — (skill/research ref; no local clone) |

## 2 — Device Ports (per-device; none is universal)

| Repo | URL | Role | Local clone / notes |
|------|-----|------|---------------------|
| `Wtrwx/smt878u-ionstack-poc` ⭐ T878U | https://github.com/Wtrwx/smt878u-ionstack-poc | Samsung Galaxy Tab S7 (SM-T878U `gts7l`, SD865, Android 13, SDK 33) — pure-C host-assisted re-root PoC, profile-locked | `C:/Users/athif/f4-root-work/glcheck/Wtrwx_smt878u-ionstack-poc` (also task-local clone) |
| `NothingFumo/ghostlock-aresin` ⭐ aresin 4.14 | https://github.com/NothingFumo/ghostlock-aresin | POCO F3 GT / Redmi K40 Gaming (aresin, MT6893, 4.14.186) — **data-only physmap** template for old non-GKI; adaptation walkthrough `boot.img→vmlinux→pahole→target.h` | `C:/Users/athif/f4-root-work/aresin` + `C:/Users/athif/poco-f4-nobl-root` port recipe |
| `datfooldive/ghostlock-emerald` | https://github.com/datfooldive/ghostlock-emerald | POCO M6 Pro (emerald, MT6789, 6.12.30) — offset table example | `C:/Users/athif/f4-root-work/glcheck/datfooldive_ghostlock-emerald` |
| `Colorful-glassblock/duchamp-root` | https://github.com/Colorful-glassblock/duchamp-root | Xiaomi K70E (duchamp) — IonStack one-click root, K70U tuning params | `C:/Users/athif/f4-root-work/glcheck/Colorful-glassblock_duchamp-root` |
| `HYCQAQ/Logitech-G-Cloud-GhostLock-CVE-2026-43499` | https://github.com/HYCQAQ/Logitech-G-Cloud-GhostLock-CVE-2026-43499 | Logitech G Cloud — documented **infeasible**: Qualcomm rewrote rtmutex (rbtree→bitmap), `rb_erase` write primitive absent | `C:/Users/athif/f4-root-work/glcheck/HYCQAQ_Logitech-G-Cloud-GhostLock-CVE-2026-43499` |
| `soralis0912/CVE-2026-43499-warhol-root` | https://github.com/soralis0912/CVE-2026-43499-warhol-root | Xiaomi 17T Pro (warhol, MT6993, GKI 6.12 android16) — **working** both preloader variants, `generate_target.py` strict GKI gate | `C:/Users/athif/f4-root-work/glcheck/soralis0912_CVE-2026-43499-warhol-root` |
| `x-spy/CVE-2026-43499-popsicle` | https://github.com/x-spy/CVE-2026-43499-popsicle | Xiaomi 17/Pro/Ultra (popsicle, 6.12.23 GKI) — `generate_target.py` from `boot.img + xbl_config.img` | `C:/Users/athif/f4-root-work/glcheck/x-spy_CVE-2026-43499-popsicle` |
| `Linuxoid-cn/Mi8E5-Unlocker-by-CVE-2026-43499` | https://github.com/Linuxoid-cn/Mi8E5-Unlocker-by-CVE-2026-43499 | Mi 8e5 automation unlocker (ADB/Fastboot + IonStack) | `C:/Users/athif/f4-root-work/glcheck/Linuxoid-cn_Mi8E5-Unlocker-by-CVE-2026-43499` |

> `ghostlock-oneplus` (OPLUS) has no local clone but is the canonical feasibility reference cited in skill + research.md.

## 3 — Tooling (KernelSU, Magica, app scaffolding, catalog)

| Repo | URL | Role |
|------|-----|------|
| `tiann/KernelSU` | https://github.com/tiann/KernelSU + https://github.com/tiann/KernelSU/releases | KernelSU module + Manager APK (≥3.2.0 has Magica jailbreak PR #3268). Release APK: `KernelSU_v3.2.5_32525-release.apk` (used by `pc-tool/rootmypoco.py`). Fetched in `tools/ksu_build.sh` via `https://github.com/tiann/KernelSU.git` |
| `vvb2060/Magica` | https://github.com/vvb2060/Magica | Userspace privesc (public domain) — Android 10–16 when SELinux permissive (seccomp disabled); kernel-agnostic → works on 4.19 |
| `BuSung-dev/Root-My-Galaxy` | https://github.com/BuSung-dev/Root-My-Galaxy | Samsung one-click APK template (Apache-2.0) — app/payload split, `docs/PORTING.md` is the firmware→profile authority; payloads cover 5.10/5.15/6.1/6.6. S20 Exynos 990 compat patch is the reference for 4.19 `KernelSU-v3.2.5-4.19-compat.patch` |
| `lokey0905/rootWithoutUnlockBootloaderList` | https://github.com/lokey0905/rootWithoutUnlockBootloaderList | Chinese catalog of no-BL root vulns with per-vendor device tables (ABL injection, Adreno CVE-2025-21479, GBL, MTK preloader, Dirty Pipe, GhostLock, etc.) |
| `R0rt1z2/fenrir` | https://github.com/R0rt1z2/fenrir | MTK preloader secure-boot bypass — EL3 code exec (MediaTek route; Xiaomi/POCO not MTK) |
| `aria2/aria2` | https://github.com/aria2/aria2 | Parallel download tool (`aria2c -x8 -s8`) cited in skill for fast Xiaomi CDN fetches (bigota throttling workaround) |

## 4 — Xiaomi / ABL / Kernel Source

| Repo / Commit | URL | Role |
|---------------|-----|------|
| `MiCode/Xiaomi_Kernel_OpenSource` — **munch-s-oss** | https://github.com/MiCode/Xiaomi_Kernel_OpenSource (branch `munch-s-oss`, tarball https://github.com/MiCode/Xiaomi_Kernel_OpenSource/archive/refs/heads/munch-s-oss.tar.gz) | Official OSS: munch 4.19.157 ✅ (only branch; commit `g1f9b135a6fcc` NOT in OSS — shipped kernel is newer). Rebuilt in `tools/build_kernel.sh` to recover symbols. Local clone: `C:/Users/athif/f4-root-work/munch-s-oss` (blob:none) |
| `munch-devs/android_kernel_xiaomi_munch` | https://github.com/munch-devs/android_kernel_xiaomi_munch | Community SM8250 kernel fallback (research.md / PORTING-F4.md) |
| `sandboXimi/android_kernel_xiaomi_munch` | https://github.com/sandboXimi/android_kernel_xiaomi_munch | Community SM8250 kernel fallback |
| `PixelExperience-Devices/kernel_xiaomi_sm8250` | https://github.com/PixelExperience-Devices/kernel_xiaomi_sm8250 | Community SM8250 kernel |
| `UtsavBalar1231/kernel_xiaomi_sm8250` | https://github.com/UtsavBalar1231/kernel_xiaomi_sm8250 | Community SM8250 kernel |
| ABL fix commits (Codelinaro, not GitHub) | https://git.codelinaro.org/clo/la/abl/tianocore/edk2/-/commit/fb8e864254cdc370670233e3cb73a2b18ff33c9f and `78297e8cfe091fc59c42fc33d3490e2008910fe2` | Xiaomi Feb 2026 patch for `fastboot oem set-gpu-preemption` / `set-hw-fence-value` cmdline injection (research.md primary chain) |

## 5 — This Repo

| Repo | URL | Role |
|------|-----|------|
| `skyzea1/poco-f4-nobl-root` (private) | https://github.com/skyzea1/poco-f4-nobl-root | **POCO F4 (munch_global, SD870, 4.19.157-perf-g1f9b135a6fcc, HyperOS V816.0.12.0.ULMMIXM, SPL 2025-04-01)** — working Route B chain: `fastboot oem set-gpu-preemption-value 0 androidboot.selinux=permissive` → Magica → KernelSU late-load. Contains `pc-tool/run.bat`+`rootmypoco.py`, `firmware/kernel.Image` (correct v3 carve), `tools/build_kernel.sh`+`ksu_build.sh`, `.github/workflows/build-kernel.yml`+`build-munch-poc.yml`, `ghostlock/` (aresin-derived), `kernelsu/kernelsu.ko` (4.19 compat) |

## Source provenance (which file cited which link)

- `docs/research.md` (8 unique): Magica, KernelSU/releases, lokey0905 catalog, CyberMeowfia, ghostlock-oneplus, ghostlock-aresin, Root-My-Galaxy, villager1314 Analysis + backticks for `MiCode/munch-s-oss` + 4 community SM8250 kernels.
- `tools/build_kernel.sh`: `MiCode/.../munch-s-oss.tar.gz`
- `tools/ksu_build.sh` + `kernelsu/README.md`: `tiann/KernelSU.git` + `MiCode/...git`
- `pc-tool/rootmypoco.py`: `tiann/KernelSU/releases/download/v3.2.5/...apk` + `https://github.com/tiann/KernelSU/releases`
- Skill `android-locked-bootloader-root/SKILL.md` repo map adds `datfooldive/ghostlock-emerald`, `x-spy/popsicle`, `R0rt1z2/fenrir`, `aria2/aria2`, `skyzea1/s20-root-app` (example fork), `skyzea1/poco-f4-nobl-root`.
- `.github/workflows/*.yml`: no `github.com` URLs in comments — logic points at `tools/build_kernel.sh` and `ghostlock/` + `tools/munch_port/`; actions are `actions/checkout@v4`, `nttld/setup-ndk@v1`, `actions/upload-artifact@v4`.

## Local clone inventory (verified 2026-08-17)

- `C:/Users/athif/f4-root-work/glcheck` — 10 clones: `Colorful-glassblock/duchamp-root`, `datfooldive/ghostlock-emerald`, `HYCQAQ/Logitech-G-Cloud-GhostLock-CVE-2026-43499`, `Linuxoid-cn/CVE-2026-43499-Poc-Analysis`, `Linuxoid-cn/Mi8E5-Unlocker-by-CVE-2026-43499`, `NebuSec/CyberMeowfia`, `soralis0912/CVE-2026-43499-warhol-root`, `suominen/ghostlock`, `Wtrwx/smt878u-ionstack-poc`, `x-spy/CVE-2026-43499-popsicle`
- `C:/Users/athif/f4-root-work/aresin` → `NothingFumo/ghostlock-aresin`
- `C:/Users/athif/f4-root-work/munch-s-oss` → `MiCode/Xiaomi_Kernel_OpenSource` (munch-s-oss)
- `C:/Users/athif/poco-f4-nobl-root` → `skyzea1/poco-f4-nobl-root`

_Deduplicated total unique GitHub repos/URLs cited: 19 (12 direct `https://github.com` URLs in repo files + 7 short `org/repo` refs expanded from skill/research backticks + 10 glcheck remotes that overlap but confirm provenance)._
