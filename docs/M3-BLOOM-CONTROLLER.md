# RootMyPoco M3 Bloom controller — alpha12

> **Superseded by `v0.4.0` (2026-12-27):** The 7-screen M3 Bloom layout documented below has been redesigned into the 4-destination Material 3 & M3 Expressive controller (`v0.4.0-alpha.3`). See [`M3-EXPRESSIVE-REDESIGN.md`](M3-EXPRESSIVE-REDESIGN.md) for current architecture and verification; historical alpha5–alpha12 notes are preserved below.


**Version:** `0.3.0-alpha.12` (versionCode 13)
**Selected direction:** M3 Bloom, with dark, light and SYSTEM-following appearances.  
**Build policy:** every compile, JUnit run, APK assembly, metadata check and signing check happens on GitHub Actions or the cloud Codespace. No Android/Gradle build runs on the user's PC.

> **Verification boundary.** Alpha12 source compiles, all 20 JVM tests pass, the debug APK assembled/verified and the persistently signed prerelease was built in GitHub Actions. Signed alpha12 was SHA-256 verified and installed on the connected POCO F4. Its read-only Compose screens were observed on-device: Integrity, Checks, Settings and History; the TEE backend/full-value fixes are confirmed. Alpha12's verified-only states (returned Home action evidence, the verified Live → Recovery route and featured History proof chips) were **not** phone-observed because no alpha12 native trial reached verified root. Alpha11 trials on three fresh Enforcing boots produced one safe watchdog-recovered refusal (`n=879`), one unexplained early `NATIVE_RC=137`, and one process loss plus reboot after `pre-trigger` on `n=3586`. No verified root is claimed for alpha11/12. Alpha9 remains the latest end-to-end verified-root evidence for bounded actions, polling and local TEE attestation. Native trigger reliability remains a small-sample observation, not a guarantee. The app never reports root from a partial stage.

## What is implemented

### M3 Bloom appearance

- Dark: deep plum/charcoal canvas, lavender primary, mint/sky/rose/peach tonal containers, bright lavender text on dark surfaces and a rounded dark dock.
- Light: `#FEF7FF` canvas, expressive lavender/pink hero surfaces, pastel mint/sky/lavender/peach tiles, deep plum text and purple primary actions.
- SYSTEM follows Android's appearance. The choice is stored locally in `rootmypoco.settings.v1`.
- Seven Compose screens share one visual system: Home, Live, Checks, Integrity, History, Settings and Recovery. The five primary destinations are Home, Live, Checks, History and Settings; Integrity opens from the hardware tiles/Settings, Recovery opens after an unverified run, from verified Live's **View recovery report →** (alpha12) or from history guidance.
- M3 Bloom styling is applied to real app controls and data, not just static mockup text.

### Phase 3 — controller foundation

- Exact-device gate remains `Build.DEVICE == "munch"` and kernel `4.19.157-perf-g1f9b135a6fcc`.
- Bundled payload is still the verified clean-gid native orchestrator `2a934e5`, SHA-256 `6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377`.
- Before execution the app verifies the bundled asset hash, stages it through Shizuku, and verifies the on-device hash again.
- `RootSessionRunner` reads native stdout/stderr incrementally and polls the durable marker file at a deliberately low 1200 ms interval while the run is active.
- The app accepts root only when direct evidence is present: `uid=0(root) gid=0(root)`, `/proc/self/status` `Uid: 0 0 0 0`, clean `Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`, `ROOT_APP_OK`, `AUTO_RC=0` and `NATIVE_RC=0`.
- Temporary-root actions remain deliberately bounded to the native helper's verified diagnostic command list (`id`, `getenforce`, `/proc/self/status` evidence, `ROOT_APP_OK`). There is no arbitrary root shell exposed by the app.

### Phase 4 — polish

- Phase timeline: Preflight → Memory leak → Stage 1 SELinux → Stage 3 credentials → Repair & cleanup → Verified, with PENDING/ACTIVE/DONE/FAILED state and concise explanations.
- Live terminal card shows streamed native output and durable markers; the full run log remains visible after completion or failure.
- Failure explanations are derived from the actual trace: dirty-boot refusal, early stop/weak-sample or panic risk, Stage 1 without session-ready, incomplete evidence, nonzero native return, or transport/reboot loss. They never convert an incomplete run to success.
- Last-run result and up to eight run records are stored locally with timestamp, duration, version, native return code, explanation and full captured log. History supports selecting earlier runs, copying the trace and clearing local records after confirmation.
- Reboot shortcut requests `reboot` through Shizuku after confirmation; it is disabled without permission. The phone can always be rebooted manually.
- Version and payload hash are shown in the UI. Persistent release signing remains the existing repository-secret workflow.

### Phase 5 — logs, checks, integrity and chosen design

