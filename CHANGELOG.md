# Changelog

All notable project milestones, newest first. Dates are in the project's local
development timeline. This project does not yet publish numbered releases.

## [kernelsu.ko rebuild] - 2026-12-28

### Build

- **Rebuilt `kernelsu/kernelsu.ko` against a KEEP_KALLSYMS kernel tree** (`tools/build_kernel.sh` `KEEP_KALLSYMS=1` + new `.github/workflows/build-ksu-module.yml`, KernelSU pinned to `dc48a9d7b929`). The previous module failed to load with `kernelsu: disagrees about version of symbol module_layout` because the symbol-recovery build disabled `CONFIG_KALLSYMS*` (which changes `struct module` layout and its genksyms CRC).
- Added `tools/ksu_419_compat.py` (idempotent 4.19 guards for `file_wrapper.c` iopoll/remap_file_range/security_inode_init_security_anon, `pkg_observer.c` `handle_event` unsigned-char signature, `app_profile.c` `seccomp.filter_count`, `selinux/inode.c` `selinux_inode()` inline).
- New module: 223 552 bytes, sha256 `e901ae2e84b4c4c762c130a3bdd3461e440e3867c722aff851b347743c1c1b0c`, `module_layout` CRC `0xa1dce978` (was `0x9b2117c2`). Device load test pending.
## [0.4.0-alpha.12] - 2026-12-28

### Fixed

- **`run_stage()` fake-lock reuse across stages (`ghostlock/munch_stamp/gl12_munch.c`):** alpha.11's fast-release ordering did not stop the mode 52 r2 panic — the real cause was that `run_stage()` always used `g_task + TASK_PI_WAITERS` as the fake lock, which stage 1's chainwalk dirties. The working session path uses `MUNCH_FAKE_LOCK2_OFF` (0x940) for the credential stage. `run_stage()` now alternates per call: stage 1 `TASK_PI_WAITERS`, stage 2 `MUNCH_FAKE_LOCK2_OFF`, mirroring seldel → session in `main()`.
## [0.4.0-alpha.11] - 2026-12-28

### Fixed

- **Mode 52 (`sukisu`) / `run_stage()` fast-release trigger ordering (`ghostlock/munch_stamp/gl12_munch.c`):** Phase 6 KernelSU late-load validation panicked twice at the r2 `pre-trigger` stage. `run_stage()` (used by modes 28–31, 51, 52) still used the old ordering — stamp → setpriority → `mark(pre-trigger)` → `ms(30)` → release H_B — which widens the interrupt window on W. It now uses the same fast-release ordering as the working session/seldel path in `main()`: raise H_B priority before the stamp, verify `g_stamp_ret == -99`, and release H_B immediately after W reports the stamp with no syscall in between. The probe-52 flow is unchanged otherwise.
## [0.4.0-alpha.10] - 2026-12-28

### Added

- **In-app long screenshot (`ScreenshotSupport.kt`):** the top bar now has a camera action that captures the **full scrollable content** of the current screen (Session / Checks / Hardware & Play / History / Settings) via a Compose `GraphicsLayer` recorded inside each screen's scroll column and saves it as a PNG to `Pictures/RootMyPoco/RootMyPoco-long-<timestamp>.png` through MediaStore (no storage permission needed). Works around HyperOS's long-screenshot button being disabled for Jetpack Compose apps (Xiaomi's implementation does not use Android's ScrollCapture API).
## [0.4.0-alpha.9] - 2026-12-28

### Added

- **Optional GitHub history sync (`GitHubSync`):** Settings now has a `GITHUB HISTORY SYNC` card — auto-upload switch, repository (default `skyzea1/poco-f4-nobl-root`), file path (default `history/device-history.json`) and a fine-grained GitHub token (Contents: read/write). When enabled, the run archive is uploaded to GitHub after every completed run (and via "Sync history to GitHub now") through the GitHub Contents API, so history stays available on GitHub even if the local copy is deleted. Disabled by default; nothing is uploaded without a token.
- **INTERNET permission** is now declared for this optional sync only; the CI workflow asserts it is present and that no other dangerous permissions are requested.

### Changed

- Settings payload grid now shows `Updates: Manual · GitHub releases`, and the footer explains that network access is limited to the opt-in GitHub history sync.
## [0.4.0-alpha.8] - 2026-12-28

### Added

- **Connection type in run history (`ConnectionInfo`, `RunRecord.connection`):** each saved run now records whether the ADB/Shizuku bridge was on `USB`, `Wireless`, `USB + Wireless`, or `Unknown`, detected from `sys.usb.state` / USB gadget state, `service.adb.tcp.port` and `adb_wifi_enabled`. Shown in the History list row, the run detail grid, and global search results.
- **History survives app updates/reinstalls (`RunHistoryStore` mirror):** the run archive is mirrored to shell-owned `/data/local/tmp/rootmypoco-history.json` via Shizuku after every append/clear, and merged back into app-private prefs on the next start once Shizuku is granted. Uninstall/reinstall no longer wipes the archive.

### Tests

- Added `ConnectionInfoTest` (5 cases: USB, wireless debugging, TCP port, both, unknown).
## [0.4.0-alpha.7] - 2026-12-28

### Fixed

- **Anchor acceptance now scales with sample yield and uses cross-sample agreement (`ghostlock/munch_stamp/gl12_munch.c`):** the absolute `best >= 2000` floor was unreachable on boots that yield only ~2.5k samples, so boot `5934dd18` was refused even though three independent samples all returned the same slide `0x2936000000` (1906/631, 1855/597, 1794/533). The wrapper now accepts a single sample at >=5x with `best >= 0.5 * samples`, or at least 2 of 3 samples returning the same candidate with `best >= 0.5 * samples` and `best >= 3 * second`. The hard floor stays at 3x, so the 2.88x panic case is still refused.
## [0.4.0-alpha.6] - 2026-12-28

### Fixed

- **Adaptive KASLR anchor gate (`ghostlock/munch_stamp/gl12_munch.c`):** the fixed 2x floor panicked at 2.88x separation, and the fixed 4x floor then refused a usable 3.1x boot. The gate is now: trust a sample at >=5x, refuse below 3x outright, and for 3x-5x re-sample the leak read-only up to two more times, requiring >=4x before any kernel write. A non-converging re-sample writes the new `w-anchor-resample-disagree` marker and refuses.
- **A fail-closed refusal no longer consumes the boot (`orchestrator_auto`):** `munch-root.bootid` was written before the stage-1 child ran, so a zero-write refusal still marked the boot dirty and forced a reboot. The marker is now committed only after stage 1 returns success (a kernel write happened), recorded as `auto-boot-marker-committed`.
- **Controller explains the new gates (`RootSessionRunner`, `RootLogParser`):** `w-anchor-resample-disagree` is a terminal weak marker, and both anchor markers render a specific recovery message instead of a generic failure.

### Notes

- alpha.5 (4x floor) refused boot `6b2add20` at 3.1x with zero writes and no panic; alpha.4 (2x floor) panicked on boot `326d8085` at 2.88x. Passing boots measured 11.5x (`ad0e5e0e`) and 5.7x (`7c7ed752`).
## [0.4.0-alpha.5] - 2026-12-28

### Fixed

