# RootMyPoco — Clear Project Roadmap

**Current status (2026-12-28):** Temporary in-memory root is verified on the POCO F4 with
`0.4.0-alpha.8` (versionCode 21). It is not permanent root. The native chain now uses an
adaptive KASLR anchor gate (agreement-based acceptance, hard floor 3x) and commits the
per-boot marker only after a real kernel write. Fresh-boot trial evidence for alpha.7:
3 verified root sessions, 2 fail-closed refusals (zero writes, boot stays retryable) and
1 stage-1 kernel panic. Remaining work is tracked in Phase 6 (reliability hardening,
KernelSU late-load wiring, multi-build compatibility, UX polish).

---

## Phase 1 — Core exploit and verification ✅ Complete

- [x] Confirm exact target: POCO F4 Global `munch`, HyperOS `V816.0.12.0.ULMMIXM`, kernel `4.19.157-perf-g1f9b135a6fcc`
- [x] Recover munch kernel symbols and offsets from the supplied firmware image
- [x] Move all builds to GitHub Actions; no local compilation or WSL
- [x] Validate KASLR leak on the phone
- [x] Validate current-task pointer leak and repeatability checks
- [x] Measure actual runtime stack geometry
- [x] Fix trigger instability by using zero `init_task` fields as fake locks
- [x] Confirm controlled kernel write by changing SELinux from Enforcing to Permissive
- [x] Complete three-stage same-boot chain:
  - [x] Stage 1: SELinux Permissive
  - [x] Stage 2: `real_cred = init_cred`
  - [x] Stage 3: `cred = init_cred`
- [x] Verify a root child reports `uid=0`, `euid=0`, full effective capabilities
- [x] Verify a root shell child prints `ROOT_SHELL_OK` and exits successfully
- [x] Confirm root is temporary and lost on reboot
- [x] Add fail-closed checks for device identity, hashes, leaks, and boot state
- [x] Merge verified source and documentation into GitHub `main`
- [x] Add categorized documentation, changelog, roadmap, FAQ, policies, templates

---

## Phase 2 — Native stabilization ✅ Complete — verified root flow; reliability telemetry records real trials and remaining variance

These are the critical prerequisites for a reliable one-tap app.

### 2.1 Fix or safely handle the corrupted supplementary gid

**Status: complete and device-verified (build `2a934e5`).**

The earlier repair failures were caused by calling `setresgid` in the mismatched
long-lived parent. A fork child receives a fresh matched `real_cred == cred` pair;
inside that child `setresgid(0,0,0)` and `setresuid(0,0,0)` both return 0 and clear
the corrupted gid/suid. The detached `realcred` child stage was ineffective for
the parent and was removed.

- [x] Understand exactly which credential fields the collateral store corrupts
- [x] Avoid corrupting `init_cred+8`, or repair the active process credentials safely
- [x] Verify normal tools such as `id`, package manager calls, and shell commands without gid warnings
- [x] Confirm behavior remains memory-only and reboot-restorable

Evidence: all five session commands logged `session-child-repair rg=0 ge=0 ru=0 ue=0`;
`id` returned `uid=0(root) gid=0(root) groups=0(root)` and `/proc/self/status`
showed `Uid: 0 0 0 0`, `Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`.

**Done when:** a root child has clean uid/gid behavior and common root commands work without warnings.

### 2.2 Build a controlled root-session helper

**Status: complete and device-verified (build `8779a99`).**

- [x] Replace the current “fork validation children then pause forever” behavior
- [x] Provide a controlled command/session interface for root operations
- [x] Support clean shutdown or explicit session end
- [x] Report clear states: probing, staging, root active, failed, reboot required
- [x] Ensure leftover threads/processes cannot destabilize the phone

**Done when:** the native process can perform useful root commands on request and exit or stop cleanly.

Evidence: on clean boot `7b72ad43-…`, `session` reached `session-ready`, executed five
shell commands as uid 0 with `CapEff: 0000003fffffffff`, logged `session-eof` and
`session-shutdown`, returned process status 0, and left no process behind. Plain `id`
still warns about the corrupted gid; `getenforce`, `echo`, and `/proc/self/status`
worked. The gid limitation remains tracked in 2.1.

### 2.3 Create one native orchestrator

**Status: complete and device-verified (build `7868fb4`).**

- [x] One command runs all preflight checks and all three stages
- [x] Use separate fake-lock regions automatically
- [x] Refuse to run on a dirty boot or mismatched firmware/kernel
- [x] Verify artifact SHA-256 and expected root evidence
- [x] Emit stable machine-readable status markers for the app
- [x] Handle failure by reporting clearly and requiring reboot when needed

**Done when:** one native entry point reliably reaches verified root on a clean boot and returns structured status.