- **5.1 Live logs:** implemented in `RootSessionRunner`, `RootLogParser`, the Live timeline and persistent run history. Alpha9 later compared polling ON/OFF on-device: both reached verified root and both saw a fail-closed refusal in a small sample; alpha11 adds the evidence notes, own-path annotation and terminal Copy.
- **5.2 Offline root/tamper checks:** `OfflineChecksRunner` uses read-only shell commands through Shizuku. `OfflineCheckParser` reports bridge identity, SELinux mode, common `su`/root-manager paths, Magisk/KernelSU/APatch properties, system/vendor/product mount mode, verified-boot properties, and whether the durable RootMyPoco trace shows a completed temporary session. It explicitly distinguishes a memory-only session from persistent root artifacts. No network permission is requested or declared.
- **5.3 Integrity honesty:** alpha9 added a real offline AndroidKeyStore TEE attestation probe; alpha11 displays an inspectable raw local record derived from that actual result plus the shell hardware snapshot. Local TEE evidence is kept separate from Play. Play Integrity remains `Not configured / server required / NOT CHECKED`: no backend, no service-account credential, no Play verdict and no PASS claim. The future configured preview is HTML-only illustration, not APK behaviour.
- **5.4 M3 Bloom:** implemented in Compose as the selected design direction. This supersedes the earlier generic teal/cyan/amber alpha4 appearance in current source. The HTML Final Themes review remains design history; the Android app intentionally implements M3 Bloom only.

## Alpha11 — approved evidence-first UI implemented in Compose

The applied HTML proposal was implemented in the real Android source without changing navigation. `BottomDestinations` is still exactly Home, Live, Checks, History and Settings; Integrity and Recovery remain secondary screens.

### What changed in the app

- **Home:** verified hero gains scoped `VERIFIED THIS RUN`, `MEMORY ONLY` and `uid 0 · full caps` badges. The sky card shown in the verified state becomes **Root-session actions · returned**. Values come from `RootActionEvidenceParser`, which reads only allowlisted `[session-cmd] <command>` blocks in the captured native output. Missing blocks are never invented; a fallback directs the user to Live.
- **Live:** verified state gains a sky **How to read this run** card separating direct proof, expected own-root steps and scope. `TimelineStep.expectedOwnPath` is true only for Stage 1, which shows an **OUR PATH** pill when done. The terminal header gains Copy with a `Copied ✓` state. Raw terminal text remains selectable.
- **Checks:** the seven real offline checks keep their mint summary and tonal colours. Summary label is now `CLEAR` and wording `0 flagged`; WARN rows read `FLAGGED`. Each row is clickable and expands to **Observed · How · Scope & limit · Raw** plus tags. `OfflineCheck` now carries those fields, populated from the actual snapshot by `OfflineCheckParser`; temporary-session evidence is expanded initially.
- **Integrity:** the mint hardware card gains an expandable **Raw attestation record** built from the actual `KeyAttestationResult` and `HardwareSummary` (`available`, security levels, chain length/signature validity, challenge/hardware result, boot state, lock state, bootloader/verity/TEE properties, `play_integrity: NOT_CONFIGURED`). It is derived locally and explicitly not a Play response. The peach Play card adds the fourth **App & account** row; all four remain `NOT CHECKED` and the card stays `SERVER REQUIRED · NOT CONFIGURED`. The future tri-state/SPIC-grouped raw-response preview remains only in HTML.
- **History:** verified featured runs show six proof chips and the “Ours — this run only” note. Earlier-run selection and raw trace behaviour are unchanged.
- **Settings:** offline check row now reports the actual good count and informational count, e.g. `6/7 CLEAR` with `1 informational`, rather than a generic `OFFLINE` pill. Appearance, safety, payload and Play not-configured rows are otherwise unchanged.
- **Recovery:** verified reports add a lavender **Direct evidence · this run only** card listing privilege proof, marker/return-code agreement, memory-only cleanup and the expected own-root SELinux path, before the existing mint safety card and numbered guidance.

### Alpha11 verification

- **Pure Kotlin tests:** 20 tests across seven classes. New `RootActionEvidenceParserTest` covers extraction of only selected allowlisted action blocks, exact capability summarisation, absence of invented output and the Stage 1 own-path flag. `OfflineCheckParserTest` now also asserts observed/how/scope/raw/tags for clean and flagged snapshots.
- **Debug/test build:** GitHub Actions run `52017600350` success — all 20 JVM tests passed, debug APK assembled and metadata verified for versionCode 12 / `0.3.0-alpha.11`, package unchanged, no INTERNET permission.
- **Signed prerelease:** tag `app-v0.3.0-alpha.11`, Actions run `52018113187` success — `RootMyPoco-controller-app-v0.3.0-alpha.11.apk`, 40,891,280 bytes, SHA-256 `47169245ad9ece56a8c2c9f6e963062d1f01b68016dd2a2fc2ff4733fc3dda55`, persistent signer `6a4a3181…fa0d`.
- **Not done:** phone was not connected. Alpha11 was not installed and its Compose screens were not captured on-device. No native payload was executed for this UI round and native orchestrator/hash are unchanged (`2a934e5`, SHA-256 `6337bc73…b37377`).

## Alpha12 — fixes found by testing alpha11 on the phone

### Defects observed in signed alpha11

