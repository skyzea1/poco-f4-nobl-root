# RootMyPoco Android controller (MVP)

This directory contains the first Compose + Shizuku controller for the verified
munch native orchestrator. It is a research/debug app, not a public root release.

> **Current source: `v0.4.0-alpha.19` (versionCode 32) — Material 3 & M3 Expressive 4-destination adaptive controller (opt-in KernelSU late-load action: 4.19 reboot-hook supercall fallback, official ksud + production-signed manager APK staging, ksud UAPI check in the setup script).** See [`docs/M3-EXPRESSIVE-REDESIGN.md`](../docs/M3-EXPRESSIVE-REDESIGN.md) for the full architecture and Blood Browser + Chromium QA details. Historical M3 Bloom (`v0.3.0-alpha.5`–`alpha.12`) notes remain below for traceability.

## Material 3 & M3 Expressive v0.4.0-alpha.10 — current controller

- **4 Canonical Destinations:** **Session** (Home + Live + modal Recovery report), **Diagnostics** (Offline Checks + Hardware & Play Integrity), **History**, and **Settings** inside one edge-to-edge adaptive `Scaffold` (`NavigationBar` `< 600dp`, collapsed `NavigationRail` `600–839dp`, expanded collapsible `NavigationRail` `>= 840dp`).
- **Auto-Run Diagnostics & SPIC/PIChecker Integrity:** Hardware Key Attestation (AndroidKeyStore TEE probe) auto-runs on launch; Offline Checks auto-run when Shizuku permission is granted (manual re-run via top-bar `↻`). `Hardware & Play` displays icon-first tri-state verdict rows, an SPIC-style `Raw JSON result` modal dialog with Copy (`Snackbar`), SPIC 4-section Play Integrity readout, and local HTTPS verification server configuration (zero `INTERNET` permission; `PASS` is never fabricated).
- **Collapsible Optional Root-Child Diagnostics:** The 5 allowlisted read-only extras (`Kernel identity`, `SELinux context`, `Capability sets`, `Resource limits`, `Mount view`) sit in a collapsible card (`none required for root verification`); core root proof runs automatically.
- **Wireless Usage:** Works completely standalone on-phone using **Wireless debugging + Shizuku** (no PC/USB required once installed; restart Shizuku after reboot), or remotely via `adb pair` / `adb connect`.
- **Adaptive KASLR anchor gate (alpha.6–alpha.7, reworked alpha.19):** a single sample is trusted at ≥5× with `best ≥ 0.5 × samples`; any other sample (including one below the 3× hard floor, marked `w-anchor-sample-weak`) is re-sampled read-only up to four samples total; ≥2 usable (≥3×) samples returning the same slide are accepted at ≥3×; only `w-anchor-resample-disagree` is a terminal refusal. Refusals write `w-anchor-weak-fail-closed` / `w-anchor-resample-disagree` with zero kernel writes, and the per-boot marker is committed only after a real kernel write so the boot stays retryable.
- **History connection & durability (alpha.8):** every run records the active link (`USB`, `Wireless`, `USB + Wireless`, `Unknown`) detected by `ConnectionInfo` via read-only Shizuku probes; the archive is mirrored to `/data/local/tmp/rootmypoco-history.json` and merged back on the next start once Shizuku is granted, so app updates/reinstalls keep history.
- **Optional GitHub history sync (alpha.9):** Settings → `GITHUB HISTORY SYNC` has an auto-upload switch, repository, file path and a fine-grained GitHub token. When enabled, the run archive is uploaded to `history/device-history.json` after every completed run (and on `Sync history to GitHub now`) so it stays on GitHub even if the local copy is deleted. `INTERNET` is declared for this opt-in sync only.
- **In-app long screenshot (alpha.10):** the top bar camera action captures the full scrollable content of the current screen via a Compose `GraphicsLayer` and saves a PNG to `Pictures/RootMyPoco/RootMyPoco-long-<timestamp>.png` (verified 1080×3647 on Session, 1080×6648 on History). Works around HyperOS disabling its own scroll screenshot for Compose apps.
- **Tests & Verification:** **33 JVM unit tests** across 9 classes (`.github/workflows/build-munch-app.yml`) + automated Blood Browser & Chromium QA (`.github/workflows/m3-redesign-qa.yml`). Signed `v0.4.0-alpha.10` (`versionCode 23`) is the current release; alpha.7 fresh-boot trials: 3 verified root sessions, 2 fail-closed refusals, 1 stage-1 kernel panic.