Evidence: `munch-stamp auto < commands` on clean boot `d2c7220a-…` recorded
`auto-start`, `auto-preflight-ok`, `auto-stage1-ok`, `auto-stage2-ok`,
`auto-stage3-exec`, `session-ready`, five successful root shell children, `session-eof`,
and `session-shutdown`, returning `AUTO_RC=0` with no leftover process. A second
invocation on the same boot returned `SECOND_AUTO_RC=13` and recorded
`auto-refuse-not-enforcing` before any write. Kernel release, uid 2000, initial
Enforcing state, boot ID, and a per-boot marker are checked in preflight. Artifact
SHA-256 verification remains a caller/app responsibility before execution.

### 2.4 Reliability and safety testing

- [x] Repeat clean-boot tests multiple times
- [x] Record observed success and interrupted-run rate locally (alpha6 synchronous pending-run journal and History reliability panel; an interrupted run means suspected panic/reboot/loss, not a confirmed panic; no stable rate is claimed without real phone trials)
- [x] Confirm behavior after normal reboot and after an intentional panic
- [x] Verify logs and cleanup behavior
- [x] Confirm no persistent boot/system partition changes (AVB audit; only diagnostic logs in `/data/local/tmp`)

**Reliability evidence so far:** trials are too few and mixed across builds to
publish a stable rate. `7868fb4`: one success, one stage-1 panic with weak `n=1593`.
The minimum-sample gate (`n >= 2200`, votes `>= 2100`) was added in `df32dfb`.
Hardened `df32dfb`: direct trials had two successes (`43.4 s`, `41.2 s`), one live
weak-sample refusal at `n=1680` without panic, and two app-driven panics (stage 1
with `n=2802`; stage 2 after stage 1 success with `n=3964`). The weak-refusal build
parked W and hung; `7445ed0` changes the generic path to terminate the stage
instead of falling back. Its first validation run panicked, so `7445ed0` still
needs verification. A further `7445ed0` trial on boot `8f5e839a-…` sampled
`3921/3926 n=3926` but still panicked at stage 1 `pre-trigger` after 26.5 s. Strong
sample counts therefore do not guarantee success; the trigger race itself still
needs investigation before a success rate is meaningful.

**Reliability hardening round:** a controlled stage-2 timeout race was fixed by
arming T2's timed wait only after T1 is confirmed queued (`e062094`, verified).
Following an independent read-only review, root stages were changed to finish
priority/logging work before stamping and release H_B immediately after W completes
the stack stamp, with pre-stamp and stamp-result checks (`28d31d7`). First clean-boot
trial of `28d31d7` succeeded (`AUTO_RC=0`, 43.5 s, all stages `post-trigger`, final
uid/euid 0). More clean-boot trials are required before recording a rate.

**Clean-gid build:** `2a934e5` removes the ineffective detached `realcred` child,
repairs credentials in each matched fork child, and invokes generic cleanup. First
clean-boot trial succeeded in 30.1 s with `AUTO_RC=0`, `cal-ret=-110` and
`generic-cleanup-ok` for both effective writes, clean gids, and clean shutdown.
More trials are still needed for a rate.

**Latest review findings:** generic fast stages previously returned from main
without `stage_cleanup()`, leaving dangling PI state during teardown; build
`73b7b9a` adds cleanup after post-trigger evidence but its first trial panicked at
stage 1 `pre-trigger`, so it remains unverified. Also, `init_task+0x900/+0x940`
overlap live non-PI task fields and are not safe long-term fake locks. Proposed
replacement: a fresh zeroed fake rt_mutex inside the MCAST copy scratch at
`stack_base+0x3c80` (`buf+0x20`), pending confirmation that destination offset is
stable. GPT-6.3 Astra general credential guidance confirms no supported syscall
ordering can guarantee repair of corrupted credentials; avoiding collateral
corruption is preferred.

**Persistent-change audit (boot `8f5e839a-…`, after repeated tests):**
`ro.boot.verifiedbootstate=green`, `ro.boot.vbmeta.device_state=locked`,
`ro.boot.flash.locked=1`, `ro.boot.veritymode=enforcing`, vbmeta digest
`b6d5e97009052ed78055dfa5aae1adf266d6f1b88977e9df5b7cb3eaf7dc39ec`;
`/` and `/vendor` are read-only EROFS mounts. Expected persistent test output is
limited to diagnostic files in `/data/local/tmp`.
After the later panic, the recovered boot `74786aa0-…` was again AVB green with the
same vbmeta digest.

**Alpha.6–alpha.7 anchor-gate trials (2026-12-28, `munch` 4.19.157):** the KASLR anchor gate was changed from a fixed ratio to a proportional, agreement-based rule. `alpha.6` (4x re-sample floor) refused boot `6b2add20` at 3.1x with zero writes; `alpha.7` (accept a single sample at >=5x with `best >= 0.5*samples`, or >=2 of 3 samples returning the same slide at >=3x; hard floor 3x) produced: boot `5934dd18` PASS (agreement 2/2, `uid=0(root)`, `CapEff=0000003fffffffff`, `ROOT_APP_OK`, clean `session-shutdown`); boot `94530e46` refused twice at 2.88x and 2.79x (hard floor, zero writes, marker unchanged, boot retryable) then PASS on the third attempt (agreement 2/2); boot `829dea6b` PASS (agreement 2/2); boot `082d842c` PANIC at stage-1 write (`pre-trigger`, `w-stack-votes=8168/8192 n=8192`, `gl12.out` zeroed so the anchor numbers were lost). Tally: 3 pass, 2 refusals, 1 panic. `alpha.8` adds the connection type (USB/Wireless) to history and mirrors history to `/data/local/tmp/rootmypoco-history.json`.