- **KASLR anchor gate fails closed on an ambiguous slide (`ghostlock/munch_stamp/gl12_munch.c`):** the slide was only rejected below 2x separation, so boot `326d8085-3bcc-46ba-8ca4-690a205fb6ad` proceeded with `anchor_hits=3390 / runner_up=1175` (2.88x); the stage-1 fake-lock write then landed on unmapped memory and the kernel panicked. The floor is now **4x** (the passing boots measured 11.5x and 5.7x) and a rejection writes the durable `w-anchor-weak-fail-closed` marker.
- **Controller surfaces the new gate (`RootSessionRunner`):** `w-anchor-weak-fail-closed` is a terminal weak marker, so the watchdog stops the attempt and shows the recovery report instead of waiting out the 150 s timeout.

### Verified on device (fresh-boot trials)

- **Pass** - boots `ad0e5e0e` and `7c7ed752`: `uid=0(root)`, `context=u:r:kernel:s0`, `CapEff=0000003fffffffff`, `ROOT_APP_OK`, 10 root children, clean `session-shutdown`.
- **Panic** - boot `326d8085`: kernel reboot at `pre-trigger`; this is exactly the ambiguous-slide case the gate now refuses.
- Restored a corrupted staged payload (`bce18bc1...`) back to the pinned `6337bc73...` from the alpha.4 release asset before retesting.
## [0.4.0-alpha.4] - 2026-12-27

### Fixed & Improved
- **All 5 Optional Root-Child Diagnostics Enabled by Default & Persisted:** All 5 read-only recording checks (`Kernel identity`, `SELinux context`, `Capability sets`, `Resource limits`, `Mount view`) now default to ON (`5 of 5 selected`) and persist user changes in `SharedPreferences`.
- **Fixed `OfflineCheckParser` False Negative on `2a934e5` Cleanup Traces:** Accepted `auto-stage1-ok` + `generic-cleanup-ok` + `session-shutdown` without requiring an `AUTO_RC=0` line inside `/data/local/tmp/gl12.log` (which the `2a934e5` native binary does not write to the trace file).
- **Fixed Stale-Log Watchdog Race Condition (`RootSessionRunner`):** Captured the pre-run `/data/local/tmp/gl12.log` snapshot before launching and waited one interval so stale `w-stack-weak-fail-closed` markers from an earlier run can never falsely abort a fresh run.
- **Fixed `ShizukuController.capture()` Pipe Deadlock Risk:** Drained `stderr` concurrently on a daemon thread while reading `stdout`.
- **Fixed Auto-Refresh & Dynamic Play Integrity Tile State:** Offline checks now auto-run reliably after Shizuku grant even if an earlier ungranted check occurred, and auto-refresh immediately after a native run finishes. The Session `PLAY INTEGRITY` tile and `Raw JSON` attestation record now reflect saved local verification server settings dynamically, and the `Raw JSON` modal scroll container is height-bounded (`max = 340dp`).
- **Clear `ENOMEM` (`perf mmap errno=12`) Failure Diagnosis:** Added an explicit explanation in `RootLogParser` for `perf mmap errno=12` fail-closed leak refusals.
- **Tests:** Expanded to **28 JVM unit tests** across 8 classes (added `verified2a934e5TraceWithoutAutoRcMarkerIsClear` and `perfMmapEnomemIsExplainedAsFailClosedNoWrite`).

## [0.4.0-alpha.3] - 2026-12-27

### Added
- **Play Integrity Verification Server Configuration:** Added an SPIC-style `Add / Edit verification server` M3 `AlertDialog` inside **Diagnostics → Hardware & Play** allowing users to validate and store their own HTTPS server URL and optional Google Cloud Project Number locally (`rootmypoco.settings.v1`), with Clear/Save controls and `Snackbar` confirmation. The offline release APK continues to declare zero `INTERNET` permission and never fabricates a `PASS`.
- **Collapsible Optional Root-Child Diagnostics:** Made the 5 optional allowlisted root-session checkboxes (`Kernel identity`, `SELinux context`, `Capability sets`, `Resource limits`, `Mount view`) collapsible on **Session** (collapsed by default with a clear `"3 of 5 selected · none required for root verification"` summary) so users know core root verification runs automatically.
- **Auto-Run Diagnostics Clarity:** Clarified that Offline Checks auto-run once Shizuku permission is granted (and Hardware Key Attestation auto-runs on launch), with manual refresh via the Diagnostics top-bar `↻` action.
- **Tests:** Added `PlayIntegrityServerConfig` URL & project-number validation tests in `M3NavigationTest.kt` (**26 JVM unit tests** across 8 test classes).

### On-Device Verification Record (`v0.4.0-alpha.1` & `v0.4.0-alpha.2`)
- Signed `v0.4.0-alpha.1` (`74be0941…e5cc`) and `v0.4.0-alpha.2` (`05189ea9…518b`) installed in place over `alpha12` on POCO F4 (`e4c17935`), preserving all 8 local run records with zero crashes.
- Verified live on-device: Dark & Light edge-to-edge themes, 4-tab M3 `NavigationBar`, auto-focused Global Search navigating directly to `Hardware & Play`, SPIC-style `Raw JSON result` modal + Copy `Snackbar`, expandable offline checks (`5/7 CLEAR`), single-line History reliability metrics, and `RecoveryReportSheet`.
- App-driven `v0.4.0-alpha.2` trial on boot `f6ee366a-…` validated the full controller pipeline through a clean fail-closed read-only leak refusal (`perf mmap errno=12`, `NATIVE_RC=20`, zero kernel writes, `SELinux=Enforcing`), auto-opening `RecoveryReportSheet` and recording Run #1 in History. Verified-only UI states still await a fresh-boot run that reaches `ROOT_APP_OK`.

## [0.4.0-alpha.2] - 2026-12-27

### Changed
- **Complete Material 3 & M3 Expressive Redesign:** Consolidated 7 fragmented screens into 4 canonical adaptive destinations (**Session**, **Diagnostics**, **History**, **Settings**) inside a single edge-to-edge root `Scaffold` (`M3Scaffold.kt`) with adaptive Window Width Classes (`NavigationBar` on Compact `< 600dp`, collapsed `NavigationRail` on Medium `600–839dp`, expanded collapsible `NavigationRail` on Expanded+ `>= 840dp`), full 5-tier `surfaceContainer*` hierarchy, Material You dynamic color (Android 13+), unified TopAppBar global search (`FocusRequester` auto-focus), single canonical `ExtendedFAB`, `SnackbarHost`, and modal `RecoveryReportSheet`.
- **SPIC & Play Integrity API Checker Integrity UI:** Upgraded `Hardware & Play` with icon-first tri-state verdict rows (`MEETS_DEVICE_INTEGRITY`, `MEETS_BASIC_INTEGRITY`, `MEETS_STRONG_INTEGRITY`, `App & account`), SPIC-style 4-section structured readout (`Device Integrity`, `App Integrity`, `Account Details`, `Request Details` — honestly `NOT_CONFIGURED` / `UNEVALUATED` without fabricating PASS), and an SPIC-style `Raw JSON result` modal `AlertDialog` with Copy + Snackbar feedback.
- **History & Mobile Polish:** Fixed single-line `INTERRUPTED*` metric label wrapping on `1080px` portrait displays and preserved all 8 local run records across in-place signed upgrades.
- **Cloud-Only QA:** Removed all 5 legacy `M3Bloom*` files, added 4 `M3NavigationTest` JVM unit tests (24 tests total), updated `.devcontainer/devcontainer.json`, and added responsive web preview + Blood Browser & Headless Chromium parity workflow (`.github/workflows/m3-redesign-qa.yml`).