---

> **Historical note (`v0.3.0-alpha.12`, versionCode 13):** This section describes the current app; the older validation notes below are retained as project history.

## M3 Bloom alpha12 — current controller

- **Evidence-first UI applied in real Compose screens (27 Dec 2026):** Home shows scoped hero badges and an executed root-session evidence card populated from the captured native `[session-cmd]` output; Live adds “How to read this run”, the `OUR PATH` flag on Stage 1 and terminal Copy; Checks rows expand into Observed / How / Scope & limit / Raw with real evidence from `OfflineCheckParser`; Integrity has an expandable raw local attestation record built from the actual `KeyAttestationResult` and hardware snapshot plus a fourth `App & account` `NOT CHECKED` row; History adds direct-evidence proof chips and the “Ours — this run only” scope note; Settings reports `6/7 CLEAR` / informational count consistently; Recovery adds the lavender Direct evidence card for verified runs.
- **Navigation unchanged:** bottom destinations remain exactly Home, Live, Checks, History, Settings. Integrity and Recovery remain secondary screens. No new tab, permission, network call or backend was added.
- **No fabricated Play result:** current build still shows `SERVER REQUIRED · NOT CONFIGURED` with all Play rows `NOT CHECKED`. The configured tri-state/SPIC-style raw-response preview is HTML-only illustration and is not in the APK.
- **Alpha12 fixes from phone observation (27 Dec 2026):** Integrity's `teeBackend` falls back from shell hardware fields to the parsed AndroidKeyStore attestation level, so a verified TEE no longer displays `NOT REPORTED`; grid values wrap up to two lines at 11 sp/14 sp instead of truncating. The verified Live sky card adds **View recovery report →**, opening the existing verified Recovery report. Native payload and navigation are unchanged.
- **Tests:** 20 JVM tests across seven classes, including new `RootActionEvidenceParserTest` and structured evidence assertions in `OfflineCheckParserTest`. Alpha12 cloud verification and signed artifact are recorded below.

- M3 Bloom dark, light and SYSTEM-following Compose appearance, with a new adaptive launcher icon (Bloom Seed) and version/payload label.
- Seven screens: Home, Live, Checks, Integrity, History, Settings, Recovery. Five primary bottom destinations: Home, Live, Checks, History, Settings.
- Native run streams stdout/stderr and low-frequency durable markers (1200 ms) into a live terminal and six-step phase timeline. Root is accepted only with clean uid/gid, full effective capabilities, `ROOT_APP_OK`, `AUTO_RC=0` and `NATIVE_RC=0`.
- Failure explanations come from the actual native trace; partial stages never count as root.
- Last-run result and up to eight full local run records, with trace copy and confirmed clearing.
- Crash-safe pending-run journal: a run is persisted synchronously before native execution. If the app dies with the phone, the next launch records a conservative `Interrupted · panic or reboot suspected` entry. History reports observed recorded/verified/interrupted rates with an explicit small-sample, suspected-not-confirmed warning.
- Read-only offline root/tamper checks through Shizuku: SELinux mode, common `su`/root-manager artifacts and properties, system/vendor mount mode, verified-boot signals and durable temporary-session evidence. No INTERNET permission is requested.
- Integrity is deliberately honest: the local record comes from a fresh AndroidKeyStore key whose TEE attestation extension is parsed and whose certificate-chain signatures and challenge are verified offline. Platform-reported boot properties are shown separately. Play Integrity is always `Not configured / server required / NOT CHECKED`; no backend or credentials exist in this build.
- Reboot shortcut asks for confirmation and uses Shizuku; manual reboot is always available.
- Five bounded read-only root-session actions are selectable before a run (kernel identity, SELinux context, capability sets, resource limits, mount view). Only allowlisted ids/commands are accepted; no arbitrary root shell is exposed. Device-verified on alpha9.
- Live log polling has a persisted ON/OFF toggle for reliability A/B comparison. ON and OFF both reached verified root; fail-closed `perf mmap errno=12` occurred in both modes in this small sample.
- Hardware key attestation generates a short-lived AndroidKeyStore EC key, parses the TEE attestation extension and verifies chain signatures/challenge offline. On-device result: `TEE · chain signatures verified · boot Verified · device locked=true · VERIFIED`.
- Optional `Check for updates on GitHub ↗` opens the releases page in the browser without adding INTERNET permission or background updating.
- **Alpha10/11 liveness hardening:** weak-sample fail-closed native workers park forever by design (`for(;;) pause()`). The controller watchdog reads durable markers even when UI polling is OFF, kills only the staged parked worker, stops the timer, explains the no-write refusal and enforces a hard 150 s timeout. This was observed live on signed alpha11: `w-stack-votes=860/879 n=879` was refused before write, the parked native worker was terminated while the app and Shizuku survived, SELinux stayed Enforcing, and Recovery showed the no-write explanation.