**Done when:** root success is repeatable enough for a beta app and all limitations are documented.

---

## Phase 3 — Android one-tap controller app ✅ Complete

Modeled on Root My Galaxy and Root My Pixel: normal Compose app + Shizuku-launched native helper.

### 3.1 App foundation

- [x] Create Android app module using Kotlin + Jetpack Compose
- [x] Add exact-device compatibility screen: model, fingerprint, kernel string
- [x] Add clear unsupported-device fail-closed screen
- [x] Add warnings: temporary root, possible reboot, backup recommendation, reboot after use

**Status note:** MVP source is in `android/` and APK assembly succeeded. After the
user approved installation and started Shizuku, the hardened-payload APK installed,
showed `Supported exact build`, and obtained Shizuku permission. The first app-driven
run panicked at stage 1 `pre-trigger`; end-to-end app success is not yet verified.
See `android/README.md`.

### 3.2 Shizuku integration

**Implementation status:** code is written and compiled; device verification is
pending installation and a running Shizuku service.

- [x] Detect whether Shizuku is running (implemented)
- [x] Request and verify Shizuku permission (implemented)
- [x] Execute native helper as uid 2000 (implemented, not yet device-verified)
- [x] Stage bundled payload to `/data/local/tmp` (implemented)
- [x] Stream logs and process status back to the app (implemented via remote shell output)

### 3.3 Native payload integration

- [x] Bundle the munch native orchestrator as an app asset/native file
- [x] Verify its SHA-256 before execution (bundled and on-device checks implemented)
- [x] Start read-only preflight and display results (part of native `auto`; UI shows log)
- [x] Run the three stages with progress UI (live phase timeline and streamed native log implemented in alpha6; compiled/tested in cloud, phone validation pending)
- [x] Verify final uid/euid and capabilities in app logic and on device (alpha8 app-driven trial showed SESSION VERIFIED with uid/gid 0, full CapEff, ROOT_APP_OK and NATIVE_RC=0)
- [x] Provide controlled temporary-root actions through the root-session helper (alpha9 allowlisted read-only actions device-verified as uid 0: kernel identity, SELinux context, capability sets; optional limits/mount view. No arbitrary shell text accepted.)
- [x] Provide clear cleanup/reboot state (warnings and post-run reboot status in UI)

### 3.4 Remote APK builds

- [x] Add GitHub Actions Gradle build workflow
- [x] Build debug APK remotely
- [x] Upload APK as Actions artifact
- [x] Verify APK metadata, package name, ABI, permissions and signing certificate (alpha8 debug/release verified; signed prerelease installed in place on the phone)
- [x] Install alpha8 on the connected phone and test end-to-end (signed prerelease installed; app-driven verified-root trial succeeded on fresh boot 5c580985-…, 26.9 s)

**Build evidence:** Actions runs `51418404124` and `51420869153` succeeded.
Hardened-payload APK SHA-256
`e67374c406560be3fcc94ba18b2b6d741da4e1b438069c9be92aa8e0d9d14a02`
installed successfully as version 0.1.0. UI and Shizuku permission were verified on
phone. First app-driven run panicked and rebooted; end-to-end validation remains open.
Immediate-release payload `28d31d7` rebuilt successfully in Actions run
`51437351499` (APK SHA-256 `aed3b872…`). Installing that update while the phone was
locked was rejected by MIUI, so the phone still has the previous installed APK.

**Done when:** a debug APK runs the complete native chain through Shizuku on your exact phone and reports verified root.

---

## Phase 4 — Release polish ✅ Complete

- [x] Improve UI: phase timeline, live logs, failure explanation, reboot button (alpha8 device-verified: dark/light screenshots, six-step verified timeline, retained log, Recovery explanation, confirmed reboot restored stock state)
- [x] Add local run history / last-run result (alpha8 device-verified: four persisted records including verified Root verified! entry; copy/clear controls present)
- [x] Add version and payload hash display
- [x] Dark-first default theme with semantic mint/cyan/amber/red palette
- [x] Verify persistently signed dark release app-driven end-to-end
- [x] Add optional update check without background networking (Settings opens the GitHub releases page in the browser; no INTERNET permission in the app)
- [x] Create stable signing keystore stored in GitHub Actions secrets (persistent PKCS12 signer `6a4a3181…fa0d` verified across alpha2–alpha9)
- [x] Create stable signing keystore stored in GitHub Actions secrets
- [x] Build signed release APK in Actions
- [x] Publish first versioned GitHub prerelease and changelog entry
- [x] Test update installation over previous version