## 2026-12-27 — Alpha12: on-device UI fixes, alpha11 reliability findings and verified-root boundary

- **On-device defects found in alpha11:** signed alpha11 was installed over alpha10 on the connected POCO F4 and its Compose UI was exercised. Integrity displayed `TEE backend: NOT REPORTED` even though the live AndroidKeyStore attestation was verified `TEE · VERIFIED · LOCKED=TRUE`; long grid values were truncated (`TEE · VERIFIED ·`, `SIGNATURES OK · 4`). The verified-state Recovery report had no reachable route in the app.
- **Alpha12 Integrity fix:** `teeBackend` now derives from `hw.teeType`, then `hw.keystoreHardware`, then the parsed attested level, else `not reported`; the same value feeds the grid and raw record. Grid values use 11 sp/14 sp line height with `maxLines = 2`. With Shizuku running on-device, alpha12 showed `Bootloader LOCKED`, `Verified boot GREEN`, `dm-verity ENFORCING`, `TEE backend TEE`, `Key attestation TEE · VERIFIED · LOCKED=TRUE` and `Attestation chain SIGNATURES OK · 4 CERTS` without truncation. The raw local record showed `available: true`, security/keymaster levels `TEE`, `chain_signatures_valid: true`, `chain_length: 4`, `challenge_bound: true`, `hardware_backed: true`, `boot_state: "Verified"`, `device_locked: true`, `tee_backend: "TEE"` and `play_integrity: "NOT_CONFIGURED"`. Before the bridge is running, shell-only boot signals honestly show `UNKNOWN`/`refresh` while the TEE probe remains independently verified.
- **Alpha12 verified Recovery route:** the verified Live sky card gains `View recovery report →`, setting the screen to `RECOVERY`; the existing verified Recovery content is unchanged. This state is reachable only after a verified root session. **It was not observed live in alpha12 because no alpha12 native trial succeeded**; it is covered by compile/tests only.
- **Other alpha12 on-device UI checks:** Checks rendered `5 clear · 0 flagged · 2 informational` with the real snapshot and seven evidence rows; Settings showed `Running — permission granted`, `TEE · chain signatures verified · boot Verified · device locked=true · VERIFIED`, `5/7 CLEAR`, `7 shell-visible checks · 2 informational`, `NOT CONFIGURED`, and `v0.3.0-alpha.12`. History listed the new interrupted alpha11 attempt and earlier verified entries; selecting a verified earlier run displayed its durable trace with `✓ VERIFIED`. Proof chips and the “Ours — this run only” note are rendered only on the latest featured run when it is verified, so they remain unobserved on-device in alpha12. All four Play rows stayed `NOT CHECKED`.
- **Alpha11 native trial 1 — live watchdog validation:** on fresh Enforcing boot `e706d41e-…`, the reliability gate measured `w-stack-votes=860/879 n=879` and emitted `w-stack-weak-fail-closed` / `w-weak-spin-abort`. The controller watchdog terminated the parked native worker; the app and Shizuku stayed alive, SELinux stayed Enforcing and the boot ID did not change. Recovery displayed the full no-write explanation and `NATIVE_RC=—`. This is the first live phone validation of the alpha10/11 watchdog fix.
- **Alpha11 native trial 2 — unexplained early failure:** on fresh Enforcing boot `d0a0ef99-…`, the native orchestrator returned `NATIVE_RC=137`. The app showed `Not verified`; durable trace stopped after `auto-start`, `auto-preflight-ok`, `leak-start`, while captured stdout showed only the KASLR line (`anchor_hits=3234`, `samples=4735`). No root, no stage completion and no clean shutdown were reported. The cause of the 137 return is not established.
- **Alpha11 native trial 3 — reliability failure:** on fresh Enforcing boot `e5a9e3cf-…`, a strong sample `w-stack-votes=3573/3586 n=3586` advanced through `stage1-ready`, `stage2-requeue2`, `t2-gone`, `pre-trigger`, then the app, native process and Shizuku disappeared and adb reconnected to new boot `d789ec99-…` with uptime reset and Enforcing/green/locked/verity-enforcing restored. The trace ends at `pre-trigger`; this is strongly consistent with a kernel panic/reboot during trigger, not verified root and not a confirmed success. No persistent root was claimed.
- **Battery / alpha12 native boundary:** after the third trial the phone was at 36% and cooled to 32–33% before alpha12 installation. Alpha12's signed APK was installed and read-only UI checks completed, but **no alpha12 native trial was started at 32%**; adb also dropped repeatedly during screenshots. Recharge to roughly 60% and retry on a fresh Enforcing boot. Alpha12 changed only Compose UI code; native payload `2a934e5` and SHA-256 `6337bc73…b37377` are unchanged.
- **Tests and signed prerelease:** commit `deedfb0`; debug/test Actions run `52023647861` succeeded with all **20 JVM tests across seven classes**. Signed tag run `52023998931` succeeded and published `app-v0.3.0-alpha.12`, asset `RootMyPoco-controller-app-v0.3.0-alpha.12.apk`, 40,891,284 bytes, SHA-256 `886fa3c749be71ff5b6c68b6a511136354ff447de82354465fcd7b663e9ba09e`, persistent signer `6a4a3181…fa0d`. Downloaded asset hash matched, `pm install -r` returned Success, and installed version reported `0.3.0-alpha.12`.
- **Upstream research note:** added [`docs/ROOT-MY-GALAXY-PIXEL-NOTES.md`](docs/ROOT-MY-GALAXY-PIXEL-NOTES.md), verifying the supplied Google Search export against GitHub metadata/READMEs. No third-party APK was downloaded, installed or executed, and no external code was adopted.

## 2026-12-27 — Alpha11: approved evidence-first M3 Bloom UI implemented in the Android app

- **Applied in real Compose code, not just HTML:** `v0.3.0-alpha.11` (versionCode 12) implements the approved current-build changes while keeping `BottomDestinations = Home, Live, Checks, History, Settings` unchanged. Integrity and Recovery remain secondary screens.
- **Home:** verified hero gains scoped badges (`VERIFIED THIS RUN`, `MEMORY ONLY`, `uid 0 · full caps`). The verified-state sky card becomes **Root-session actions · returned**, populated by new `RootActionEvidenceParser` from actual allowlisted `[session-cmd]` output captured in the run. Missing blocks show a fallback instead of invented values.
- **Live:** verified state gains **How to read this run**, the Stage 1 **OUR PATH** flag (`TimelineStep.expectedOwnPath`) and terminal Copy/Copied feedback. Timeline and raw terminal remain intact.
- **Checks:** seven tonal rows become clickable evidence accordions showing Observed / How / Scope & limit / Raw + tags. `OfflineCheck` now carries these fields, populated by `OfflineCheckParser` from the real snapshot. Summary label `CHECKS` → `CLEAR`; wording `0 need review` → `0 flagged`; WARN pills read `FLAGGED`; temporary-session evidence is expanded initially.
- **Integrity:** mint card gains an expandable raw local attestation record derived from the actual `KeyAttestationResult` + hardware snapshot, explicitly not a Play response. Peach Play card adds fourth **App & account** row; all rows remain `NOT CHECKED` under `SERVER REQUIRED · NOT CONFIGURED`. The illustrative future configured backend preview remains HTML-only and is not in the APK.
- **History / Settings / Recovery:** verified History runs gain six proof chips and the “Ours — this run only” note; Settings reports actual good count + informational count (`6/7 CLEAR`, `1 informational`); verified Recovery adds the lavender **Direct evidence · this run only** card before existing safety guidance.
- **Tests:** **20 JVM tests across seven classes** passed, including new `RootActionEvidenceParserTest` and expanded `OfflineCheckParserTest` assertions. Debug/test Actions run `52017600350` succeeded and verified debug APK metadata versionCode 12 / `0.3.0-alpha.11`, package/ABI unchanged and no INTERNET permission.
- **Signed prerelease:** tag `app-v0.3.0-alpha.11`, Actions run `52018113187` succeeded and published `RootMyPoco-controller-app-v0.3.0-alpha.11.apk`, 40,891,280 bytes, SHA-256 `47169245ad9ece56a8c2c9f6e963062d1f01b68016dd2a2fc2ff4733fc3dda55`, persistent signer `6a4a3181…fa0d`. Native payload/hash and five-tab navigation unchanged.
- **Not done this round:** phone was not connected. Alpha11 was not installed or UI-observed on-device; no native payload was executed. Cloud compile/tests/signing are verified; on-device rendering and touch observation remain pending. Docs, README, ROADMAP, android README, applied comparison/research docs updated; local checkout synced.