- **Wrong/missing TEE backend label:** alpha11 Integrity showed `TEE backend: NOT REPORTED` even while the live AndroidKeyStore row was verified `TEE · VERIFIED · LOCKED=TRUE`, because the grid read only shell hardware fields that were blank.
- **Truncated values:** one-line grid values cut off the evidence (`TEE · VERIFIED ·`, `SIGNATURES OK · 4`).
- **Unreachable verified Recovery report:** Recovery was reachable after an unverified run, but the verified Live screen had no in-app control to open its verified report.

### Changes in alpha12

- **Integrity:** `teeBackend = hw.teeType.ifBlank { hw.keystoreHardware }.ifBlank { attestation?.parsed?.attestationLevelLabel ?: "not reported" }`. Both the grid and the derived raw record use this value. Grid value text uses `labelMedium` at 11 sp/14 sp with `maxLines = 2`, so `TEE · VERIFIED · LOCKED=TRUE` and `SIGNATURES OK · 4 CERTS` wrap rather than clip. No attestation field is invented: if the bridge is stopped, shell-only boot fields show `UNKNOWN` and `Checked: refresh`, while the independently verified TEE probe can still report its actual level.
- **Live → Recovery:** `LiveScreen` gains optional `onOpenRecovery`; only the verified-state sky card renders `View recovery report →`. `M3BloomApp` passes `{ screen = AppScreen.RECOVERY }`. The verified Recovery report itself is unchanged.
- **No native or permission change:** payload `2a934e5`, its SHA-256 `6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377`, five-tab dock and permission set are unchanged. Play Integrity remains not configured and all four rows remain `NOT CHECKED`.

### Alpha12 cloud verification

- **Source commit:** `deedfb0` — `fix(app): alpha12 show full attested Integrity values and route verified Live to Recovery report`.
- **Debug/test build:** Actions run `52023647861` success; all **20 JVM tests across seven classes** passed; debug metadata versionCode 13 / `0.3.0-alpha.12`.
- **Signed prerelease:** tag `app-v0.3.0-alpha.12`, Actions run `52023998931` success — `RootMyPoco-controller-app-v0.3.0-alpha.12.apk`, 40,891,284 bytes, SHA-256 `886fa3c749be71ff5b6c68b6a511136354ff447de82354465fcd7b663e9ba09e`, persistent signer `6a4a3181…fa0d`, published as prerelease.
- **Install:** downloaded asset length and SHA-256 matched; pushed to the phone and `pm install -r` returned `Success`; package reported `versionName=0.3.0-alpha.12`. Signed alpha11 had earlier installed in place over alpha10 and alpha12 over alpha11, preserving local history.

### Alpha12 on-device observations (POCO F4 `munch`, serial ending 935)

- **Integrity — confirmed fixed, with bridge running:** `Bootloader LOCKED`, `Verified boot GREEN`, `dm-verity ENFORCING`, `TEE backend TEE`, `StrongBox not reported`, `Checked offline · now`, `Key attestation TEE · VERIFIED · LOCKED=TRUE`, `Attestation chain SIGNATURES OK · 4 CERTS`. Both long values were fully visible on two lines. Expanded raw local record showed `record: "RootMyPoco local attestation"`, `available: true`, `security_level: "TEE"`, `keymaster_security_level: "TEE"`, `chain_signatures_valid: true`, `chain_length: 4`, `challenge_bound: true`, `hardware_backed: true`, `boot_state: "Verified"`, `device_locked: true`, `bootloader: "locked"`, `verified_boot: "green"`, `dm_verity: "enforcing"`, `tee_backend: "TEE"`, `play_integrity: "NOT_CONFIGURED"`. The label `DERIVED LOCALLY · NOT A PLAY RESPONSE` is visible. Device evidence: `device-test/alpha12-integrity.png`.
- **Integrity with bridge stopped:** shell-only bootloader/verified-boot/dm-verity showed `UNKNOWN` and Checked `refresh`; TEE backend still `TEE`, key attestation still verified from the AndroidKeyStore probe. This is the intended honest separation, not a fabricated PASS.
- **Checks:** `5 clear · 0 flagged · 2 informational`; bridge identity INFO, SELinux Enforcing CLEAR, no su/root-manager artifacts or properties CLEAR, read-only mounts CLEAR, verified-boot green/locked/enforcing CLEAR. The temporary-session row remained informational because durable trace did not show complete verified cleanup. Device evidence: `device-test/alpha12-checks.xml`.
- **Settings:** `Running — permission granted`; `TEE · chain signatures verified · boot Verified · device locked=true · VERIFIED`; `5/7 CLEAR`; `7 shell-visible checks · 2 informational · no network permission`; `Play Integrity backend Not configured`; `v0.3.0-alpha.12`. Device evidence: `device-test/alpha12-settings.xml` and screenshot `alpha12-settings.png` (status-bar USB-debugging toast overlays the header, values below are visible).
- **History:** latest featured entry was alpha11 run 1 at 07:13:47, `Not verified`, classified interrupted with no completion persisted. Earlier entries #5 (26 Dec 17:49:21, 32.7 s) and #7 (26 Dec 17:16:24, 26.9 s) still read `Root verified`. Selecting #5 displayed `DURABLE TRACE · RUN 05` with `✓ VERIFIED` and the original native trace. Device evidence: `device-test/alpha12-history-verified.png`. **Featured proof chips / “Ours — this run only” note are rendered only when `runs.first()` is verified**, so they could not be observed on alpha12 without a new verified run; their layout remains code/unit-test verified only.
- **Home, Live, Recovery verified-only states:** not observed live in alpha12. The new `View recovery report →` button, verified Recovery direct-evidence card and Home returned-action evidence require a verified session. Alpha11/12 native attempts did not produce one. No screenshot or PASS is claimed for these states on alpha12.
- **Play Integrity:** four rows — Basic integrity, Device integrity, Strong integrity, App & account — all `NOT CHECKED` under `SERVER REQUIRED / Not configured`. No Play verdict was requested or displayed. The illustrative future-backend preview remains HTML-only.