**Release status:** `app-v0.1.0-alpha.1` is published as an experimental prerelease
with versioned APK asset `RootMyPoco-controller-app-v0.1.0-alpha.1.apk`. It uses a
runner-generated debug key; stable release signing and same-signature upgrades
remain open.

**Update:** persistent PKCS12 signing is now verified. Signed prereleases
`app-v0.2.0-alpha.2` (versionCode 3) and `app-v0.2.0-alpha.3` (versionCode 4) share
the same certificate SHA-256 `6a4a3181…fa0d`; alpha3 installed in place over alpha2.
UI history/live phase timeline polish remains open, and signed alpha3 still needs a
successful app-driven trial due native trigger variance.

**Signed alpha4 update:** dark-first UI with visible version/payload label published
as `app-v0.2.0-alpha.4` (versionCode 5). Installed in place over alpha3 and verified
app-driven end-to-end on boot `e2aba99d-…`: UI reported
`Root session verified — reboot to clean up`, clean gid repair and cleanup. This
closes persistent-signing, same-key upgrade and signed-release end-to-end checks;
optional history/reboot-button polish and native trigger reliability statistics remain.

**Important:** a stable release needs one persistent signing key; CI-generated debug keys change every run and prevent normal app updates.

**M3 Bloom alpha5 update (2026-12-26):** signed prerelease `app-v0.3.0-alpha.5` (versionCode 6) was built by Actions run `51914229771` and published with asset `RootMyPoco-controller-app-v0.3.0-alpha.5.apk` (SHA-256 `a4bde035…7144ed8`) using the same persistent signer `6a4a3181…fa0d`. Cloud compile/tests/APK verification passed; phone installation and end-to-end alpha5 validation remain open.

**M3 Bloom alpha6 update (2026-12-26):** added a synchronous pending-run journal and local observed reliability summary. Actions run `51916515760` passed eight JVM tests and verified debug APK SHA-256 `b9254055…49da7f9`. Tag run `51916902486` published persistently signed `app-v0.3.0-alpha.6` (`RootMyPoco-controller-app-v0.3.0-alpha.6.apk`, 40,792,980 bytes, SHA-256 `b78f38c5effeb7135f8287b0b9a861d4b60dc3a9a86c9b0aea90b2cfcd156d72`) with the same signer. Phone validation is still unavailable because the USB ADB interface reports Code 10.

**On-device alpha7/alpha8 validation (2026-12-26):** signed alpha8 installed on the real POCO F4. Alpha6 SHA-256 formatting bug and alpha7 read-only-overlay false positive were caught and fixed. Alpha7 native trial 2 succeeded but was falsely classified; alpha8 accepted native zero-return evidence and its fresh-boot app-driven trial displayed SESSION VERIFIED with direct uid/gid 0, full capabilities, ROOT_APP_OK, five repaired children and clean shutdown in 26.9 s. In-app reboot restored boot `5666cc72-…`, SELinux Enforcing, AVB green/locked. Alpha8 signed asset SHA-256 `59a97dc701c58a545b3264ee441e4d5d26e796749dde4bffcec1d46c68aaa601`. One earlier alpha7 trial failed closed with NATIVE_RC=20 and made no kernel write; reliability is not yet a stable rate.

**Alpha9 completion (2026-12-26):** signed `app-v0.3.0-alpha.9` (versionCode 10, 16 JVM tests, SHA-256 `8d99e0d8…675b4`) installed on the real phone. Verified on-device: bounded read-only root actions as uid 0; real AndroidKeyStore TEE attestation with chain signatures verified, boot Verified and device locked; polling OFF reached app-classified Root verified in 32.7 s after one fail-closed refusal, while ON also reached verified root and also saw a fail-closed refusal; update link opens releases page without app network permission. Final reboot restored boot `7bbf2f1f-…`, Enforcing and AVB green/locked.

**Alpha10 liveness hardening (2026-12-27):** a real alpha9 weak-sample run (`n=879`) confirmed the native reliability gate refuses safely before write but intentionally parks its W worker. Alpha10 adds an always-on durable-trace safety watchdog and 150 s hard timeout that terminate only the parked attempt and report a clear no-write explanation. Debug run `51997241943` passed 17 tests; signed run `51997663846` published alpha10 asset SHA-256 `dbac7d36…9bef0a`; installed on phone. The watchdog later recovered a live weak-sample refusal (`860/879 n=879`) on signed alpha11, as recorded below.

