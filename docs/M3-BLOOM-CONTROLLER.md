# RootMyPoco M3 Bloom controller — alpha6

**Version:** `0.3.0-alpha.6` (versionCode 7)  
**Selected direction:** M3 Bloom, with dark, light and SYSTEM-following appearances.  
**Build policy:** every compile, JUnit run, APK assembly, metadata check and signing check happens on GitHub Actions or the cloud Codespace. No Android/Gradle build runs on the user's PC.

> **Verification boundary.** The alpha6 source compiles, its pure Kotlin tests pass, and its debug APK metadata/signature were verified in GitHub Actions. It has **not** been installed or run on the phone in this work round. Native trigger reliability and Shizuku-driven end-to-end behaviour still require direct device evidence. The app never reports root from a partial stage.

## What is implemented

### M3 Bloom appearance

- Dark: deep plum/charcoal canvas, lavender primary, mint/sky/rose/peach tonal containers, bright lavender text on dark surfaces and a rounded dark dock.
- Light: `#FEF7FF` canvas, expressive lavender/pink hero surfaces, pastel mint/sky/lavender/peach tiles, deep plum text and purple primary actions.
- SYSTEM follows Android's appearance. The choice is stored locally in `rootmypoco.settings.v1`.
- Seven Compose screens share one visual system: Home, Live, Checks, Integrity, History, Settings and Recovery. The five primary destinations are Home, Live, Checks, History and Settings; Integrity opens from the hardware tiles/Settings, Recovery opens after an unverified run or from history guidance.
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

- **5.1 Live logs:** implemented in `RootSessionRunner`, `RootLogParser`, the Live timeline and persistent run history. Polling reliability compared with the unobserved native run is **not yet measured on the phone**.
- **5.2 Offline root/tamper checks:** `OfflineChecksRunner` uses read-only shell commands through Shizuku. `OfflineCheckParser` reports bridge identity, SELinux mode, common `su`/root-manager paths, Magisk/KernelSU/APatch properties, system/vendor/product mount mode, verified-boot properties, and whether the durable RootMyPoco trace shows a completed temporary session. It explicitly distinguishes a memory-only session from persistent root artifacts. No network permission is requested or declared.
- **5.3 Integrity honesty:** the Integrity screen shows shell-visible bootloader/verified-boot/dm-verity/TEE/StrongBox-advertised signals from platform properties. This is an **offline hardware-signal summary, not a verified X.509 Key Attestation chain**. Play Integrity is always `Not configured / server required / NOT CHECKED` in this build: there is no backend, no service-account credential, no Play verdict and no PASS claim. The optional server-assisted Play client remains future work.
- **5.4 M3 Bloom:** implemented in Compose as the selected design direction. This supersedes the earlier generic teal/cyan/amber alpha4 appearance in current source. The HTML Final Themes review remains design history; the Android app intentionally implements M3 Bloom only.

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
| `RunHistoryStore.kt` | Local-only run records in SharedPreferences. |
| `RootLogParserTest.kt`, `OfflineCheckParserTest.kt` | Six JVM unit tests executed by Gradle in Actions. |

## Alpha6 — crash-safe reliability accounting

- Before launching the native chain, `RunHistoryStore.markStarted` synchronously commits a pending-run journal entry. A kernel panic/reboot or transport kill cannot erase the fact that a run started.
- On the next app-process launch, `recoverInterrupted` converts a pending entry into a conservative **Interrupted · panic or reboot suspected** record. It never claims a confirmed panic or root. If completion was already saved for that run id, recovery de-duplicates instead of adding a second record.
- `ReliabilityStats` computes descriptive local counts and rates: recorded runs, verified percentage, other completed failures and interrupted percentage. History shows these as **observed reliability on this device only**, with an explicit small-sample/suspected-not-confirmed warning.
- JUnit coverage now includes three test classes and eight tests (root parser, offline parser, reliability summary). No numerical reliability rate is invented; real values can only come from actual phone trials.

## Cloud verification evidence
- **Alpha6 debug/test build — GitHub Actions run `51916515760`, success:** eight JVM tests passed and the debug APK assembled. SHA-256 `b9254055a6eadc73acf00a38a9e1182c33161bde12fb2ca36ffaafe3c49da7f9`; `aapt` confirmed versionCode `7`, versionName `0.3.0-alpha.6`, same package/SDK/ABIs and only app dynamic-receiver + Shizuku permissions. Debug signer SHA-256 `9f95765c…18458f`.
- **Alpha6 signed prerelease — tag `app-v0.3.0-alpha.6`, GitHub Actions run `51916902486`, success:** asset `RootMyPoco-controller-app-v0.3.0-alpha.6.apk`, 40,792,980 bytes, SHA-256 `b78f38c5effeb7135f8287b0b9a861d4b60dc3a9a86c9b0aea90b2cfcd156d72`. `apksigner` verified the same persistent certificate `6a4a3181…fa0d`; release `aapt` metadata and payload hash checks passed.

- **Debug/test build — GitHub Actions run `51913807806`, success:** `gradle :app:testDebugUnitTest` passed both test classes; `gradle :app:assembleDebug` succeeded. Debug APK SHA-256 `449d7732cb35f681793c64d2324578c732809453d849d8dc2865ef52771f93b5` (54 MB). `aapt` confirmed package `com.rootmypoco.munch`, versionCode `6`, versionName `0.3.0-alpha.5`, minSdk 33, targetSdk 35, native-code `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`. `apksigner` verified the debug signature (`CN=Android Debug`, SHA-256 `8c37953e…a747`). Permissions were only the app's dynamic-receiver permission and Shizuku API permission; **no INTERNET permission**. The bundled payload hash check passed.
- **Signed prerelease — tag `app-v0.3.0-alpha.5`, GitHub Actions run `51914229771`, success:** release `assembleRelease` completed; `apksigner` verified certificate `CN=RootMyPoco Personal Prerelease` SHA-256 `6a4a318104b8d27f309e747e9ea50dace35f9a40c817defca29d9eb2f59afa0d`. The experimental GitHub prerelease asset `RootMyPoco-controller-app-v0.3.0-alpha.5.apk` is 40,776,592 bytes with SHA-256 `a4bde035e5cc364b0cb9b91b71b438a7bda97fced3e403c7e64dcfe5a7144ed8`; release `aapt` metadata and the no-INTERNET permission check passed.

## Not verified yet / remaining work

1. Phase 2.4 has no statistically meaningful native success/panic rate. Earlier device trials were mixed and native trigger variance remains the primary reliability risk.
2. Alpha5 has not been installed or driven end-to-end on the connected phone. UI rendering, live marker streaming, Shizuku permission flow, reboot shortcut and run history need device screenshots/logs before claiming device validation.
3. Polling every 1200 ms is intentionally low-frequency, but its effect on trigger reliability has not been measured in an A/B phone trial.
4. The offline integrity screen uses platform-reported hardware signals. Real Android Key Attestation certificate-chain parsing/verification and an optional trusted Play Integrity backend are not implemented; the app truthfully shows `Not configured / NOT CHECKED` rather than fabricating a verdict.
