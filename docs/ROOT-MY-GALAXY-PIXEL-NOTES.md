# Root My Galaxy / Root My Pixel — verification notes on the Google Search export

**Source reviewed:** user-supplied `Google-Search_Root-my-galaxy-and-pixel-github_20261227-0559.md` (Google AI search export, 27 Dec 2026).  
**Method:** repository metadata and READMEs were checked through the GitHub API on 27 Dec 2026. No third-party APK was downloaded, installed or executed.

## What the export gets right

The named repositories exist and match the high-level descriptions:

| Repository | Verified metadata / README finding |
|---|---|
| [`BuSung-dev/Root-My-Galaxy`](https://github.com/BuSung-dev/Root-My-Galaxy) | Kotlin; description: KSU installer for supported Samsung Galaxy firmware with CVE-2026-43499. README: one-click installer for explicitly supported Samsung model + kernel combinations; device feed and native payloads live separately. |
| [`BuSung-dev/Root-My-Galaxy-Payloads`](https://github.com/BuSung-dev/Root-My-Galaxy-Payloads) | Signed device profiles, mobile exploit payloads and KernelSU artifacts. Root My Galaxy selects a payload whose model list and three-part kernel version match the phone. |
| [`alex193a/Root-My-Pixel`](https://github.com/alex193a/Root-My-Pixel) | Kotlin; description: jailbreak supported Google Pixel phones with CVE-2026-43499 or CVE-2026-98260. README: temporarily gain root with ReSukiSU in one tap using the NebuSec IonStack exploit; Shizuku (UID 2000) is required to stage/execute payload binaries in `/data/local/tmp`. |
| [`MahanYTT/UniRoot-Next`](https://github.com/MahanYTT/UniRoot-Next) | Kotlin; one-tap KernelSU-Next/KernelSU app for Samsung Galaxy and Android GKI 2.0 devices, no bootloader unlock, Knox `0x0`. |
| [`JingMatrix/pixel-ksu-root`](https://github.com/JingMatrix/pixel-ksu-root) | C research/exploit runner for Pixel devices, driven from a host over ADB. KernelSU module lives in RAM; reboot is the uninstall. Its table lists CVE-2026-43499 GhostLock, CVE-2026-43049 FFWheel and other candidates. |
| [`NebuSec/CyberMeowfia`](https://github.com/NebuSec/CyberMeowfia) | Upstream PoC/exploit repository. Lists **IonStack part II — GhostLock**, a stack-UAF, as CVE-2026-43499; source under `IonStack/CVE-2026-43499`. |

## Important corrections and unverified claims

1. **Root My Pixel is no longer described as only CVE-2026-43499.** Its current repository description also names **CVE-2026-98260**. The README still documents the CVE-2026-43499 IonStack path in detail. Treat “only 43499” as incomplete.
2. **GhostLock is a futex/rt_mutex stack use-after-free, not “IonStack/DMA-BUF handling”.** NebuSec calls CVE-2026-43499 a stack-UAF that existed for years. JingMatrix’s README explains the futex PI walk following a dangling `rt_mutex_waiter` stack slot. The “IonStack” name is a research-series title; it should not be read as Android ION/DMA-BUF being the vulnerable subsystem.
3. **The detailed “direct app mode” mechanism in the export is not established by these READMEs.** Claims that the bug is reached through DMA-BUF ioctls, that a JNI library inside the app overwrites its own `cred`, disables SELinux and late-loads KernelSU are not stated in the Root My Galaxy or Root My Pixel READMEs reviewed here. Root My Galaxy’s README confirms model/kernel-matched payload selection, but not that exact internal chain. Treat those paragraphs as AI-generated explanation needing source verification.
4. **“Root My Galaxy makes Shizuku optional for most models; Pixel strictly requires it” is only partly verified.** Root My Pixel’s README explicitly lists Shizuku as a requirement. The Root My Galaxy README does not document Shizuku modes or the model-by-model optional/required table in the export, so that Galaxy-specific breakdown remains unverified here.
5. **Success is not guaranteed.** Root My Pixel’s README warns the exploit is not 100% reliable and some users need many attempts. Both projects are device/firmware-specific research tools, not universal root solutions.

## Relation to RootMyPoco

- The projects share the public **GhostLock/CVE-2026-43499** research lineage, but target different devices and kernels. RootMyPoco is scoped to POCO F4 `munch` on HyperOS V816.0.12.0 and kernel `4.19.157-perf-g1f9b135a6fcc` with its own audited port and bundled payload `2a934e5`; none of these repositories is a drop-in payload for munch.
- RootMyPoco and Root My Pixel both use **Shizuku UID 2000** to stage/execute a native payload in `/data/local/tmp` without initial root.
- Root My Pixel integrates **ReSukiSU/KernelSU** with a root manager/daemon and RAM module. RootMyPoco deliberately does **not** install a manager or KernelSU module: it proves a bounded root child, runs allowlisted read-only diagnostics, cleans up and loses everything on reboot. Alpha12's integrity/evidence UI does not change that boundary.
- This export is useful as a landscape/reference note, not as implementation evidence for RootMyPoco. No code or claims from it were adopted into the app.

## On-device context from the same session

The alpha11 native testing on the POCO F4 reinforced why vendor-specific claims must stay scoped: even the munch port can still fail closed (`n=879`, which the controller watchdog handled) or reboot at the trigger on a strong-looking sample (`n=3586`), and one trial returned `NATIVE_RC=137` early. Alpha12 was installed and its read-only UI was observed, but no alpha12 native trial was run at 32% battery. These are native reliability observations from alpha11, not endorsement of another project’s reliability and not a verified-root result for alpha12.

**Update (2026-12-28, `0.4.0-alpha.8`):** the same GhostLock / CVE-2026-43499 lineage is still the only munch route; nothing from Root My Galaxy or Root My Pixel was adopted. Fresh-boot trials of alpha.7 measured the adaptive anchor gate: 3 verified root sessions (`uid=0(root)`, `CapEff=0000003fffffffff`, `ROOT_APP_OK`, clean `session-shutdown`), 2 fail-closed refusals at the 3x hard floor (zero writes, boot retryable) and 1 stage-1 kernel panic (boot `082d842c`). KernelSU late-load remains Phase 6 — native mode 52 `sukisu <ko> <setup.sh> [apk]` and `kernelsu/kernelsu.ko` (vermagic matches) exist but are unvalidated on device; Root My Galaxy's app-domain (no Shizuku) mode does not apply to munch's 4.19 shell-only route. Root My Pixel's code has no license and cannot be copied.