**Alpha11 applied UI (2026-12-27):** implemented the approved evidence-first M3 Bloom design in the real Compose app without changing the five bottom destinations. Home shows scoped badges and returned action evidence; Live adds reading notes, OUR PATH and Copy; Checks rows expand to Observed / How / Scope / Raw; Integrity adds a real local TEE raw record and fourth not-checked Play row; History adds proof chips and own-root scope; Settings reports consistent clear/informational counts; Recovery adds direct evidence. Debug/test run `52017600350` passed **20 JVM tests** and verified debug APK; signed tag run `52018113187` published `app-v0.3.0-alpha.11` (`RootMyPoco-controller-app-v0.3.0-alpha.11.apk`, 40,891,280 bytes, SHA-256 `47169245ad9ece56a8c2c9f6e963062d1f01b68016dd2a2fc2ff4733fc3dda55`, persistent signer `6a4a3181…fa0d`). Phone was not connected: installation and on-device UI observation remain pending. Play Integrity stays `NOT CONFIGURED / NOT CHECKED`; future configured preview is HTML-only.

**Alpha11 on-device round and alpha12 fixes (2026-12-27):** signed alpha11 was downloaded with matching SHA-256 and installed over alpha10 on the POCO F4. Its evidence-first screens rendered and responded on-device, exposing two Integrity defects (`TEE backend: NOT REPORTED` despite verified TEE and truncated grid values) and no in-app route to the verified Recovery report. Alpha12 (`deedfb0`, versionCode 13) derives the TEE backend from hardware/attested fields, wraps grid values to two lines and adds `View recovery report →` to verified Live. Debug/test run `52023647861` passed **20 JVM tests**; signed run `52023998931` published `app-v0.3.0-alpha.12` (`RootMyPoco-controller-app-v0.3.0-alpha.12.apk`, 40,891,284 bytes, SHA-256 `886fa3c749be71ff5b6c68b6a511136354ff447de82354465fcd7b663e9ba09e`, persistent signer `6a4a3181…fa0d`). Installed alpha12 displayed `TEE backend TEE`, full `TEE · VERIFIED · LOCKED=TRUE` and `SIGNATURES OK · 4 CERTS`, a raw local record with four signatures and `play_integrity: NOT_CONFIGURED`, four `NOT CHECKED` Play rows, `5 clear · 0 flagged · 2 informational` on Checks, running bridge and `5/7 CLEAR` on Settings. History still shows earlier verified traces; proof chips are featured-only and await a new verified run. Native payload unchanged.

**Alpha11 native reliability findings (2026-12-27):** three fresh-boot trials did not produce verified root. Trial 1 on boot `e706d41e-…` produced weak `w-stack-votes=860/879 n=879`; the native gate refused before write and the controller watchdog terminated the parked worker live while app/Shizuku survived, SELinux stayed Enforcing and Recovery showed the no-write explanation. Trial 2 on boot `d0a0ef99-…` returned unexplained `NATIVE_RC=137` with trace stopping after `leak-start`. Trial 3 on boot `e5a9e3cf-…` measured strong `3573/3586 n=3586`, reached `stage1-ready`, `stage2-requeue2`, `t2-gone`, `pre-trigger`, then processes vanished and the phone rebooted to `d789ec99-…` (boot_count 862, Enforcing/green/locked/verity enforcing). No clean shutdown or root was observed; the third is consistent with a kernel panic at trigger. Afterward battery was 32–33% with flaky USB, so **no alpha12 native attempt was made**. Alpha12 verified-only states (returned Home actions, verified Live/Recovery route, featured proof chips) remain unobserved on-device until a fresh, sufficiently charged run succeeds. Alpha9 remains the latest verified-root/attestation evidence.

---

**v0.4.0 Material 3 & M3 Expressive Complete Redesign (2026-12-27):** merged PR #1 (`feat/material-3-redesign` → `main`) and published persistently signed `v0.4.0-alpha.1` (SHA-256 `74be0941…e5cc`), `v0.4.0-alpha.2` (SHA-256 `05189ea9…518b`), and `v0.4.0-alpha.3` (versionCode 16, 26 JVM tests). Replaced the 7-screen M3 Bloom shell with 4 canonical adaptive destinations (**Session**, **Diagnostics**, **History**, **Settings**), single edge-to-edge `Scaffold` (`NavigationBar` / collapsed `NavigationRail` / expanded collapsible `NavigationRail`), Material You Dynamic Color, auto-focused global TopAppBar search, canonical `ExtendedFAB`, `SnackbarHost`, collapsible optional root-child diagnostics, and modal `RecoveryReportSheet`. Adopted **SPIC** & **Play Integrity API Checker** icon-first verdict rows, `Raw JSON result` modal dialog, and local HTTPS verification server configuration (offline APK retains zero `INTERNET` permission; `PASS` is never fabricated). Verified in the cloud via Blood Browser + Headless Chromium (`.github/workflows/m3-redesign-qa.yml`) and installed in place on the POCO F4 (preserving all 8 local run records). An app-driven `v0.4.0-alpha.2` trial on boot `f6ee366a-…` validated the full controller pipeline end-to-end through the known read-only leak refusal `perf mmap errno=12` (`NATIVE_RC=20`, zero writes, `SELinux=Enforcing`, auto-opened `RecoveryReportSheet`). Alpha9 remains the latest end-to-end verified-root session on-device.