**Alpha12 cloud and on-device verification (27 Dec 2026):** commit `deedfb0`; debug/test run `52023647861` succeeded with all **20 JVM tests** and debug APK metadata versionCode 13 / `0.3.0-alpha.12`. Signed tag run `52023998931` published `app-v0.3.0-alpha.12` with `RootMyPoco-controller-app-v0.3.0-alpha.12.apk` (40,891,284 bytes, SHA-256 `886fa3c749be71ff5b6c68b6a511136354ff447de82354465fcd7b663e9ba09e`, persistent signer `6a4a3181…fa0d`). The downloaded hash matched and `pm install -r` succeeded over alpha11. On-device alpha12 showed `TEE backend TEE`, `TEE · VERIFIED · LOCKED=TRUE`, `SIGNATURES OK · 4 CERTS`, and the raw local record with `security_level: TEE`, `chain_signatures_valid: true`, `chain_length: 4`, `challenge_bound: true`, `hardware_backed: true`, `boot_state: Verified`, `device_locked: true`, `tee_backend: TEE`, `play_integrity: NOT_CONFIGURED`. All four Play rows were `NOT CHECKED`; Checks showed `5 clear · 0 flagged · 2 informational`; Settings showed `Running — permission granted`, `5/7 CLEAR`, `7 shell-visible checks · 2 informational`. With the bridge stopped, shell-only boot fields honestly showed `UNKNOWN`/`refresh` while the TEE probe still independently verified. History listed new alpha11 interrupted attempts and selecting earlier verified runs showed `✓ VERIFIED` durable traces. **Not phone-observed in alpha12:** the verified-only Home returned-action evidence, the new Live → Recovery button/verified Recovery report, and featured History proof chips, because no alpha12 native trial reached verified root. No alpha12 native trial was started at 32% battery.

**Alpha11 cloud verification (27 Dec 2026):** GitHub Actions debug/test run `52017600350` succeeded with all **20 JVM tests** and a verified debug APK (versionCode 12 / versionName `0.3.0-alpha.11`). Signed tag run `52018113187` published `app-v0.3.0-alpha.11` with `RootMyPoco-controller-app-v0.3.0-alpha.11.apk` (40,891,280 bytes, SHA-256 `47169245ad9ece56a8c2c9f6e963062d1f01b68016dd2a2fc2ff4733fc3dda55`, persistent signer `6a4a3181…fa0d`). The phone was not connected in this round: alpha11 is cloud-compiled, tested and signed, but not installed or UI-validated on-device.