### Native reliability observations on alpha11

The native payload was not modified between alpha9, alpha10, alpha11 and alpha12. The following were app-driven trials on signed alpha11, each begun after a fresh reboot to Enforcing/green/locked/verity-enforcing.

1. **Trial 1 — weak sample refused, live watchdog recovered (boot `e706d41e-81fc-423e-8443-7ff130f89410`, boot_count 859).** Durable trace recorded `auto-start`, `auto-preflight-ok`, `leak-start`, `current-schedule-confirmed-twice`, `w-stack-votes=860/879 n=879 lo_sp=0xffffff8008033b30 base=0xffffff8031470000`, stack/fake-lock lines, `w-stack-weak-fail-closed`, `w-weak-spin-abort`. The parked native worker disappeared within seconds; RMP and `shizuku_server` remained alive, SELinux remained Enforcing and the boot ID did not change. Recovery showed `Not verified, but safe and sound.` / `Root wasn’t verified.` with the full explanation: gate refused trigger before any kernel write, sample too sparse (`n>=2200`, `votes>=2100`), parked worker terminated by controller, SELinux/credentials unchanged, reboot before retry. `NATIVE_RC=—`. **This validates the alpha10/11 watchdog fix live on-device.** Battery 39→38%, temperature ~35.5 °C. Evidence: `device-test/alpha11-weak-refusal.xml` (full UI hierarchy; the captured PNG file was empty and is not relied on).
2. **Trial 2 — unexplained early native return (boot `d0a0ef99-c63d-4bf6-87c6-3254ba8b8f41`, boot_count 860).** Started 07:07:35. Durable trace stopped after `auto-start`, `auto-preflight-ok`, `leak-start`. Captured stdout showed only header/mode/start and `[+] kaslr slide=0x2c83a00000 … anchor_hits=3234 runner_up=685 samples=4735`; no native stage marker. App showed `Not verified` and `The native orchestrator returned NATIVE_RC=137. Treat root as NOT verified; inspect the log and reboot.` Native process was absent, app/Shizuku still alive, SELinux Enforcing, same boot. Cause of return 137 is not established; it was much earlier than the 150 s watchdog. Evidence: `device-test/alpha11-trial2.png/.xml`.
3. **Trial 3 — strong sample then process loss and reboot (boot `e5a9e3cf-5faf-4ba0-9093-3a94eb1b9dc8`, boot_count 861).** Started 07:13:47; native processes observed. Durable trace advanced `auto-start`, `auto-preflight-ok`, `leak-start`, `current-schedule-confirmed-twice`, `w-stack-votes=3573/3586 n=3586 lo_sp=0xffffff8008023cf0 base=0xffffff8034db0000`, stack-base/fake-lock, `stage1-ready`, `stage2-requeue2`, `t2-gone`, `pre-trigger`. Around 07:14:38 the app, native process and Shizuku were all gone; adb reconnected to new boot `d789ec99-776e-4af5-abdf-bab9812a83f0`, boot_count 862, uptime reset, `ro.boot.bootreason=reboot`, SELinux Enforcing, AVB green/locked, verity enforcing. The trace ends at `pre-trigger`; no cleanup or root evidence exists. This is strongly consistent with a kernel panic/reboot during trigger. **It is a reliability failure, not verified root.** Battery afterward 36% and temperature ~37 °C. Evidence: appended `/data/local/tmp/gl12.log` tail and post-reboot state; no verified-root screenshot exists.

**Alpha12 native trial boundary:** after trial 3 the phone rebooted to stock, signed alpha12 was installed, and read-only UI testing ran at **32–33% battery**, with temperature around 37–38 °C and intermittent adb data drops. No alpha12 native attempt was made at that charge. Alpha12 changed UI only; the next meaningful native test needs a charged battery (about 60% or more as a practical floor) and a fresh Enforcing boot. A successful run is still required to validate alpha12's verified Home/Live/Recovery and featured History presentation end-to-end.

## App logo

The new mark is **Bloom Seed**: four pastel tonal petals (lavender, pink, mint, peach) around a dark plum verification seed with a white check and a small lemon accent. It mirrors the M3 Bloom tonal palette and the project's evidence-first rule.