## Phase 5 — Live logs, integrity checks, and design refresh ✅ Complete (offline scope; optional server backend intentionally not configured)

### 5.1 Live root logs in the app

- [x] Stream durable native markers into the UI while `auto` is running (alpha8 device-verified: verified timeline reflected live native markers and final evidence)
- [x] Show phase timeline: preflight → leak → stage 1 → stage 3 → repair → ready (six-step Compose timeline in alpha6)
- [x] Keep full run log available after completion or failure (live terminal plus local history)
- [x] Measure low-frequency Shizuku polling effect in an A/B phone trial (alpha9 toggle: ON verified root in alpha8/alpha7-native; OFF verified root in alpha9 32.7 s; fail-closed `perf mmap errno=12` occurred in both modes, so no polling-caused reduction was observed. Sample is small and not a statistical guarantee.)

### 5.2 Independent root/tamper checker

- [x] Offline shell identity and SELinux enforce checks (alpha8 on-device snapshot showed uid=2000 shell context and SELinux Enforcing; not claimed as root)
- [x] `su` paths, common root-manager properties/artifacts, mounts and verified-boot signals (alpha8 device-verified 5/7 clear + 2 informational, zero warnings after read-only overlay fix)
- [x] Clearly distinguish persistent root artifacts from our temporary memory-only session
- [x] No network permission needed for offline checks (verified APK has no INTERNET permission)
- [x] Cite RootBeer/FOSS Root Checker/native detector references and respect licenses (research record in docs/INTEGRITY-CHECKER-RESEARCH.md; no third-party detector code copied)

### 5.3 Play Integrity and hardware attestation

- [x] Offline hardware key attestation summary (alpha9 AndroidKeyStore probe parsed TEE attestation extension, verified chain signatures/challenge and reported `TEE · chain signatures verified · boot Verified · device locked=true` on the real phone; shell properties are still shown separately)
- [x] Optional server-assisted Play Integrity client evaluated and intentionally omitted for this offline release (no backend or credentials exist; app truthfully displays `NOT CONFIGURED / server required / NOT CHECKED`)
- [x] Keep Google service-account credentials only on backend, never in APK (alpha9 has no backend client and no INTERNET permission; no service-account credential is embedded)
- [x] Display `Not configured / server required` and `NOT CHECKED` until Play Console/Cloud setup exists
- [x] Report only actual server-returned BASIC/DEVICE/STRONG verdicts (alpha6 shows no verdict at all without a backend)

### 5.4 Visual redesign

- [x] Produce multiple dark-theme design proposals for user review
- [x] Expand all three concepts into a complete annotated seven-screen book in a single PDF
- [x] Redesign beyond colour: three distinct layout/type/spacing systems as interactive HTML with tabs and compare mode
- [x] Prepare Penpot-guided design tokens and verify all 21 screens on a remote GitHub Actions runner
- [x] Add six more research-led systems (M3 Expressive, Liquid Glass, Fluent 2, Glyph Matrix, Neo-brutalist Brick Pop, Soft Clay): nine directions total
- [x] User selected a custom mix: Soft Clay Home/History, Liquid Glass Live/Recovery, M3 Bloom Checks/Integrity/Settings
- [x] Produce and deploy standardized Final Edition of the selected mix (unified type, spacing, navigation and icon set)
- [x] Add Final Themes as appearance-only Liquid Glass, M3 Bloom and Soft Clay skins in dark and light over the frozen Final Edition layout; prove geometry, typography and text equality in remote QA
- [x] Implement chosen design without regressing verified root flow (alpha8 M3 Bloom dark/light rendered on-device and app-driven verified root + reboot-to-stock validated)
- [x] Validate persistently signed prerelease on phone (alpha8 asset SHA-256 `59a97dc7…aaa601` installed in place and completed verified-root trial; signer `6a4a3181…fa0d`)

Design proposals and research: `docs/APP-DESIGN-PROPOSALS.md` and
`docs/INTEGRITY-CHECKER-RESEARCH.md`. Current interactive review:
`docs/designs/html/index.html` with Penpot-importable tokens in
`docs/designs/html/penpot-tokens.json`. The earlier raster
`docs/designs/RootMyPoco-Full-App-Design-Proposals.pdf` is superseded history.

---

## Phase 6 — KernelSU / SukiSU late-load ✅ Complete (2026-12-29)

### 6.1 Module, load, userspace, manager, UAPI, app integration