**Alpha11 on-device follow-up (27 Dec 2026):** signed alpha11 was later installed over alpha10 and its Home, Checks accordions, Settings, Integrity raw record and History were exercised. This exposed the two Integrity display defects and missing verified Recovery route fixed in alpha12. Alpha11 native trials on three fresh Enforcing boots did not verify root: `n=879` was refused before write and the watchdog recovered live; a second attempt returned unexplained `NATIVE_RC=137` with trace only through `leak-start`; a third strong sample `3573/3586 n=3586` reached `pre-trigger` then lost the app/native/Shizuku processes and the phone rebooted to boot `d789ec99-…`, with Enforcing/green/locked/verity-enforcing restored. The third is strongly consistent with a panic at trigger; it is not a verified root success. No partition or persistent root is claimed.

**On-device validation (26 Dec 2026):** signed alpha8 was installed on the real POCO F4. M3 Bloom dark and light rendered correctly. On fresh Enforcing boot `5c580985-…`, the app-driven trial completed in 26.9 s and displayed `SESSION VERIFIED / Root verified`; direct output showed `uid=0(root) gid=0(root)`, `Uid/Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`, `ROOT_APP_OK`, five repaired children, clean `session-shutdown` and `NATIVE_RC=0`. The confirmed in-app reboot shortcut restored boot `5666cc72-…` with SELinux Enforcing and AVB green/locked. Alpha6's pre-native hash-formatting bug, alpha7's read-only-overlay false positive and alpha7's false-negative exit-evidence parser were all found on-device and fixed with regression tests. Signed alpha9 then validated bounded root actions, polling OFF (verified root in 32.7 s on the second clean boot after one fail-closed refusal), live TEE Key Attestation and the update link. Final reboot restored boot `7bbf2f1f-…`, SELinux Enforcing and AVB green/locked. See [`docs/M3-BLOOM-CONTROLLER.md`](../docs/M3-BLOOM-CONTROLLER.md).

**Cloud verification:** Actions run `51928991472` passed all 16 JVM tests and assembled/verified the alpha9 debug APK (versionCode 10 / versionName `0.3.0-alpha.9`). Tag run `51929296779` published persistently signed prerelease `app-v0.3.0-alpha.9` with `RootMyPoco-controller-app-v0.3.0-alpha.9.apk` (40,825,748 bytes, SHA-256 `8d99e0d8c1956227518ad953caa22b78124afab863c8622727b2aebcc48675b4`), verified with persistent certificate `6a4a3181…fa0d`. The APK keeps the verified package/SDK/ABI gates and no INTERNET permission.

**Remaining limits:** alpha8 and alpha9 produced app-classified verified root successes; earlier trials also failed closed with `NATIVE_RC=20`/`perf mmap errno=12` and made no write. Alpha11 later showed both sides of the reliability problem on-device: the watchdog safely recovered a weak-sample refusal, but another trial returned `NATIVE_RC=137` early and a strong-looking `n=3586` sample rebooted at trigger. These outcomes are small-sample observations, not a stable reliability rate. Alpha12's signed APK and read-only UI are phone-verified; its verified-only states await a successful fresh-boot run at a safe battery level. The optional server-assisted Play Integrity client remains intentionally unconfigured; the app shows `NOT CONFIGURED / NOT CHECKED`. Full technical notes: [`docs/M3-BLOOM-CONTROLLER.md`](../docs/M3-BLOOM-CONTROLLER.md).

## What it does

- Displays model, Android version, and kernel release.
- Enables the run button only for `munch` with kernel
  `4.19.157-perf-g1f9b135a6fcc`.
- Checks whether Shizuku is running and requests its permission.
- Verifies the SHA-256 of the bundled native payload before staging it.
- Streams the payload to `/data/local/tmp/rootmypoco-munch-0.1` through Shizuku
  and checks the on-device SHA-256.
- Runs one command: `rootmypoco-munch-0.1 auto`, feeding a fixed diagnostic command
  list and reading the native trace/root output.
- Reports root only when output contains `NATIVE_RC=0`, `ROOT_APP_OK`, and
  `Uid:\t0\t0\t0\t0`.
- Shows prominent warnings: possible panic/reboot, temporary root, corrupted gid,
  and reboot after use.

## Bundled payload