- `docs/designs/logo/rootmypoco-logo.svg` and `.png` — square app mark.
- `docs/designs/logo/rootmypoco-wordmark.svg` and `.png` — dark plum wordmark banner using Poppins ExtraBold/SemiBold.
- Android adaptive launcher: `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, background `#1B1325`, wired to the manifest for icon and roundIcon.
- PNG previews are rendered in the cloud from the SVG source and published under the design site's `/logo/` path.

## Source map

| File | Role |
|---|---|
| `MainActivity.kt` | Thin Compose host. |
| `ui/M3BloomTheme.kt` | Dark/light tonal palettes, typography and shapes. |
| `ui/M3BloomComponents.kt` | Shared mark, header, cards, actions, toggle and dock. |
| `ui/M3BloomScreens.kt` | Home, Live, Checks and Integrity screens. |
| `ui/M3BloomSecondaryScreens.kt` | History, Settings and Recovery screens. |
| `ui/M3BloomApp.kt` | State, Shizuku permission, payload staging, streaming run, history and reboot dialog. |
| `RootLogParser.kt` | Pure evidence/timeline/failure parser. |
| `RootSessionRunner.kt` | Low-frequency streaming native session through Shizuku. |
| `OfflineChecks.kt` | Pure offline snapshot parser plus read-only Shizuku runner. |
| `RootActions.kt` | Allowlisted read-only commands sent to the verified root child. |
| `RootActionEvidenceParser.kt` | Pure extractor for returned optional-action blocks from captured native stdout. |
| `KeyAttestation.kt`, `KeyAttestationProbe.kt` | Pure DER attestation parser and AndroidKeyStore hardware probe. |
| `RunHistoryStore.kt` | Local-only run records in SharedPreferences. |
| `*Test.kt` under `android/app/src/test` | 20 JVM unit tests across seven classes executed by Gradle in Actions (alpha11 and alpha12). |

## Alpha6 — crash-safe reliability accounting

- Before launching the native chain, `RunHistoryStore.markStarted` synchronously commits a pending-run journal entry. A kernel panic/reboot or transport kill cannot erase the fact that a run started.
- On the next app-process launch, `recoverInterrupted` converts a pending entry into a conservative **Interrupted · panic or reboot suspected** record. It never claims a confirmed panic or root. If completion was already saved for that run id, recovery de-duplicates instead of adding a second record.
- `ReliabilityStats` computes descriptive local counts and rates: recorded runs, verified percentage, other completed failures and interrupted percentage. History shows these as **observed reliability on this device only**, with an explicit small-sample/suspected-not-confirmed warning.
- JUnit coverage now includes three test classes and eight tests (root parser, offline parser, reliability summary). No numerical reliability rate is invented; real values can only come from actual phone trials.

## On-device validation — 26 December 2026

A real POCO F4 (`munch`, model `22021211RG`, HyperOS `V816.0.12.0.ULMMIXM`, kernel `4.19.157-perf-g1f9b135a6fcc`) was connected by USB ADB. Only device I/O used the PC's existing ADB client; all code, tests, builds, signing and documentation stayed in the cloud.

### UI and platform checks

- Signed **alpha6** installed over the prior signed alpha4 without uninstalling. M3 Bloom **dark and light** both rendered correctly on the 1080×2400 device; device screenshots were captured. Settings showed `Running — permission granted`, the seven offline checks, `OFFLINE`, version/payload identity and Play Integrity `NOT CONFIGURED`.
- Device testing caught two alpha6 defects before any kernel write:
  1. the bundled-payload check formatted raw asset bytes instead of computing SHA-256, so the controller correctly refused before native execution;
  2. the mount check flagged the normal read-only `/product/overlay` as suspicious.
- **Alpha7** fixed both: real SHA-256 with a standard known-vector JUnit test, and read-only overlay handling with a regression test. On-device Home then reported **5/7** checks (the other two are informational, no warnings).

### Native trials and controller corrections

| Trial | Build | Direct result |
|---|---|---|
| 0 | alpha6 | Controller preparation refused before native execution because of the SHA-256 formatting bug. No kernel write; same boot. |
| 1 | alpha7, fresh boot `c153f68f-…` | Native preflight passed; KASLR leak sampled 1886 votes; current-task leak failed with `perf mmap errno=12`; orchestrator failed closed with `NATIVE_RC=20`, `auto-stage1-failed`. SELinux remained Enforcing; no panic/reboot. |
| 2 | alpha7, same fresh boot after clean reboot | Native chain **succeeded**: `auto-stage1-ok`, credential pair active, `session-ready`, five `session-child-repair rg=0 ge=0 ru=0 ue=0` children, `session-eof`, `session-shutdown`, `NATIVE_RC=0`. Root output showed `uid=0(root) gid=0(root) groups=0(root)`, `Uid/Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`, `ROOT_APP_OK`. Alpha7 falsely marked it Not verified because its parser required a textual `AUTO_RC=0` marker the native binary does not emit. |
| 3 | **alpha8**, fresh boot `5c580985-…` | **App-driven verified root success.** UI showed `SESSION VERIFIED`, `Root verified`, elapsed `00:26`, all six timeline phases done. Direct root evidence matched trial 2; History stored `Root verified!`, `NATIVE_RC=0`, version `0.3.0-alpha.8`. |