- [x] Build or verify a munch-ABI-matching kernel module — `kernelsu/kernelsu.ko` (vermagic `4.19.157-perf-g1f9b135a6fcc`, sha256 `089703603068a550d825acf525979fbc229838ff93fab2673c31669d7ba3fc56`, 238 992 B, stock `module_layout` CRC `0xcceeb794`); loaded on device 2026-12-28 (trial-11) and 2026-12-29 (trial-12 boot `514719bc`, trial-13 boot `1b36d3aa`)
- [x] Validate module loading from the verified root session — native mode 52 `sukisu <ko> <setup.sh> [apk]`: trial-11 boot `43a2bea1`; trial-12/13 `init_module ret=0 eno=0`, `kernelsu 126976 0 - Live` in `/proc/modules`, dispatcher at slot 42, syscall hooks nr=147/221/281/79/48 + `sys_enter` tracepoint, `reboot kprobe failed: -38` → `registered syscall hook for nr=142` → `reboot syscall hook registered (no kprobes fallback)`, manager crowned (`Crowning manager: uid=10083`)
- [x] Wire the KernelSU late-load action into the app — opt-in `KernelSU late-load` root action (id `ksu`): stages `kernelsu.ko`, `ksu_setup.sh`, official `ksud` and the production-signed KernelSU manager APK (fetched from the pinned v3.3.2 release, SHA-256 + v2 signer certificate validated in `KsuArtifacts.kt`) via Shizuku, then runs native mode 52 `sukisu <ko> <setup.sh> <apk>` inside the root session (alpha.14 → alpha.18)
- [x] Provide the uid-0 setup script (`/data/local/tmp/ksu_setup.sh`) — runs `ksud --version`, `ksud debug get-sign`, `ksud debug info`, `ksud debug version`, `ksud debug mark get 1`, `/proc/modules` and dmesg as uid 0
- [x] Stage the manager APK (KernelSU / ReSukiSU) with production signature validation — `KsuArtifacts.verifyApkV2Signer` checks the v2 signer certificate (`0x33b`, sha256 `c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6`) exactly like the module's `check_v2_signature`; the module re-validates on crowning (`sha256: c371061b…, expected: c371061b…`, `is_manager: 1`)
- [x] Validate `ksud` userspace packaging — official KernelSU v3.3.2 `ksud-aarch64-linux-android` (sha256 `6f8bea8e…`) staged at `/data/local/tmp/ksud`; `ksud 3.3.2 (uapi: 7)` runs on munch 4.19
- [x] Verify late-load through the KernelSU UAPI (`ksud debug info`) and `/proc/modules` fallback — `version: 32776`, `flags: 0x5`, `uapi_version: 7`, `features: 0x7`, `lkm: true`, `bundled: false`, `late_load: true`, `runtime_mode: late-load`; `ksud debug version` → `Kernel Version: 32776`; `debug mark get 1` → marked; `/proc/modules` shows `kernelsu … Live`
- [x] Review SELinux-policy and stub limitations — see the 4.19 limitations review in `kernelsu/README.md`: no `u:r:ksu:s0` domain (`security_secctx_to_secid` -EINVAL), `sepolicy.rule` / `apply_kernelsu_rules` / selinux-hide stubbed, `path_mount` / `path_umount` / `seccomp_filter_release` no-op stubs, no kprobes (reboot hook replaced by the dispatcher `__NR_reboot` hook), seccomp has no `action_cache` (manager fd installed at execve), SELinux stays Permissive until reboot
- [x] Test stability and reboot behavior — module stays live while loaded (manager, ksud and root shells work, system_server healthy); reboot unloads the module (`NO_KSU_MODULE`) and restores Enforcing (verified on every reboot, incl. boot `1b36d3aa`)
- [x] Expose a manager/root-manager integration in the app — alpha.16+ stages the production-signed KernelSU manager APK and passes it to mode 52 (`pm install -r`); manager app shows **Working [Jailbreak mode] Version: 32776-7** (v3.3.2, 32767-7), root shells work (`allow root for: 10083`), `ksud feature check` passes
- [x] App-driven end-to-end late-load success (Run root → mode 52 → module loaded) — **trial-14, alpha.19, boot `27c101a7`**: Run root → `auto` (preflight, leak, seldel stage 1 → Permissive, session stage 2, stage 3 exec, session child uid 0) → `sukisu /data/local/tmp/kernelsu.ko /data/local/tmp/ksu_setup.sh /data/local/tmp/kernelsu-manager.apk` → `insmod-staged` → `r1-skip-already-permissive` → `w-stack-votes=3817/3818` → `r2-verified` → `insmod ret=0 eno=0` → `sukisu-script st=0` → `sukisu-done` → session exit 0; `/proc/modules` `kernelsu 126976 0 - Live`; dmesg `reboot kprobe failed: -38` → `registered syscall hook for nr=142` → `reboot syscall hook registered (no kprobes fallback)`, `Found manager base.apk … is_manager: 1`, `Crowning manager: uid=10083`, `allow root for: 10083`; `ksu_setup.out`: `ksud 3.3.2 (uapi: 7)`, `debug get-sign` `0x33b`/`c371061b…`, `debug info` version 32776 / uapi 7 / late_load true / runtime_mode late-load; manager UI **Working [Jailbreak mode] Version: 32776-7** with no warning. Anchor gate accepted on agreement 2/2 (3.38× marginal → 3.30×) with the alpha.19 re-sampling fix. Evidence: `trials\poco-f4\run-phase6\trial-14-app-driven\`

---

## Phase 7 — Reliability hardening ⏸ In progress — alpha.20 payload (`e44e0cb4…`) built and installed; device verification pending (paused 2026-12-29, continue later)

### 7.1 Stage-1 panic guard and sample geometry

- [ ] Investigate the alpha.7 stage-1 panic (trial 4, boot `082d842c`, `w-stack-votes=8168/8192 n=8192`) and add a fail-closed guard for abnormal sample geometry — trial log `trials/poco-f4/run-12/trial-02/` shows the perf ring sample cap hit (n == NS = 8192); guard `w-stack-capped-fail-closed` added in alpha.20 payload `e44e0cb4…`; **device verification pending**
- [ ] Record the anchor decision numbers (`best/second/samples/agree`) in the durable `gl12.log`, not only stdout — `anchor-sample best=… second=… n=…` marks before the gate, `anchor-accepted` / `anchor-refused` marks after it (code in alpha.20 payload `e44e0cb4…`; **device verification pending**)
- [ ] Restore SELinux Enforcing at the end of a session (currently Permissive until reboot) — `enforce-restored` / `enforce-restore-skipped-ksu` marks (code in alpha.20 payload `e44e0cb4…`; **device verification pending**; skipped when the KernelSU module is loaded because it keeps Permissive by design on 4.19)
- [ ] Re-run fresh-boot trials with the 3-minute settle + manual-unlock protocol and require zero panics over a larger sample

### 7.2 Anchor gate reliability

- [x] A sub-3× sample is re-sampled read-only instead of aborting the gate (alpha.19, payload `cad325df…`; trial-14 accepted on agreement 2/2)
- [ ] Reduce the stage-1 `pre-trigger` panic rate in the app-driven flow (anchor ratios hover 2.9–3.4×; the app-driven path runs 4 stages vs 2 in adb mode)

---

---

## Phase 8 — UX / operations polish

### 8.1 Run trace, cleanup and guidance

- [ ] Export/share the run trace and raw output
- [ ] Soft reboot action after a session
- [ ] Unroot / cleanup flow and a clear "root is lost on reboot" notice
- [ ] Re-grant Shizuku guidance after app reinstall (uninstall clears the Shizuku grant)
- [x] Optional GitHub history sync (alpha.9): Settings card with auto-upload switch, repo/path and fine-grained token; uploads the archive to `history/device-history.json` after each run
- [x] In-app long screenshot (alpha.10): top-bar camera action records the full scroll content of each screen via Compose `GraphicsLayer` and saves a PNG to `Pictures/RootMyPoco/`
- [ ] HyperOS system "Scroll" (long) screenshot button is greyed out in the app: Xiaomi's long-screenshot implementation does not recognise Jetpack Compose scroll containers (open Mihon issue #676; Compose's official ScrollCapture support since 1.7 is ignored). Needs an Antigravity fix / workaround beyond the in-app long screenshot

---

---

## Optional — Broader compatibility (not needed for this phone at its current build)

**Scope:** the POCO F4 at HyperOS `V816.0.12.0.ULMMIXM` / kernel `4.19.157-perf-g1f9b135a6fcc` is fully covered by Phases 1–7. This is **optional and not part of the phone phases**: it only applies if (a) this phone receives a **new firmware/kernel update** that changes the kernel hash (new offsets/geometry must be derived from that build's `boot.img`), or (b) support is extended to **another device** (e.g. alioth/thyme — never copy their offsets). If the phone stays on this build, this section stays unstarted.

### Per-build kernel analysis

- [ ] Only for exact new firmware/kernel hashes
- [ ] Per-build `boot.img` analysis: kernel identity, symbols, DWARF struct layouts, slide geometry, and `remove_waiter()` patch-state detection (refuse patched builds)
- [ ] Derive offsets and runtime geometry independently per build
- [ ] Never copy alioth/thyme offsets

### Payload catalog and delivery

- [ ] Payload catalog with auto-match by model + three-part kernel version, plus manual advanced selection with warnings (Root My Galaxy model)
- [ ] Feed delivery pinned to an immutable commit with per-artifact SHA-256 and manifest signatures (stronger than the Galaxy schema v3, which carries neither)
- [ ] Per-device porting record with validation evidence (`docs/PORTING.md` style)

---

---

## Out of scope ❌

- [ ] Permanent root
- [ ] Bootloader unlock
- [ ] Flashing or modifying partitions
- [ ] Bypassing device ownership/security protections
- [ ] Reusing other devices’ binaries or third-party password-protected archives

---

---

## Recommended order right now

1. **Phase 7 — Reliability hardening** (paused — resume later): verify the alpha.20 payload changes on a fresh boot (capped-sample guard, durable anchor marks, Enforcing restore), then re-run fresh-boot trials for zero panics
2. **Phase 8 — UX / operations polish**: trace export, soft reboot, unroot/cleanup, Shizuku re-grant guidance
3. **Optional — Broader compatibility**: only if a new firmware build on this phone or another device needs support