`app/src/main/assets/munch-stamp` is the clean-gid hardened `auto` orchestrator
build `2a934e5`, SHA-256
`6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377`.
Do not replace it with another device's payload.

## Remote build

The workflow `.github/workflows/build-munch-app.yml` builds on GitHub Actions with
JDK 17, Android SDK 35, and Gradle 8.9. It uploads `munch-controller-debug` as a
workflow artifact. No local Gradle/Android build is required or used.

## Current validation status

- Source and APK build: **verified** in Actions run `51418404124` (success).
- Previous MVP APK SHA-256: `7414b97cf679b444f670024c36d2942464eab204e1a34c65c4dc1ee5599d7585`.
  The APK is rebuilt automatically after bundling the hardened payload.
- Hardened-payload APK rebuilt in Actions run `51420869153` (success), SHA-256:
  `e67374c406560be3fcc94ba18b2b6d741da4e1b438069c9be92aa8e0d9d14a02`.
- Immediate-release hardened payload APK rebuilt in Actions run `51437351499`
  (success), SHA-256:
  `aed3b872c3eba1cb95fbfb09582ec578faa59d5ac5fb0a8dcd436a083050b38e`.
- Attempt to install this rebuilt APK over the earlier one while the phone was on
  the lock screen returned `INSTALL_FAILED_USER_RESTRICTED: Install canceled by
  user`. The installed app therefore remains the previous hardened-payload build
  until the update is approved/unlocked and installed.