- **Alpha8 correction:** native `NATIVE_RC=0` now satisfies exit evidence even without an `AUTO_RC` text marker. Regression test added; total **11 JVM tests** across four test classes.
- **Reboot shortcut validated on device:** alpha8's confirmed `Reboot to clean up` action requested reboot through Shizuku. ADB dropped and returned on boot ID `5666cc72-…` (`boot_count=856`); SELinux was Enforcing again, verified boot green, vbmeta locked, flash locked and dm-verity enforcing. Temporary root was gone after reboot as designed.
- **Observed local reliability after the trials:** History displayed 4 recorded attempts, 25% verified, 0 interrupted. This is not a stable reliability rate: three earlier records are alpha6/alpha7 controller false-negatives or refusals, not three native successes. The alpha7 trial-2 native success and alpha8 trial-3 app-classified success are the direct native successes observed in this round. No panic/reboot occurred during these trials.
- The ADB USB transport was intermittently slow for large screenshot pulls; screenshots were retrieved in base64 chunks. This did not change the native results.

## Alpha9 — remaining Phase 3–5 capabilities validated on device

### Bounded temporary-root actions

- Home exposes five read-only root-session action options. Defaults: **Kernel identity** (`uname -a`), **SELinux context** (`cat /proc/self/attr/current`), **Capability sets** (`grep Cap /proc/self/status`). Optional: resource limits and mount view.
- The app accepts only allowlisted action ids; arbitrary command text and unknown ids are ignored. Commands run only inside the native verified root child during the run; no persistent root shell or arbitrary root terminal is exposed.
- **Device-verified on alpha9 trial 5:** `gl12.out` recorded each selected `[session-cmd]` and its output. `uname -a` reported the exact `4.19.157-perf-g1f9b135a6fcc` aarch64 kernel; `/proc/self/attr/current` reported `u:r:kernel:s0`; Capability sets showed `CapPrm`, `CapEff`, `CapBnd` all `0000003fffffffff`, with `CapInh` and `CapAmb` zero.

### Low-frequency polling A/B observations

Settings now has a persisted **Live log polling · 1200 ms** toggle. ON streams durable markers while running; OFF skips interim polls and reads the final trace only. This allows reliability comparison without a separate APK.

| Polling | Trial | Direct result |
|---|---|---|
| ON | alpha7 trial 1 | Fail-closed `NATIVE_RC=20`, `perf mmap errno=12`; no write. |
| ON | alpha7 trial 2 | Native verified root success; alpha7 parser false-negative. |
| ON | alpha8 trial 3 | Native and app verified root success in 26.9 s. |
| OFF | alpha9 trial 4 | Fail-closed `NATIVE_RC=20`, `perf mmap errno=12`; no write. |
| OFF | alpha9 trial 5 | Native and app verified root success in 32.7 s. |

Both polling modes produced verified root, and the fail-closed `perf mmap errno=12` refusal occurred with polling both ON and OFF. Within this small sample there is no evidence that 1200 ms polling causes the refusal or reduces native success. This is an observed A/B comparison, not a statistical guarantee of future reliability.

### Real hardware key attestation

- `KeyAttestationProbe` generates a short-lived EC P-256 key in **AndroidKeyStore** with a random 32-byte attestation challenge, parses the attestation extension, verifies certificate-chain signatures and validity, confirms the challenge echoed in the extension, then deletes the key.
- `KeyAttestationParser` is pure Kotlin DER parsing for KeyDescription, security levels, software/TEE authorization lists and RootOfTrust. Two synthetic DER unit tests cover hardware TEE and software-only attestation. It reports TEE vs StrongBox vs Software, verified-boot state, verified-boot key fingerprint/hash and device-locked state.
- **Device-verified on the real POCO F4:** alpha9 Settings displayed **“Hardware key attestation — TEE · chain signatures verified · boot Verified · device locked=true — VERIFIED”**. This is a live hardware-backed AndroidKeyStore attestation result, not merely a shell property. It remains separate from Play Integrity and never substitutes for a server verdict.

### Optional update check

Settings now offers **Check for updates on GitHub ↗**, which opens the repository's releases page in the user's browser. It needs no INTERNET permission in RootMyPoco and performs no background update or download. Manual installation remains explicit.

### Alpha9 device restoration

After the successful alpha9 trial the phone was rebooted and returned on boot `7bbf2f1f-…`, `boot_count=858`, SELinux **Enforcing**, verified boot **green**, vbmeta **locked**, dm-verity **enforcing**. Alpha9 History showed six recorded local attempts, 33% verified, 0 interrupted; earlier entries include controller false-negatives/refusals and are not a stable reliability rate.

## Alpha10 — weak-sample parked-worker incident and watchdog fix