## 2026-12-27 — Current-alpha10 vs new-proposal comparison for every screen

- **Baseline reconstructed:** built [`docs/designs/compare/current.html`](docs/designs/compare/current.html) from alpha10 M3 Bloom source and rendered all seven current screens at the same 430 px width/sample state as the new proposal. Explicitly labelled a source-rendered baseline, not a phone capture.
- **Side-by-side gallery:** [`docs/designs/compare/index.html`](docs/designs/compare/index.html) pairs current/new screenshots for Home, Live, Checks, Integrity, History, Settings and Recovery, with at-a-glance table, height deltas, changed/unchanged notes and the labelled illustrative future Integrity preview. Published at **[skyzea1.github.io/poco-f4-nobl-root/compare/](https://skyzea1.github.io/poco-f4-nobl-root/compare/)**.
- **QA:** cloud run `52015530655` succeeded — [`docs/designs/compare/qa/verify.mjs`](docs/designs/compare/qa/verify.mjs) verified 15 loaded images, natural dimensions, seven pairs, notes/summary, future callout and baseline HTML with five docks and zero errors. Hosted gallery, baseline HTML, seven current PNGs, seven new PNGs and future preview returned HTTP 200. No Android code, APK or phone state changed.

## 2026-12-27 — Final applied Integrity mockup: SPIC + Play Integrity API Checker inside five-tab RootMyPoco

- **Five navigation items unchanged:** Home, Live, Checks, History and Settings stay the five bottom destinations. Integrity remains a secondary screen reached from Home/Settings; no sixth tab was added.
- **Applied Integrity screen upgraded:** [`docs/designs/checkers/index.html`](docs/designs/checkers/index.html) now combines the local TEE card/raw record with **Play Integrity API Checker**-style plain tri-state rows and **SPIC**-style grouped Device Integrity / App Integrity / Account Details / Request Details plus a dark raw-response dialog.
- **Honest default + future preview:** current build remains `SERVER REQUIRED · NOT CONFIGURED` with four neutral `NOT CHECKED` rows. A gallery-only switch labelled **Future backend preview** shows a clearly marked illustrative ✓/× result, grouped details, raw JSON Copy/OK; switching back restores NOT CHECKED. No real Google verdict is claimed.
- **QA:** cloud run `52013446537` passed all 10 applied-screen checks — future preview visibility, three pass + one fail badge, groups, raw JSON flags (`illustrative_preview:true`, `live_google_response:false`), Copy/Close and return to current state. Hosted gallery, updated default Integrity preview and new future-backend preview all returned HTTP 200. No Android code, APK or phone state changed.

## 2026-12-27 — Play Store photos retrieved; SPIC, Play Integrity API Checker and Advanced Root Checker rebuilt as HTML

- **All unique photos fetched:** public listings expose 37 carousel slots but 22 unique screenshots — SPIC 4 (12 slots), Play Integrity API Checker 4, Advanced Root Checker 14 (21 slots). Original-resolution PNGs inspected; 540 px reference copies, icons and original URLs stored under [`docs/designs/playstore/references/`](docs/designs/playstore/references/).
- **SPIC HTML:** [`spic.html`](docs/designs/playstore/spic.html) recreates all four photographed tabs (Play Integ., SafetyNet, Settings, About), working theme selection, and dark Raw JSON dialog with Copy/OK.
- **Play Integrity API Checker HTML:** [`pichecker.html`](docs/designs/playstore/pichecker.html) recreates the single photographed dark screen in all four verdict states; CHECK cycles unknown → all pass → strong fails → device only.
- **Advanced Root Checker HTML:** [`anu.html`](docs/designs/playstore/anu.html) recreates the five-tab mobile design — Root Check ready/live scanning/Not rooted result, Build Info + Manufacturer dialog, light searchable Why Root? FAQ, Settings Night Mode + Mountain Meadow/Bam Red accents. About is explicitly marked inferred because no About-tab photo was published.
- **Gallery + QA:** [`index.html`](docs/designs/playstore/index.html) shows all 22 source photos and all 16 recreation previews. Cloud Chromium QA passed 14 checks. Cloud run `52010417389` passed all 14 recreation checks and published at **[skyzea1.github.io/poco-f4-nobl-root/playstore/](https://skyzea1.github.io/poco-f4-nobl-root/playstore/)**; hub, pages, previews and reference photos verified over HTTPS. HTML design study only; third-party apps are unaffiliated, no APK was decompiled/modified and no phone or RootMyPoco Android code changed.

## 2026-12-27 — Checker ideas applied inside existing M3 Bloom screens (supersedes standalone sketches)

- **Scope correction:** the first checker gallery invented six standalone app concepts. That did not answer “how would this be implemented in my app”. The gallery at [`docs/designs/checkers/`](docs/designs/checkers/) was replaced with one integrated proposal reconstructed from the real alpha10 `M3BloomTheme.kt`, `M3BloomComponents.kt`, `M3BloomScreens.kt` and `M3BloomSecondaryScreens.kt` sources.
- **Every tab shown full-length:** Home, Live, Checks, History and Settings keep the existing five-tab dock and alpha10 titles/components; Integrity and Recovery remain secondary screens with back buttons. The gallery renders complete scroll content, not cropped viewports.
- **Applied changes:** Home/Live/Recovery expose scoped direct evidence and label RootMyPoco’s own temporary root; Checks turns all seven real `OfflineChecks.kt` rows into Observed / How / Scope / Raw accordions; Integrity adds an illustrative raw local attestation record and four honest `NOT CHECKED` Play rows; History adds proof chips and selectable earlier-run traces; Settings keeps existing controls and reports consistent evidence counts.
- **Appearance:** exact dark and light Bloom tokens reproduced; header Dark/Light and Settings `DARK · SYSTEM · LIGHT` recolour all screens. Polling A/B toggle, terminal Copy, Checks accordions and History run selection are interactive in the offline gallery.
- **Scope:** still an illustrative HTML/CSS/JS proposal only. No Android code, APK, phone state or native payload changed.

## 2026-12-27 — Checker design review and superseded standalone sketches (historical)

- **Cloud source/design review:** inspected fresh shallow clones of Advanced Root Checker (`9b2102b`, GPL-3.0), FOSS Root Checker (`48e70db`, MIT), RootBeer (`de7bc7b`, Apache-2.0), SPIC (`9d0a784`, MIT) and Play Integrity API Checker (`ee6316e`, MIT). Findings and implementation proposals are in [`docs/CHECKER-APP-RESEARCH.md`](docs/CHECKER-APP-RESEARCH.md).
- **Six original studies:** Safety Scorecard (teal verdict ring + evidence accordion), Split Proof (centred Bloom emblem + split trace/live actions + terminal), Bloom Scan (coral gauge + resolved checklist + verdict stamp), Evidence Board (graphite/lime signal matrix + docked inspector), Integrity Passport (aubergine/cream layered local-vs-Play record + raw JSON sheet), Field Notes (parchment timestamped dossier + attached trace). No third-party code, screenshots, artwork or branding was copied.
- **Honest sample states:** all views are illustrative, never presented as readings from the user’s phone. Play Integrity stays `NOT CHECKED / NOT CONFIGURED`; RootMyPoco’s own temporary root is labelled as expected and scoped to this run; absence of traces is not called proof of cleanliness.
- **Cloud QA and hosting:** [`docs/designs/checkers/qa/verify.mjs`](docs/designs/checkers/qa/verify.mjs) renders all six at 430 × 880 in headless Chromium, checks for clipping/overflow, and exercises accordions, terminal replay, gauge replay, inspector updates, tabs, raw JSON copy/close and progressive dossier replay. Cloud run `52003524909` passed all nine checker QA checks and published the gallery and six previews at **[skyzea1.github.io/poco-f4-nobl-root/checkers/](https://skyzea1.github.io/poco-f4-nobl-root/checkers/)**.
- **Scope:** design research and static mockups only. No phone was touched, no native payload was run, and no Android APK or runtime behaviour changed in this entry.

## 2026-12-27 — Alpha10: weak-sample parked-worker watchdog

- **Observed on phone:** alpha9 stayed on Live with timer running for over five minutes. Durable trace showed `w-stack-votes=860/879 n=879`, `w-stack-weak-fail-closed`, `w-weak-spin-abort`. Native source confirms the reliability gate refused before any trigger/write and the W thread then parks forever in `for(;;) pause()`. Alpha9's unbounded `process.waitFor()` could not finish a parked run.
- **Recovery:** killed only shell-owned parked PIDs `8452`/`8454`, force-stopped the app. SELinux stayed Enforcing, AVB green, boot ID unchanged `7bbf2f1f-…`; no kernel write. Battery 31%, so no further native attempt.
- **Fix:** alpha10 safety watchdog reads durable trace at 1200 ms with polling ON or 2500 ms with UI polling OFF. On weak markers it kills only `rootmypoco-munch-0.1`, destroys the remote shell, stops the timer and returns a failed result with an explicit no-write explanation. Hard 150 s timeout covers other non-exiting paths. Parser regression test added; **17 JVM tests** total.
- **Cloud artifacts:** debug run `51997241943` success; signed tag run `51997663846` published `app-v0.3.0-alpha.10` asset `RootMyPoco-controller-app-v0.3.0-alpha.10.apk`, 40,842,128 bytes, SHA-256 `dbac7d361cdf76ea36e969c72b6849c84362725262497dc5cd8ae29fcd9bef0a`, persistent signer `6a4a3181…fa0d`. Installed on phone over alpha9. Watchdog is compiled/unit-tested but not yet observed during a live weak-sample device event.

## 2026-12-26 — M3 Bloom controller alpha5, cloud Phases 3–5, and Bloom Seed logo

### Added and implemented

- **Alpha6 crash-safe reliability accounting:** `v0.3.0-alpha.6` (versionCode 7) synchronously journals a pending run before native execution. If the phone panics/reboots or the app is killed, the next process launch records a conservative `Interrupted · panic or reboot suspected` entry and de-duplicates already-completed runs. History shows descriptive local observed counts/rates (recorded, verified %, interrupted) with an explicit suspected-not-confirmed and small-sample warning. Added two JUnit tests for reliability statistics (eight tests total).

- **M3 Bloom Android controller `v0.3.0-alpha.5` (versionCode 6):** dark, light and SYSTEM-following Compose appearance using the selected M3 Bloom tonal palette, rounded expressive typography/shapes and a floating Material dock. Seven screens: Home, Live, Checks, Integrity, History, Settings and Recovery.
- **Streaming native run UI:** stdout/stderr are read incrementally while `RootSessionRunner` polls the durable native marker file at a low 1200 ms frequency. The UI maps markers to a six-step timeline (Preflight → Memory leak → Stage 1 SELinux → Stage 3 credentials → Repair & cleanup → Verified).
- **Strict direct-evidence gate:** root is reported only when clean `uid=0(root) gid=0(root)`, `/proc/self/status` Uid/Gid zeros, `CapEff: 0000003fffffffff`, `ROOT_APP_OK`, `AUTO_RC=0` and `NATIVE_RC=0` are all present. Pure Kotlin parser unit tests cover success, missing evidence, dirty-boot refusal and in-progress logs.
- **Failure explanation and retained trace:** partial stages, nonzero native return, refusal or transport loss never count as root; the live terminal and local run archive keep the captured log.
- **Local run history:** up to eight records with timestamp, elapsed time, version, native return code, explanation and full log; copy trace and confirmed clear. Stored only in app-private SharedPreferences, no network permission.
- **Offline root/tamper checks:** read-only Shizuku snapshot reports shell identity, SELinux mode, common `su`/root-manager paths and properties, system/vendor mount mode, verified-boot signals and completed temporary-session trace evidence. Explicitly distinguishes a memory-only RootMyPoco session from persistent root artifacts.
- **Honest integrity screen:** shows shell-visible bootloader/verified-boot/dm-verity/TEE/StrongBox-advertised hardware signals. It is not a verified X.509 Key Attestation chain. Play Integrity is always `Not configured / server required / NOT CHECKED`; no backend URL, no service-account credential, no fabricated PASS.
- **Reboot shortcut:** confirmed `reboot` request through Shizuku when permitted; manual reboot remains available.
- **Bloom Seed app logo:** four pastel tonal petals around a dark plum verification seed with white check and lemon accent. Added SVG/PNG square mark and Poppins wordmark under `docs/designs/logo/`, plus Android adaptive launcher foreground/round icons wired in the manifest.

### On-device validation and fixes (26 December 2026)

- **Alpha6 installed on phone:** signed update over alpha4 succeeded. M3 Bloom dark/light rendered correctly; Settings showed Shizuku permission granted, seven offline checks and Play Integrity `NOT CONFIGURED`. Device trial caught a controller bug: it hex-dumped raw payload bytes instead of computing SHA-256, so it correctly refused before any native execution but displayed a huge mismatch.
- **Alpha7 fixes:** real SHA-256 with known-vector regression test; read-only `/product/overlay` no longer falsely flagged; Home then reported 5/7 clear with two informational checks. First alpha7 native trial on fresh boot `c153f68f-…` passed preflight and KASLR leak but current-task leak hit `perf mmap errno=12`; orchestrator failed closed with `NATIVE_RC=20`, SELinux stayed Enforcing, no panic/reboot. Second alpha7 trial on clean reboot completed the native chain successfully but alpha7 falsely marked it unverified because it required a textual `AUTO_RC=0` marker the binary does not emit.
- **Alpha8 correction:** `NATIVE_RC=0` is accepted as direct zero-return evidence; regression test added (11 JVM tests total). On fresh Enforcing boot `5c580985-…`, signed alpha8 completed an app-driven trial in **26.9 s** and displayed **SESSION VERIFIED / Root verified**, six-phase timeline complete. Direct evidence: `uid=0(root) gid=0(root) groups=0(root)`, `Uid: 0 0 0 0`, `Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`, `ROOT_APP_OK`, five `session-child-repair rg=0 ge=0 ru=0 ue=0` children, `session-eof`, `session-shutdown`, `NATIVE_RC=0`. History persisted the verified record and displayed observed 4 recorded / 25% verified / 0 interrupted (three earlier records were controller false-negatives/refusals, not native successes).
- **In-app reboot shortcut verified:** confirmed alpha8 Reboot action requested reboot through Shizuku. Phone returned on boot `5666cc72-…`, `boot_count=856`, SELinux Enforcing, verified boot green, vbmeta locked, flash locked, dm-verity enforcing. Temporary root was cleared as designed.
- **Alpha8 cloud artifacts:** debug/test run `51925735793` success (11 JVM tests, APK verification). Signed tag run `51926063853` success; `app-v0.3.0-alpha.8` published with `RootMyPoco-controller-app-v0.3.0-alpha.8.apk`, 40,792,980 bytes, SHA-256 `59a97dc701c58a545b3264ee441e4d5d26e796749dde4bffcec1d46c68aaa601`, persistent signer `6a4a3181…fa0d`.

### Alpha9 — remaining Phase 3–5 capabilities (26 December 2026)

- **Bounded root-session actions:** alpha9 adds five allowlisted read-only actions selectable on Home: kernel identity, SELinux context, capability sets, resource limits and mount view. Only allowlisted ids/commands are accepted; no arbitrary root text or persistent shell is exposed. Device-verified as uid 0: `uname -a` exact munch kernel, `/proc/self/attr/current` = `u:r:kernel:s0`, `CapPrm/CapEff/CapBnd` = `0000003fffffffff`.
- **Polling A/B control:** persisted Settings toggle for 1200 ms live log polling. ON verified root in alpha8 (26.9 s) and native alpha7 trial 2; OFF verified root in alpha9 trial 5 (32.7 s). Fail-closed `NATIVE_RC=20` with `perf mmap errno=12` occurred with polling ON (alpha7 trial 1) and OFF (alpha9 trial 4), with no write in either case. No polling-caused reliability reduction was observed; small sample is not a statistical guarantee.
- **Live hardware Key Attestation:** AndroidKeyStore EC probe with random challenge, pure DER parser for attestation security level and RootOfTrust, certificate-chain signature/validity checks and challenge comparison. On-device Settings showed **TEE · chain signatures verified · boot Verified · device locked=true · VERIFIED**. Synthetic TEE and software-only DER parser tests added.
- **Optional update check:** Settings button opens the GitHub releases page in the browser; no INTERNET permission or background download in RootMyPoco.
- **Cloud artifacts:** debug/test run `51928991472` success with **16 JVM tests** across six classes. Signed tag run `51929296779` published `app-v0.3.0-alpha.9` with `RootMyPoco-controller-app-v0.3.0-alpha.9.apk`, 40,825,748 bytes, SHA-256 `8d99e0d8c1956227518ad953caa22b78124afab863c8622727b2aebcc48675b4`, persistent signer `6a4a3181…fa0d`.
- **Final phone state:** after verified alpha9 trial, reboot restored boot `7bbf2f1f-…`, `boot_count=858`, SELinux Enforcing, verified boot green, vbmeta/flash locked, dm-verity enforcing. History showed six local records, 33% verified, 0 interrupted; earlier records include controller false-negatives/refusals and are not a stable rate.

### Verified in the cloud

- **Alpha6 debug/test run `51916515760` — success:** eight JVM tests passed; debug APK SHA-256 `b9254055a6eadc73acf00a38a9e1182c33161bde12fb2ca36ffaafe3c49da7f9`, versionCode 7 / versionName `0.3.0-alpha.6`, same verified package/SDK/ABIs and no INTERNET permission.
- **Alpha6 signed prerelease run `51916902486` — success:** published `app-v0.3.0-alpha.6`, asset `RootMyPoco-controller-app-v0.3.0-alpha.6.apk` (40,792,980 bytes, SHA-256 `b78f38c5effeb7135f8287b0b9a861d4b60dc3a9a86c9b0aea90b2cfcd156d72`), persistent signer `6a4a3181…fa0d` verified, payload hash and metadata checks passed.

- **Android debug/test run `51913807806` — success:** `:app:testDebugUnitTest` passed six JUnit tests; `:app:assembleDebug` succeeded. Debug APK SHA-256 `449d7732cb35f681793c64d2324578c732809453d849d8dc2865ef52771f93b5` (54 MB).
- **Persistently signed prerelease run `51914229771` — success:** tag `app-v0.3.0-alpha.5` published as an experimental GitHub prerelease with `RootMyPoco-controller-app-v0.3.0-alpha.5.apk` (40,776,592 bytes), SHA-256 `a4bde035e5cc364b0cb9b91b71b438a7bda97fced3e403c7e64dcfe5a7144ed8`.
- Both APKs: package `com.rootmypoco.munch`, versionCode `6`, versionName `0.3.0-alpha.5`, minSdk 33, targetSdk 35, native-code includes `arm64-v8a`; payload asset SHA-256 check passed. Permissions are only the app dynamic-receiver permission and Shizuku API permission; **no INTERNET permission**.
- Release `apksigner`: verifies; certificate `CN=RootMyPoco Personal Prerelease` SHA-256 `6a4a318104b8d27f309e747e9ea50dace35f9a40c817defca29d9eb2f59afa0d`, the same persistent prerelease signer as earlier tags.

### Not yet verified — requires the connected phone

- No statistically meaningful native success/panic rate is recorded; trigger reliability remains the main blocker.
- Alpha5 has not been installed or driven end-to-end on-device in this cloud work round. UI rendering, streaming, Shizuku permission flow, reboot shortcut and regression of the verified root flow still need direct phone evidence.
- Polling at 1200 ms is designed to be low-frequency, but its effect on native trigger reliability is not yet measured on the phone.
- General interactive temporary-root actions remain intentionally limited to the native helper's bounded diagnostic list. The optional server-assisted Play Integrity client and verified Key Attestation chain are not implemented.

See [`docs/M3-BLOOM-CONTROLLER.md`](docs/M3-BLOOM-CONTROLLER.md) for the architecture and evidence map.

## 2026-12-24 — Temporary in-memory root verified

### Verified

- Remote-built probe recovered munch KASLR slide and current-task pointer.
- Runtime perf measurement confirmed waiter-to-MCAST-copy distance of `0x78`.
- Moved the fake lock to zero `init_task` fields, fixing trigger panics caused by
  reused VMAP stack memory.
- Confirmed controlled kernel write by changing SELinux from Enforcing to
  Permissive on the same boot.
- Completed a three-stage same-boot chain with distinct fake-lock regions:
  SELinux permissive, `real_cred = init_cred`, then `cred = init_cred`.
- Build `55b95a4` produced a uid-0 root child with full effective capabilities and a
  working root shell child. Both validation children exited with status 0.

### Known limitations

- Root exists only in memory and is lost on reboot.
- The rb-erase collateral store corrupts the supplementary gid; uid-0 operations
  work, but gid-dependent tools may warn.
- KernelSU late-load and a one-tap app are not validated deliverables.

### Documentation

- Added categorized repository documentation and templates.
- Commit `e9b6718` records the verified root evidence.

### Stabilization experiments

- Published the full phased checkbox roadmap (`6c9e2c2`).
- Confirmed collateral corruption lands in `init_cred+8` (gid/suid).
- Tested `setgroups()` and `setresgid()` as repair paths; both panic on the
  corrupted credential state and are now opt-in diagnostics only.
- Added controlled `session` mode: build `8779a99` executed staged shell commands
  as uid 0, reported `Uid: 0 0 0 0` and full effective capabilities, then exited
  cleanly on `exit`/EOF with process status 0 and no leftover process.
- Plain `id` still warns about the corrupted supplementary gid; repair remains open.
- Clean-boot trigger reliability still varies and needs measurement/hardening.
- Added unified `auto` orchestrator (`7868fb4`): one invocation performed preflight,
  all three stages, and automatic handoff to the root session. It returned
  `AUTO_RC=0`, executed root commands, logged all stage markers, and left no process.
  A same-boot second invocation was refused with exit code 13 before any write.
- Added Android Compose + Shizuku controller MVP (`3aa6f8e`) with exact munch kernel
  compatibility, bundled verified payload SHA-256 checks, one-tap diagnostic run,
  warnings, and dark log panel. GitHub Actions build run `51418404124` succeeded and
  uploaded the debug APK. Phone installation is pending because MIUI rejected the
  APK with `INSTALL_FAILED_USER_RESTRICTED`; end-to-end app run is not yet verified.
- Reliability trial 2 of the orchestrator panicked at stage 1 with weak stack
  sampling (`n=1593`). Added a fail-closed minimum-sample gate in `df32dfb` and
  rebundled the hardened payload in the Android app. First hardened clean-boot
  trial succeeded (`AUTO_RC=0`, 43.4 s, final-stage `n=3060`). The app rebuilt
  successfully in Actions run `51420869153`.
- Android app installed successfully after user approval; UI showed exact supported
  build and Shizuku permission was granted. First app-driven one-tap run reached
  stage 1 `pre-trigger` with `n=2802` then panicked/rebooted; app success is not yet
  verified. After reboot Shizuku was no longer running.
- Restarted Shizuku via its USB ADB `libshizuku.so` starter and granted app
  permission. Second app-driven run reached stage 1 success, then panicked at
  stage 2 with strong sampling (`n=3964`). End-to-end app root still not verified.
- Roadmap clarification: 2.1 field mapping and memory-only/reboot restoration are
  verified (2/4 checkboxes); repair and clean gid tool behavior remain open.
- Persistent-change audit recorded AVB state green/locked, verity enforcing, locked
  bootloader, read-only `/` and `/vendor`; only diagnostic `/data/local/tmp` files
  are expected to persist. Reliability rate measurement remains open.
- Further `7445ed0` trial panicked at stage 1 `pre-trigger` despite strong sampling
  (`3921/3926 n=3926`). Recovered boot `74786aa0-…` remained AVB green with the
  same vbmeta digest, uid 2000, SELinux Enforcing.
- Instrumented trigger boundaries and hardened thread handshakes:
  - `g_t2_arm_timer` arms T2's timed wait only after T1 is confirmed queued on M1,
    preventing premature `-110` timeouts under scheduling load.
  - Pre-stamp gate validates `r2 == 1`, `w_ret == 0`, `t2_ret == -110`, then
    stamp result `-99`; mismatch aborts without releasing H_B.
  - Root stages do priority/logging before stamping and release H_B immediately
    after W signals completion, avoiding fsync/printf in the live-stack waiter
    window.
  - Build `28d31d7` completed all stages on clean boot `215dd4b6-…`, `AUTO_RC=0`
    in 43.5 s, final uid/euid 0 and clean session shutdown. Rebundled into the app.
- Saved user DSH skill `clear-systems-question-framing` for clear subsystem-level
  AI questions and fresh ephemeral Codex sessions. Added `docs/AI-REVIEW-LOG.md`
  recording GPT-6.3 Astra, GPT-6.2 Astra, and GPT-6.2 Sol refusals and the useful
  DSH `trigger-review` findings.
- Rebuilt hardened APK installed-update attempt was rejected while the phone was
  locked; the previously installed APK remains active.
- After unlock, uninstalled the old differently-signed debug app and clean-installed
  the `28d31d7` hardened-payload APK; granted Shizuku again. First app-driven run
  reached stage 1 `post-trigger`/`after-write`, then rebooted before stage 1
  completion. Added tag-triggered GitHub prerelease publishing and published the
  first versioned app prerelease.
- Published GitHub prerelease `app-v0.1.0-alpha.1` with versioned asset
  `RootMyPoco-controller-app-v0.1.0-alpha.1.apk` (SHA-256 `f7d8d297…`). Tag-triggered
  Actions run `51440387003` succeeded; workflow now uploads versioned filenames for
  future `app-v*` tags.
- Expanded DSH skill `clear-systems-question-framing` with the Linux/AOSP
  prompt-architect guides: scope boundaries, four-part formula, terminology
  translation, and subsystem anchors.
- Added generic-path `stage_cleanup()` after post-trigger evidence (`73b7b9a`)
  following subagent review. First clean-boot trial panicked at stage 1
  `pre-trigger`; cleanup behavior remains unverified.
- Review identified two major remaining issues: fake locks at
  `init_task+0x900/+0x940` overlap live non-PI task fields; generic teardown must
  reliably clean dangling PI state before exit. These remain open.
- **Gid/suid repair verified (`2a934e5`):** matched fork children call
  `setresgid(0,0,0)` and `setresuid(0,0,0)` successfully. All five session commands
  returned 0; `id` showed uid/gid/groups all 0 and `/proc/self/status` showed all
  Uid/Gid fields 0 with full capabilities. Removed the ineffective detached
  `realcred` child stage. Generic `stage_cleanup()` recorded `cal-ret=-110` and
  `generic-cleanup-ok` for both effective stages. First trial: `AUTO_RC=0`, 30.1 s.
- App version bumped to `0.2.0-alpha.1` (versionCode 2) with clean-gid payload
  SHA-256 `6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377`.
- Published GitHub prerelease `app-v0.2.0-alpha.1` with versioned asset
  `RootMyPoco-controller-app-v0.2.0-alpha.1.apk` (SHA-256 `3b782962…`). Tag workflow
  run `51444561154` succeeded.
- Persistent release signing implemented: one-time remote key generation stored
  encrypted PKCS12/password in Actions secrets and deleted the remote artifact;
  Gradle release signing and tag workflow verified with certificate SHA-256
  `6a4a3181…fa0d`. Published signed `app-v0.2.0-alpha.2` and `app-v0.2.0-alpha.3`.
  Phone in-place update alpha2→alpha3 succeeded with same signer/versionCode 4.
- App-driven alpha1 end-to-end succeeded (`Root session verified`) with clean gids;
  signed alpha3 panicked at stage 1 `pre-trigger` on two clean boots. Reliability
  remains the open native blocker.
- App v0.2.0-alpha.4 dark-first theme: deep charcoal background, mint primary,
  cyan secondary, amber warnings, red errors, distinct dark cards and log panel;
  visible version and payload label. Signed release published and verified
  app-driven end-to-end (`Root session verified`) with clean gid repair/cleanup.
- Added roadmap Phase 5 for live root logs, independent offline root/tamper checks,
  optional hardware Key Attestation and server-assisted Play Integrity verdicts.
- Reviewed cited open-source projects and produced three dark design mockups
  (Aurora Command, Neon Pulse, Obsidian Calm). No app implementation changes were
  made; awaiting user design approval.
- Expanded each concept to a complete seven-screen flow (Home, Live Root, Root &
  Tamper Checks, Integrity & Attestation, Logs & History, Settings & About, and
  Session Interrupted / Recovery). Published all 21 annotated phone screens plus
  cover, information architecture, and decision guide in one 24-page PDF:
  `docs/designs/RootMyPoco-Full-App-Design-Proposals.pdf`. Corrected illustrative
  Play Integrity pass badges to `NOT CONFIGURED` / `NOT CHECKED`. Still mockups
  only; no app implementation changes pending design selection.
- **Superseding redesign:** the three directions reused one composition and were
  rebuilt from scratch as distinct interactive HTML prototypes. Aurora Command is
  a dense monospace instrument console with a vertical command rail; Neon Pulse is
  an oversized condensed neon cockpit with a radial gauge and floating dock;
  Obsidian Calm is an ivory editorial serif direction with airy spacing and a
  chapter menu. Each contains seven working linked screens. Added a self-contained
  review page with A/B/C tabs, a seven-screen rail, keyboard navigation and
  side-by-side Compare all three mode. Guided by Penpot's documented Flex/Grid,
  token-level and prototyping practices; prepared 104 Penpot-importable DTCG-style
  tokens. Final Playwright verification on GitHub Actions run `51727779061`
  passed 21/21 screens, all interactions, mobile smoke checks and zero browser
  errors. No Android app code changed.
- **Nine-direction expansion:** researched Material 3 Expressive, Apple Liquid
  Glass, Microsoft Fluent 2, hardware dot-matrix/glyph design, neobrutalism and
  claymorphism. Added six new seven-screen HTML directions — M3 Bloom, Liquid
  Glass, Fluent Mica, Glyph Matrix, Brick Pop and Soft Clay — alongside the
  existing three. Each has distinct layout, type, spacing, controls and in-app
  navigation; A–I tabs and Compare all nine synchronize the same screen.
  Modular sources are assembled and browser-tested only on GitHub Actions, which
  commits the built self-contained HTML back after QA passes.
- **Custom comparison + GitHub Pages:** Compare now opens a chooser with per-design
  checkboxes; nothing is auto-selected. Users pick two or more directions, apply,
  edit the subset, use presets (Original three / New six / All nine / Clear) or
  exit; picked tabs show checks and hashes encode the subset. Enabled and deployed
  the built review to <https://skyzea1.github.io/poco-f4-nobl-root/> through
  GitHub Actions Pages. Final remote run `51736225308` passed 63/63 screens, all
  interactions, mobile checks and zero browser errors.
- **My Mix per-screen customizer:** added a 7 × 9 checkbox matrix (63 real screen
  variants) allowing any design to supply each of Home, Live Root, Checks,
  Integrity, History, Settings and Recovery. One choice per row is enforced;
  presets include Example mix, All Aurora, Surprise me and Clear. The hybrid
  preview renders the chosen source design per screen and follows in-app or rail
  navigation across the custom assignment. Mixes are editable, exit back to a
  normal direction, and are shareable via `#mix/<7 letters>/<screen>`. Verified on
  remote GitHub Actions run `51738879132`: 63/63 screens, all interactions, mobile
  checks, zero browser errors; deployed to the GitHub Pages site.
- **Bottom navigation update:** moved navigation controls to the bottom for Aurora Command (horizontal command deck), Obsidian Calm (editorial chapter index), Fluent Mica (bottom NavigationView), Glyph Matrix (hardware keys below display) and Brick Pop (bottom folder tray). B, D, E and I already had bottom navigation. Remote GitHub Actions run 51741842207 passed 63/63 screens, all interactions (including bottom-nav geometry), mobile checks and zero browser errors; redeployed to GitHub Pages.
- **My Mix autosaving studio:** converted My Mix to a guided seven-step wizard labeled Mix 1 of 7 through Mix 7 of 7. Each checkbox click now saves that screen's choice immediately to localStorage and the URL hash, updates the live desktop preview beside the builder, and confirms Saved. Save & next advances through all seven screens; Back, progress rail, presets, persistence across reload, finish and exit are verified. Remote GitHub Actions run 51749990728 passed 63/63 screens, all interactions, mobile checks and zero browser errors; redeployed to GitHub Pages.
- **Final Edition — selected mix standardized:** user selected #mix/i,e,d,d,i,d,e/recovery: Soft Clay for Home and History, Liquid Glass for Live Root and Recovery, M3 Bloom for Checks, Integrity and Settings. Added an automatic Final Edition mode with a shared type scale/font stack, 20px horizontal rhythm, 94px bottom clearance, consistent floating bottom navigation geometry and one icon set across D/E/I. Fixed Home tile wrapping/copy, increased History trace legibility, balanced M3 Settings density and made backend status single-line. Standardized previews are deployed under /previews/final-*-app.png. Remote GitHub Actions run 51888911841 passed 63/63 screens, all interactions including all seven Final Edition fit/banner checks, mobile checks and zero browser errors.
- **Final Themes — appearance-only skins over the frozen Final Edition:** corrected the theme implementation so the approved Final Edition is the single layout master. Every mode now renders the same seven Final Edition screens: Home and History use the frozen Soft Clay-origin structure, Live and Recovery the Liquid Glass-origin structure, and Checks, Integrity and Settings the M3 Bloom-origin structure. Liquid Glass, M3 Bloom and Soft Clay each provide dark and light paint-only skins across all seven screens. Direction and appearance change colours, gradients, surfaces, borders, shadows and depth only; DOM, wording, typography, spacing, positions, component sizes, navigation and behaviour remain those of Final Edition. Raw lab prototypes D/E/I are no longer used as the layouts for Final Themes.
- **Final Themes layout verification and restoration:** restored the approved d/e/i HTML/CSS and inal.css exactly to pre-theme commit bfc4f8, removed theme-mode fit overrides, and confirmed every theme stylesheet contains paint properties only. Theme mode always selects panes from FINAL_MIX; Settings always shows the Final Edition D pane and mirrors the chosen appearance. New remote QA freezes Final Edition as a per-element geometry, computed-typography and text baseline, then compares all six modes. GitHub Actions run 51902923605 passed 63/63 original lab screens, every interaction, mobile smoke checks and zero browser errors. Across six modes × seven screens there are zero position, size, typography or content differences from Final Edition. All 42 refreshed previews are hosted under /themes/; implementation 8925fa4, QA adjustment 217004e.
## 2026-12-22 — Research pivot and payload/oracle fix

- Fixed unreachable direct FOPS payload setup and added a boot-ID write oracle
  (`7c3824c`).
- Confirmed the old pselect route had multiple independent blockers.
- Found newer sibling 4.19 stack-stamping ports and pivoted to that architecture.
- Recovered munch symbols from the supplied kernel image and added remote-only
  probe and port build workflows.
- Added local workspace and remote-build policies: GitHub Actions/Codespaces only,
  no WSL or local compilation.

## 2026-08-23 — Direct-write research snapshot

- Added experimental pselect direct-write payload controls and timing experiments.
- Device testing produced controllable kernel panics but no successful write.
- Detailed sampler and geometry research preserved in `docs/` and `ghostlock/`.

## 2026-08-17 — Initial munch port

- Established POCO F4 target profile, firmware carve, offset extraction, and early
  GhostLock source adaptation.