- After unlocking, update installation returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE`
  because separate GitHub-hosted debug builds used different debug signing keys.
  The old app was uninstalled, the new APK installed cleanly, and Shizuku permission
  was granted again.
- First app-driven run of the immediate-release `28d31d7` payload on boot
  `45fe0c23-…`: stage 1 reached `post-trigger uid=2000`, recorded `after-write`, then
  the phone rebooted before `auto-stage1-ok`. End-to-end app success remains
  unverified. Shizuku was automatically restarted after reboot.
- Phone installation: **verified**. After the user approved installation, the
  hardened-payload APK installed successfully (`versionName=0.1.0`, arm64-v8a).
- UI on phone: **verified by screenshot and UI hierarchy**. It displayed
  `Supported exact build`, the exact kernel, Shizuku running, and after tapping
  **Grant Shizuku** changed to `Running — permission granted`; the run button enabled.
- First app-driven run: tapped **Run one-tap root test** on clean boot
  `35a65619-…`. Native trace reached `auto-preflight-ok`, stage 1
  `w-stack-votes=2784/2802 n=2802`, `stamp-ret=-99`, `pre-trigger`, then the kernel
  panicked and rebooted. The app's result UI could not be observed because the phone
  rebooted. End-to-end app success is **not yet verified**.
- After that reboot, `shizuku_server` was no longer running. Shizuku must be
  restarted/paird again before another app-driven trial.
- Shizuku was restarted successfully over USB ADB using the command shown by its
  manager:
  `PKG=$(pm path moe.shizuku.privileged.api | sed "s/package://"); LIB=${PKG%/base.apk}/lib/arm64/libshizuku.so; "$LIB"`.
  The server reported `shizuku_starter exit with 0`, and the app was granted
  "Allow all the time" permission.
- Second app-driven run on clean boot `aec697b0-…` reached `auto-stage1-ok`
  (SELinux became Permissive), then stage 2 sampled `n=3964`, stamped with
  `stamp-ret=-99`, and panicked before stage 2 `post-trigger`. Phone rebooted to
  `8f5e839a-…`. End-to-end app success remains unverified; trigger reliability is
  still the blocker.

## Next validation steps

1. Approve USB installation / enable the required Xiaomi developer setting, then
   install the debug APK.
2. Start Shizuku through wireless debugging or ADB and grant RootMyPoco permission.
3. Reboot the phone to a clean Enforcing boot.
4. Launch RootMyPoco, confirm the compatibility card is green, and press
   **Run one-tap root test**.
5. Confirm the app reports `Root session verified` and inspect the shown trace.
6. Reboot after testing.

## GitHub releases

First published prerelease:
[`app-v0.1.0-alpha.1`](https://github.com/skyzea1/poco-f4-nobl-root/releases/tag/app-v0.1.0-alpha.1).
The attached versioned package is
`RootMyPoco-controller-app-v0.1.0-alpha.1.apk` (SHA-256
`f7d8d2970f5f7f027c115b6155b9217699825d8d37db3c03c477e3395a4868e2`).
It is an experimental debug-signed prerelease; native end-to-end reliability is
still under investigation.

Clean-gid prerelease:
[`app-v0.2.0-alpha.1`](https://github.com/skyzea1/poco-f4-nobl-root/releases/tag/app-v0.2.0-alpha.1),
versionCode 2, attached package
`RootMyPoco-controller-app-v0.2.0-alpha.1.apk` (SHA-256
`3b7829624b490ac914e336f0aafb4c6d346c418e967056372467655694d0806b`).
It bundles verified clean-gid payload `2a934e5`; it is still marked prerelease
because repeated app-driven end-to-end trials and persistent release signing remain open.

Persistently signed releases:

- `app-v0.2.0-alpha.2` — versionCode 3; asset
  `RootMyPoco-controller-app-v0.2.0-alpha.2.apk`, SHA-256
  `4d73d30f3ee8c5fc9d6af755c93d55ece14082fd68fcb6de91595a1a8c07fa39`.
- `app-v0.2.0-alpha.3` — versionCode 4; asset
  `RootMyPoco-controller-app-v0.2.0-alpha.3.apk`, SHA-256
  `1254ff1cda684415cf4a3364e9f6c8f72ee7c222557e3a7c267fa81818658cde`.
- `app-v0.2.0-alpha.4` — versionCode 5; dark-first teal/cyan/amber theme with
  version/payload label; asset `RootMyPoco-controller-app-v0.2.0-alpha.4.apk`,
  SHA-256 `81bbc5d36d55a7e5600c6f6f3507688378b21713c3d527f558e026882b7d881e`.
- Both were built by tag-triggered Actions and signed by the persistent key in
  repository secrets. `apksigner` certificate SHA-256:
  `6a4a318104b8d27f309e747e9ea50dace35f9a40c817defca29d9eb2f59afa0d`.
- Phone migration: uninstalled debug-signed alpha1, installed signed alpha2, then
  `adb install -r` alpha3 succeeded in place over alpha2 with the same signer
  (`abc53960`), versionCode 4. Persistent signing/upgrade path is verified.
- App-driven alpha1 (same clean-gid payload) succeeded on boot `1c193bd7-…` and UI
  showed `Root session verified — reboot to clean up`.
- Signed alpha3 app runs on two fresh boots panicked at stage 1 `pre-trigger`
  before `post-trigger`; native trigger reliability remains open.
- Signed dark-themed alpha4 installed in place over alpha3 (same signer, versionCode
  5) and completed an app-driven run on boot `e2aba99d-…`: UI reported
  `Root session verified — reboot to clean up`, both stages logged
  `cal-ret=-110`/`generic-cleanup-ok`, all five children logged repair success,
  and the session shut down cleanly on the same boot.

Pushing a tag matching `app-v*` runs the app workflow and publishes the built APK
as a GitHub prerelease using the versioned filename
`RootMyPoco-controller-<tag>.apk`. Example:

```powershell
git tag -a app-v0.1.0-alpha.1 -m "RootMyPoco controller alpha 1"
git push origin app-v0.1.0-alpha.1
```

Before tagging, update `versionCode` and `versionName` in `app/build.gradle.kts` and
the changelog. Current debug CI builds use runner-generated debug keys, so
main-branch debug builds remain disposable. Tags `app-v*` decode the encrypted
PKCS12 from `MUNCH_KEYSTORE_BASE64`/`MUNCH_KEYSTORE_PASSWORD`, build a signed release
APK, verify it with `apksigner`, and publish it. Same-key tag upgrades are verified;
debug-to-release requires one clean install.