**Reported symptom:** on 27 December 2026 a user-started alpha9 run remained on the Live screen with elapsed time still counting after five minutes. The durable trace showed:

```text
w-stack-votes=860/879 n=879 ...
w-stack-weak-fail-closed
w-weak-spin-abort
```

**Root cause:** the native reliability gate correctly refused to trigger because the W-stack sample was too sparse (`n=879`, below `n>=2200` / `votes>=2100`). In `gl12_munch.c`, the W thread's weak-sample fail-closed path executes `for (;;) pause();`, so the native process intentionally parks forever instead of exiting. Alpha9's `RootSessionRunner` waited on `process.waitFor()` without a timeout, so it could not classify or finish a parked worker. The timer kept running because the controller still considered the attempt active.

**Safe recovery performed:** the parked native processes `8452`/`8454` owned by shell were terminated with `kill -9`, then the waiting app was force-stopped. SELinux remained **Enforcing**, verified boot green, boot ID unchanged `7bbf2f1f-…`; no kernel write or trigger occurred. Battery was 31%, so no further native run was attempted.

**Alpha10 fix:**

- The safety watchdog now **always** reads the durable trace while a run is active: every 1200 ms when live polling is ON, or every 2500 ms when UI polling is OFF. OFF suppresses intermediate UI snapshots but not the safety check.
- Seeing `w-stack-weak-fail-closed` or `w-weak-spin-abort` marks a terminal weak-sample abort. The controller kills only the staged `rootmypoco-munch-0.1` worker, destroys the remote shell, stops the timer and emits a finished failed result.
- A hard **150 s** watchdog also terminates any other native path that does not exit.
- `RootLogParser` now gives an explicit explanation: reliability gate refused the trigger before any kernel write, reports votes/n, states the native worker parked and was terminated, says SELinux/credentials were unchanged, and advises reboot before retry.
- A regression unit test covers the exact weak-sample trace and controller-abort marker. Total tests: **17 across six test classes**.

**Cloud verification:** Actions run `51997241943` succeeded with all 17 tests and debug APK verification. Signed tag run `51997663846` succeeded and published `app-v0.3.0-alpha.10` with `RootMyPoco-controller-app-v0.3.0-alpha.10.apk` (40,842,128 bytes, SHA-256 `dbac7d361cdf76ea36e969c72b6849c84362725262497dc5cd8ae29fcd9bef0a`, persistent signer `6a4a3181…fa0d`). Signed alpha10 was installed over alpha9 on the phone; no native run was started afterward because battery was 31%. The watchdog was cloud-compiled and unit-tested at that point; it was later validated live on signed alpha11 during the weak `860/879 n=879` refusal recorded above.

## Cloud verification evidence

- **Alpha12 debug/test build — GitHub Actions run `52023647861`, success:** all **20 JVM tests** passed; debug APK assembled/verified, versionCode 13 / versionName `0.3.0-alpha.12`.
- **Alpha12 signed prerelease — tag `app-v0.3.0-alpha.12`, GitHub Actions run `52023998931`, success:** `RootMyPoco-controller-app-v0.3.0-alpha.12.apk`, 40,891,284 bytes, SHA-256 `886fa3c749be71ff5b6c68b6a511136354ff447de82354465fcd7b663e9ba09e`, persistent signer `6a4a3181…fa0d`; published and installed on the phone over alpha11, then observed on read-only screens.
- **Alpha11 debug/test build — GitHub Actions run `52017600350`, success:** all **20 JVM tests** passed; debug APK assembled/verified, versionCode 12 / versionName `0.3.0-alpha.11`.
- **Alpha11 signed prerelease — tag `app-v0.3.0-alpha.11`, GitHub Actions run `52018113187`, success:** `RootMyPoco-controller-app-v0.3.0-alpha.11.apk`, 40,891,280 bytes, SHA-256 `47169245ad9ece56a8c2c9f6e963062d1f01b68016dd2a2fc2ff4733fc3dda55`, persistent signer `6a4a3181…fa0d`; published as experimental prerelease. Later downloaded with matching hash, installed over alpha10, UI-exercised on the phone, and used for three native trials recorded above.
- **Alpha10 debug/test build — GitHub Actions run `51997241943`, success:** all **17 JVM tests** passed; debug APK assembled/verified, versionCode 11 / versionName `0.3.0-alpha.10`.
- **Alpha10 signed prerelease — tag `app-v0.3.0-alpha.10`, GitHub Actions run `51997663846`, success:** `RootMyPoco-controller-app-v0.3.0-alpha.10.apk`, 40,842,128 bytes, SHA-256 `dbac7d361cdf76ea36e969c72b6849c84362725262497dc5cd8ae29fcd9bef0a`, persistent signer `6a4a3181…fa0d`; published and installed on the phone without running native code.

- **Alpha9 debug/test build — GitHub Actions run `51928991472`, success:** all **16 JVM tests** passed across six test classes; debug APK assembled/verified for versionCode 10 / versionName `0.3.0-alpha.9`.
- **Alpha9 signed prerelease — tag `app-v0.3.0-alpha.9`, GitHub Actions run `51929296779`, success:** `RootMyPoco-controller-app-v0.3.0-alpha.9.apk`, 40,825,748 bytes, SHA-256 `8d99e0d8c1956227518ad953caa22b78124afab863c8622727b2aebcc48675b4`, persistent signer `6a4a3181…fa0d` verified; published as experimental prerelease and installed on the phone for the final verified trials.

- **Alpha8 debug/test build — GitHub Actions run `51925735793`, success:** all 11 JVM tests passed; debug APK assembled/verified, versionCode 9 / versionName `0.3.0-alpha.8`.
- **Alpha8 signed prerelease — tag `app-v0.3.0-alpha.8`, GitHub Actions run `51926063853`, success:** `RootMyPoco-controller-app-v0.3.0-alpha.8.apk`, 40,792,980 bytes, SHA-256 `59a97dc701c58a545b3264ee441e4d5d26e796749dde4bffcec1d46c68aaa601`. Persistent signer `6a4a3181…fa0d` verified; published as experimental prerelease. This is the signed APK installed on the phone for the verified trial.
- **Alpha6 debug/test build — GitHub Actions run `51916515760`, success:** eight JVM tests passed and the debug APK assembled. SHA-256 `b9254055a6eadc73acf00a38a9e1182c33161bde12fb2ca36ffaafe3c49da7f9`; `aapt` confirmed versionCode `7`, versionName `0.3.0-alpha.6`, same package/SDK/ABIs and only app dynamic-receiver + Shizuku permissions. Debug signer SHA-256 `9f95765c…18458f`.
- **Alpha6 signed prerelease — tag `app-v0.3.0-alpha.6`, GitHub Actions run `51916902486`, success:** asset `RootMyPoco-controller-app-v0.3.0-alpha.6.apk`, 40,792,980 bytes, SHA-256 `b78f38c5effeb7135f8287b0b9a861d4b60dc3a9a86c9b0aea90b2cfcd156d72`. `apksigner` verified the same persistent certificate `6a4a3181…fa0d`; release `aapt` metadata and payload hash checks passed.

- **Debug/test build — GitHub Actions run `51913807806`, success:** `gradle :app:testDebugUnitTest` passed both test classes; `gradle :app:assembleDebug` succeeded. Debug APK SHA-256 `449d7732cb35f681793c64d2324578c732809453d849d8dc2865ef52771f93b5` (54 MB). `aapt` confirmed package `com.rootmypoco.munch`, versionCode `6`, versionName `0.3.0-alpha.5`, minSdk 33, targetSdk 35, native-code `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`. `apksigner` verified the debug signature (`CN=Android Debug`, SHA-256 `8c37953e…a747`). Permissions were only the app's dynamic-receiver permission and Shizuku API permission; **no INTERNET permission**. The bundled payload hash check passed.
- **Signed prerelease — tag `app-v0.3.0-alpha.5`, GitHub Actions run `51914229771`, success:** release `assembleRelease` completed; `apksigner` verified certificate `CN=RootMyPoco Personal Prerelease` SHA-256 `6a4a318104b8d27f309e747e9ea50dace35f9a40c817defca29d9eb2f59afa0d`. The experimental GitHub prerelease asset `RootMyPoco-controller-app-v0.3.0-alpha.5.apk` is 40,776,592 bytes with SHA-256 `a4bde035e5cc364b0cb9b91b71b438a7bda97fced3e403c7e64dcfe5a7144ed8`; release `aapt` metadata and the no-INTERNET permission check passed.

## Not verified yet / remaining work

1. Native trigger reliability still has no statistically meaningful success/panic rate. On alpha11 the watchdog fix was validated live on a weak `n=879` sample, but a separate trial returned `NATIVE_RC=137` early and a strong-looking `n=3586` sample lost all processes and rebooted after `pre-trigger`. The cause of the 137 return and the exact panic signature of trial 3 are not established. Do not retry repeatedly or at low battery.
2. **Alpha12 has been installed and its read-only screens observed, but not with a verified root session.** The Integrity TEE-backend/wrapping fixes, Checks counts, Settings bridge/counts and History earlier verified trace were phone-observed. Still unobserved live on alpha12: verified Home returned-action evidence, verified Live **How to read this run** / `OUR PATH` / Copy / **View recovery report →**, the verified Recovery Direct-evidence card, and the featured verified History proof chips. These require a fresh successful app-driven native run.
3. Local hardware evidence is strong: alpha9 verified a real AndroidKeyStore TEE attestation chain on-device and alpha11/12 expose its derived local record. Alpha12 confirmed `tee_backend: TEE` in that local record while keeping shell boot signals separate. An optional trusted Play Integrity backend is still intentionally not implemented; current Play rows are `NOT CHECKED`. The illustrative future-backend state exists only in HTML, never in the APK.
4. The five-tab navigation and native payload are unchanged. No new permission, network access or persistent-root capability was added by alpha11 or alpha12. Alpha11/12 did not leave verified root; the phone was back on an Enforcing/green/locked boot after the last native attempt.
