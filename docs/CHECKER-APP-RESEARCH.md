# Root checkers and Play Integrity checkers — design and implementation review

Reviewed **27 December 2026** from fresh shallow clones in the cloud Codespace. This is a design and source review: none of the five third-party apps was installed, executed on the POCO F4, or copied into RootMyPoco. The six accompanying mockups are original HTML/CSS/JS studies using illustrative sample data.

**Open the interactive gallery:** [six RootMyPoco checker studies](https://skyzea1.github.io/poco-f4-nobl-root/checkers/)  
**Source:** [`docs/designs/checkers/`](designs/checkers/) · [`index.html`](designs/checkers/index.html) · [`style.css`](designs/checkers/style.css) · [`app.js`](designs/checkers/app.js) · [`verify.mjs`](designs/checkers/qa/verify.mjs)

## 1. Repositories reviewed

| Project | Kind | Snapshot inspected | License | UI implementation |
|---|---|---|---|---|
| [Laert-Android/Advanced-Root-Checker](https://github.com/Laert-Android/Advanced-Root-Checker) | Offline root + anti-tamper checker | `9b2102b`, 2026-12-19, v3.7 | **GPL-3.0**, © 2024 Laert | Pure Android Java, programmatic views |
| [Chill-Astro/FOSS-Root-Checker](https://github.com/Chill-Astro/FOSS-Root-Checker) | Expressive root/BusyBox checker | `48e70db`, 2026-12-15, v37.24.4.2 (+ offline build) | **MIT**, © 2026 Chill-Astro Software | Kotlin + Jetpack Compose, Material Expressive |
| [scottyab/rootbeer](https://github.com/scottyab/rootbeer) | Root-check library + sample app | `de7bc7b`, 2026-03-07, v0.1.2 | **Apache-2.0** | Library: Java + JNI/C++; sample: Kotlin + XML/Views |
| [herzhenr/spic-android](https://github.com/herzhenr/spic-android) | Play Integrity + legacy SafetyNet checker | `9d0a784`, 2024-06-09 | **MIT**, © 2023 Henrik Herzig | Kotlin + Jetpack Compose, Material 2 |
| [1nikolas/play-integrity-checker-app](https://github.com/1nikolas/play-integrity-checker-app) | Play Integrity verdict checker | `ee6316e`, 2025-08-19, v2.2 | **MIT**, © 2022 Nikolas Spiridakis | Java + XML Views, Material Components, OkHttp |

### Reuse boundary

- **Ideas and interaction patterns were studied; no third-party source, artwork, icons, names, strings, or screenshots were copied into RootMyPoco or the mockups.**
- Advanced Root Checker is **GPL-3.0**. It is a reference only; do not copy its code into this Apache-2.0 project. The other four are permissively licensed, but copying is still unnecessary and was not done.
- RootBeer’s beer/watermark art and FOSS Root Checker’s scalloped `#` emblem are distinctive brand assets. The studies use an original four-petal **Bloom** mark and RootMyPoco’s own palette and copy.
- The earlier [integrity feasibility note](INTEGRITY-CHECKER-RESEARCH.md) remains useful for the pre-design survey; this document records the deeper design/code review.

## 2. What each project does — and what is worth borrowing

### 2.1 Advanced Root Checker — evidence-first diagnostics

**How it works.** An offline Java app with no internet permission, ads or tracking. `RootDetector.java` (944 lines) implements the root checks; `AntiTamper.java` (984 lines) covers anti-tamper checks; `AttestationInfo.java` (315 lines) extracts hardware-key attestation details; `RootCheckerActivity.java` (1,371 lines) builds the entire UI in code. The README claims **36 root checks and 18 anti-tamper checks**, each with severity and explanations.

Checks include `su`/BusyBox paths, known root-management packages, Magisk/Zygisk/module traces, properties, read-write mounts, SELinux, native tests, hidden binaries, Xposed, Play Integrity and emulator signals. Anti-tamper includes app signature/manifest checks, raw APK signer checks, hooking frameworks, suspicious libraries/class loaders, debugger/virtual-environment signals and mount namespaces. Attestation expansion exposes TEE/StrongBox, verified boot, lock state, key origin, patch levels, boot key, vbmeta hash and certificate chain.

**Design.** Deep navy `#0F1923`, cards `#1A2733`, teal `#4DB6AC`, pass green `#4CAF50`, fail red `#EF5350`, warn orange `#FF9800`. A dark rounded summary card uses a numeric `x/100` score and a status such as *Device is Clean*, *Possible Root* or *Root Detected!*, tinted green/orange/red by thresholds. Below it, result rows carry a coloured `PASS`/`FAIL` pill, check name, severity badge and chevron. Expanding a row reveals exact evidence, how it was checked, what it means and why the severity was assigned. Device information, anti-tamper SAFE/WARN rows, an importance legend and local history are separate sections.

**Strengths.** The expandable row is the best idea here: the headline stays scannable while the exact observation and its limits remain one tap away. Severity is shown separately from binary pass/fail. The README explicitly says restricted property reads are not silently counted as clean. Hardware attestation is treated as forensic detail, not just a green tick.

**Cautions for RootMyPoco.** A numeric score and phrases like “Device is Clean” can overstate what finite checks prove. Its own exploit makes SELinux permissive and produces a uid-0 child with a kernel context; those expected, transient artifacts must not be labelled an infection. We should borrow the evidence hierarchy and explanations, not the certainty of a clean/rooted score.

### 2.2 FOSS Root Checker — expressive motion with two distinct questions

**How it works.** A small Kotlin Compose app using `MaterialExpressiveTheme`, `MaterialShapes` and `MotionScheme`. `MainActivity.kt` (1,092 lines) contains four bottom destinations — Root, BusyBox, Guide and Settings. Root search tries 40+ binary paths; “Verify Root” executes `su -c id`; BusyBox search checks paths and then `su -c which busybox`. Work runs off the main thread on `Dispatchers.IO`. The online build carries INTERNET/STORAGE permissions and a self-updater; the **offline** build removes them. It also offers monochrome colours, dynamic colour and reduced animation/low-RAM handling.

**Design.** Monochrome black/white with puffy rounded shapes. The Root tab centres a giant white `#` inside a scalloped cookie silhouette that morphs between 12-, 9- and 6-sided shapes and spins faster while checking; the status icon stays upright. Copy asks “Ready to verify?” above two large split buttons, **Search Root** and **Verify Root**. BusyBox and root results use pill switches with ✓/× icons. A separate Guide tab teaches concepts in friendly cards. The whole experience is optimistic, playful and low-friction.

**Strengths.** Motion is tied to state rather than decoration. The split actions make two different questions explicit: *are there artifacts on disk?* versus *can we actually obtain root now?* Educational content is first-class, and privacy/monochrome/reduced-motion options are thoughtful.

**Cautions for RootMyPoco.** `su -c id` is not our mechanism: RootMyPoco verifies a bounded native root child, and ordinary `su` should remain absent. The scalloped `#` is their artwork, not ours. Expressiveness is useful for a completion/emblem state, but scanning should never finish with motion alone implying proof; the terminal/evidence must be visible. Our original Bloom mark can carry the same “alive while working, upright check when done” idea.

### 2.3 RootBeer — progressive results and a memorable disclaimer

**How it works.** RootBeer is primarily a reusable library. `RootBeer.java` (467 lines) exposes `isRooted()` variants plus individual detectors: root-management apps, dangerous apps, cloaking apps, `su`/Magisk/BusyBox binaries, test keys, dangerous props and read-write paths. `toolChecker.cpp` adds JNI checks for `su`/`which`. The sample app demonstrates the library through a `CheckForRootWorker`, `RootBeer` calls and a result list.

**Design.** The sample uses a strong red top bar, light-grey canvas, a plain heading **Test names**, grey pending rows, and a red circular scan FAB with an open-lock icon. During a scan the FAB hides, a custom red progress view runs, and rows resolve one by one with green checks or red crosses (the animation advances roughly every 50 ms). Completion changes the whole screen to a brown beer finish with bubbles, a large distressed **ROOTED*** watermark and the footnote “it’s an indication that the device ‘might’ be rooted.” That disclaimer is the design’s most important sentence: results are indicators, not proof.

**Strengths.** Sequential arrival tells the user what is happening and makes the scan feel inspectable rather than an opaque spinner. Icon plus label avoids relying on colour alone. The final state has personality and clearly states uncertainty. The library facade is also a good model for separating detectors from presentation.

**Cautions for RootMyPoco.** The beer finish is intentionally loud and alarming; a temporary-root tool that succeeds through its own exploit should feel calm, precise and safe. Do not copy the art or equate “no red result” with a secure device. We can use staggered resolution for real independent checks, but never fake progress or map our own verified child to “root compromise.”

### 2.4 SPIC — grouped results, request settings and raw payloads

**How it works.** Kotlin Compose app with four bottom destinations: Play Integrity, SafetyNet (now deprecated), Settings and About. `AttestationCallPlayIntegrity.kt` uses `IntegrityManager` and `requestIntegrityToken(IntegrityTokenRequest.builder().setNonce(nonce))`. The response is JWE/JWS handled with jose4j for local or server-side verification; nonce creation and verdict verification can be chosen as local, server or Google-backed options. The README warns that local verification is for testing and production should verify on a backend.

**Design.** Material 2 purple/teal palette (`#BB86FC`, `#6200EE`, `#3700B3`, `#03DAC5`) with light/dark/system support. The top **Request Settings** card exposes segmented nonce and verification choices with help icons. A large outlined **Make Play Integrity Request** button sits below. The result card groups outcomes into Device Integrity (device recognition), App Integrity (app recognition, licensing), Account Details and Request Details (nonce, package, timestamp and more). Every row has a tri-state icon and human-readable text. A `</> Raw JSON` action opens a modal with copy and OK controls.

**Strengths.** The hierarchy mirrors the real trust questions: device, app, account, request. Expert material is collapsed but available. Nonce/verdict options have explanations. Unknown is visibly different from fail. The raw-payload viewer is a model for inspectability.

**Cautions for RootMyPoco.** Play Integrity requires Google Play services, a linked Cloud/Play Console project and, for production trust, a backend. SPIC’s local Google-key mode is a testing convenience, not an architecture we can ship without credentials. RootMyPoco currently has no INTERNET permission and no server. The mockup must show the honest absence of verdicts, not hardcoded passes or a copied Cloud project.

### 2.5 Play Integrity API Checker (1nikolas) — four verdicts, tri-state honesty, actionable errors

**How it works.** Classic Java/XML app (`MainActivity.java`, 471 lines) using Material Components, ConstraintLayout, OkHttp and the Play Integrity library. Tapping Check resets all four verdicts to unknown, shows loading, creates `IntegrityManager`, requests a token with a random 50-character alphanumeric nonce, then sends it to a configured backend at `/api/check?token=…`. It parses `deviceIntegrity.deviceRecognitionVerdict` from the JSON and maps values to icons. Error callbacks map Play Integrity error codes to name, reason and solution dialogs.

**Design.** A Material toolbar above four large, vertically spaced verdict rows with icons and labels `MEETS_BASIC_INTEGRITY`, `MEETS_DEVICE_INTEGRITY`, `MEETS_STRONG_INTEGRITY` and `MEETS_VIRTUAL_INTEGRITY`. An outlined Check button sits at the bottom. Unknown, pass and fail have distinct tri-state icons; the virtual row is hidden when the response does not include it. A menu exposes the raw response with Copy. The README screenshot is a **Play Console device-integrity label editor**, not a screenshot of the app UI.

**Strengths.** One screen, four plain verdict rows, unknown clearly before/without a response. Errors are not just red icons; they explain what to do. Raw response remains reachable.

**Cautions for RootMyPoco.** This app is a diagnostic checker, not a template for production enforcement. Its parser uses substring tests such as `integrity.contains("MEETS_STRONG_INTEGRITY")`; that is fine for a visual checker but **never** acceptable as proof in RootMyPoco. A real verifier must validate Google’s signature, nonce, package name, request hash/timestamp and expected verdicts. The README itself warns that sending the whole JSON to the app is not the right API design and that sideloaded apps may not receive BASIC/STRONG. RootMyPoco should never claim a Play verdict it did not cryptographically verify through a trusted backend.

## 3. Cross-project lessons

| Theme | Best reference | RootMyPoco rule |
|---|---|---|
| Headline then evidence on demand | Advanced Root Checker | Every non-trivial row explains **what was observed, how, why it matters, and its scope/limit**. |
| Separate questions, not one badge | FOSS Root Checker, SPIC | Keep *trace scan*, *this native root run*, *hardware attestation* and *Google Play verdicts* distinct. |
| Results arrive progressively | RootBeer | Run independent read-only checks concurrently; reveal each result when it truly completes. Respect reduced motion. |
| Tri-state is not enough by itself | SPIC, 1nikolas | Use explicit labels: `VERIFIED`, `CLEAR`, `FLAGGED`, `INFO`, `NOT CHECKED`, `NOT CONFIGURED`, `RESTRICTED`, `STALE`. |
| Raw evidence is inspectable | SPIC, 1nikolas | Raw JSON/trace sheet with copy; always mark illustrative or unverified data. Never present an unsigned client-side blob as a Google verdict. |
| Calm, plain-language guidance | FOSS Root Checker, 1nikolas errors | Explain the next action or missing prerequisite; avoid alarmist red for expected temporary-root state. |
| Play is optional and backend-gated | Both Play projects | Current honest state remains `NOT CONFIGURED / NOT CHECKED`. No INTERNET permission just to display a badge. |

## 4. RootMyPoco-specific trust model

These constraints drive the designs more than visual taste:

1. **Root is temporary and memory-only.** The verified native child reaches uid 0/full effective capabilities with `ROOT_APP_OK` and zero return codes. No persistent `su` is installed; a reboot restores stock. A traditional checker can report “no root artifacts” even during a successful RootMyPoco run.
2. **Our own artifacts are expected.** SELinux may be permissive during the native path, and the root child runs in `u:r:kernel:s0`. These are scoped to RootMyPoco’s verified child, not generic evidence of compromise. Label them *ours — this run only*.
3. **Absence is a clue, not proof.** A finite path/property scan can miss renamed binaries, hidden mounts or kernel implants. Use `CLEAR`/“no match observed”, not “device is clean”. Do not invent a security score that looks like a probability.
4. **Hardware evidence is local and real; Play is not configured.** Alpha9 verified a fresh AndroidKeyStore EC key’s TEE attestation chain and challenge on-device. That is separate from Play Integrity. Alpha10 has no backend client and no INTERNET permission; Play rows must remain unvalued.
5. **Failure is data too.** Weak-sample fail-closed runs, interrupted journals and nonzero return codes are never root. History should preserve that distinction instead of collapsing everything into pass/fail.

## 5. How to implement these ideas in the existing app

No Android production code was changed for this design study. The following is the proposed path for the existing Compose controller (`android/app/src/main/java/com/rootmypoco/munch/`).

### A. Introduce an evidence model separate from the run result

Add a small presentation/domain layer, e.g. `EvidenceModels.kt`, used by `OfflineChecks`, `KeyAttestation` and UI. An outcome and its importance are different fields:

- `VERIFIED` — direct positive proof from the trusted mechanism (attested key/chain/challenge, verified native child).
- `CLEAR` — the finite observation matched nothing (su paths/properties). Scope text must say what was searched.
- `FLAGGED` — unexpected artifact or state found. Reserve for real anomalies, not RootMyPoco’s own child.
- `INFO` — context/provenance (kernel identity, boot time, patch level) that is neither safe nor unsafe by itself.
- `NOT_CHECKED` / `NOT_CONFIGURED` / `RESTRICTED` — unavailable, missing backend/credentials, or permission denied. Never fold into `CLEAR`.
- `STALE` — evidence belongs to an earlier boot/run; history records need a boot fingerprint/ID and timestamp.

Each `EvidenceRecord` should carry id, title, category, outcome, importance/confidence, one-line summary, how observed, what it means, explicit scope/limitation, timestamp, and optional raw text/JSON. Keep reliability telemetry (`ReliabilityStats`, pending journal) separate from device-security evidence.

### B. Upgrade the Checks screen to evidence-first rows

The lowest-risk first implementation is the **Safety Scorecard** pattern inside the existing M3 Bloom shell: a compact summary (counts of verified/clear/flagged/unvaluated, not a risk score), then expandable rows. Opening a row reveals structured evidence and the explanation. Start with the seven existing read-only checks; map current results to the new states and rename overclaiming labels. The summary can say “No persistent root artifacts observed” plus explicit “Play Integrity not checked” rather than “device clean.”

Next, expand read-only coverage with original Kotlin code in `OfflineChecks.kt`: `su`/Magisk/BusyBox path checks; mount parsing that treats read-only overlays as expected; SELinux mode; verified-boot/lock/dm-verity properties; key attestation; and native-session markers. Package-manager checks for known root managers should be optional and minimal: Android 11+ package visibility requires explicit `<queries>` or broad permissions, which conflicts with a small privacy-first tool. If added, state that the list is incomplete and do not request broad package access casually. Avoid native/JNI anti-tamper or debugger detection in the first pass; it adds ABI and reliability cost without answering RootMyPoco’s central question.

### C. Make attestation and raw evidence genuinely inspectable

`KeyAttestation.kt` / `KeyAttestationProbe.kt` already parse and verify the TEE chain. Surface more of what is already available: security level (TEE/StrongBox/software), chain-signature result, challenge binding, verified-boot state, device-locked state, attestation version and patch levels. Offer a local raw-record sheet with copy. Label the payload as a RootMyPoco-derived record, not a Google verdict. Any certificate/serial detail stays on-device and should be redactable before sharing.

### D. Run checks progressively and truthfully

Use coroutines on `Dispatchers.IO` per independent check, emitting `Running → result` as each completes. The UI may stagger row reveals only as fast as real completions arrive; never use a timer to fabricate success. Animate the Bloom emblem while work is active and settle it upright on completion. Honour reduced motion and low-power states. Provide cancellation/timeout semantics. The existing root-session watchdog and history rules remain unchanged.

### E. Add a dedicated Integrity screen using the Integrity Passport pattern

Keep two tabs or sections with clear provenance:

- **This device:** local hardware attestation, boot-chain policy and verified temporary session evidence. Show scope and let the user inspect raw records.
- **Google Play:** four rows — Device, Strong, App, Account/request — mapped from real server-verified results when a backend exists. Until then show `NOT CHECKED` with the missing prerequisites. Error states should explain the exact next action.

If Play is implemented later, it is a separate architecture project: a Play-distributed build linked to Play Console and a Google Cloud project with the Play Integrity API enabled; a trusted backend that handles Google credentials; cryptographic random nonces (not `Math.random()`); TLS; server-side JWS/JWE verification and binding to nonce, package, request hash and timestamp; then a minimal yes/no/structured verdict back to the client. The client must not trust a raw blob or substring-match a verdict. RootMyPoco should remain fully useful offline without this optional service.

### F. Turn History into a scoped run dossier

Use the **Field Notes** idea for run details: boot ID/time, preflight, reliability gate, native child proof, allowlisted root actions and shutdown. Clearly mark RootMyPoco’s root events as expected. Keep failed/interrupted attempts visible with their explanation. When the boot ID changes, mark old device-state evidence `STALE`. Copy/export should include a disclaimer and be easy to redact.

### G. Test the behaviour that builds trust

Add JVM tests for outcome mapping, especially `RESTRICTED ≠ CLEAR`, `NOT_CONFIGURED ≠ CLEAR`, stale history, and expected-own-root markers. Parser tests already cover weak-sample fail-closed output; surface that as a clear failed run. UI tests should verify text labels accompany colour/icons, accordions expose state, reduced motion still reveals results, and no Play row can become green without a verified response object.

## 6. The six original mockups

All six are live, interactive HTML at [the hosted gallery](https://skyzea1.github.io/poco-f4-nobl-root/checkers/). They share a 430 × 880 phone canvas for fair layout comparison but differ in information architecture, not just colour.

| # | Study | Layout / hierarchy | Ideas adopted | Best fit in RootMyPoco |
|---|---|---|---|---|
| 01 | [Safety Scorecard](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#safety-scorecard) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/01-safety-scorecard.png) | Dark teal instrument → ring summary → tabs → single-open evidence accordion → legend | Advanced Root Checker’s evidence-first rows, severity/explanation; calm calibrated summary | Evolution of the existing Checks tab with least disruption |
| 02 | [Split Proof](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#split-proof) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/02-split-proof.png) | Near-black centred stage → original morphing Bloom emblem → two large split actions → live terminal → two guide tiles → floating dock | FOSS Root Checker’s expressive stateful emblem and separate artifact scan vs live proof; original artwork/motion | Primary root-check flow / future Home start screen |
| 03 | [Bloom Scan](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#bloom-scan) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/03-bloom-scan.png) | Coral header → blooming completion gauge → resolved checklist → rubber-stamp verdict → replay FAB | RootBeer’s results arriving in sequence, softened into a warm, non-alarming completion state; explicit asterisk disclaimer | Optional expressive theme, onboarding or demo mode; most playful direction |
| 04 | [Evidence Board](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#evidence-board) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/04-evidence-board.png) | Graphite acid-lime rail → four stat counters → grouped observation/reading/state matrix → docked inspector | Advanced evidence + SPIC/1nikolas tri-state scope; dense master-detail for expert users | Expert/forensic mode or tablet layout |
| 05 | [Integrity Passport](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#integrity-passport) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/05-integrity-passport.png) | Aubergine atmosphere → serif headline → This device / Google Play tabs → cream paper record with layered verdict rows → raw JSON sheet | SPIC grouped result/raw modal + 1nikolas plain verdict rows; honest `NOT CHECKED` for Play | The Integrity screen, especially separating local hardware facts from future Play verdicts |
| 06 | [Field Notes](https://skyzea1.github.io/poco-f4-nobl-root/checkers/#field-notes) · [PNG](https://skyzea1.github.io/poco-f4-nobl-root/checkers/previews/06-field-notes.png) | Ruled parchment notebook → oxblood spine → specimen stamp → timestamped editorial timeline → attached dark trace slip | RootBeer progressive reveal + Advanced forensic explanations; editorial narrative for a run | Run detail / History dossier, with Replay run showing ordered provenance |

### What is interactive

- **01:** open any of six evidence cards; only one expands at a time; explanations and raw observations update.
- **02:** press *Search traces* or *Verify live root* to replay two distinct terminal narratives. Trace absence explicitly says it is not proof.
- **03:** press the coral replay FAB to reset the gauge, resolve rows in sequence and restamp the verdict.
- **04:** select any of ten signals; the inspector updates with the exact reading, how it was obtained, its scope and a raw evidence line. Selecting *System mounts* shows the read-only-overlay exception.
- **05:** switch between *This device* and *Google Play*. Play shows four `NOT CHECKED` rows and the missing backend prerequisites. *View raw record* opens a labelled illustrative JSON sheet with copy/close. On-device raw JSON also contains `google_play.state = NOT_CONFIGURED`.
- **06:** press *Replay run* to hide and progressively reveal the five events and final seal. *Copy trace* copies the attached sample trace.

**Honesty guardrail:** every screen says illustrative/not your device or carries an explicit `ILLUSTRATIVE` marker. The samples are plausible, not readings from the user’s phone. Play Integrity is never shown as passed. The root-session sample is clearly marked *ours — this run only*, and absence of artifacts is never equated with proof of cleanliness.

### Suggested adoption order

1. **Now, low risk:** evidence model + Safety Scorecard-style expandable Checks in the existing M3 Bloom shell; clearer outcome vocabulary; own-session distinction; stale history; raw-record copy.
2. **Next:** Split Proof as the primary verification flow if the team wants the Bloom emblem to carry more state; Integrity Passport for the existing Integrity screen; Field Notes for run detail/history.
3. **Optional:** Evidence Board as an expert/tablet view; Bloom Scan as an optional expressive skin; a backend-gated Google Play tab only after a real verifier exists.

## 7. Verification of the mockups

The gallery is static, offline HTML with no external requests, fonts, libraries or trackers. A headless Chromium QA pass is defined in [`verify.mjs`](designs/checkers/qa/verify.mjs) and runs in the existing cloud [design workflow](../.github/workflows/design-qa.yml). It checks all six phones at 430 × 880, verifies no visible default text is clipped or escapes its frame, exercises every interaction above, parses the raw JSON to confirm illustrative/unconfigured flags, asserts Play rows stay `NOT CHECKED`, and fails on any browser error. Screenshots and `report.json` are uploaded as workflow artifacts; the six default PNG previews are copied to the hosted gallery under `/checkers/previews/`.

**Latest successful cloud run:** [design QA and Pages deployment 52003524909](https://github.com/skyzea1/poco-f4-nobl-root/actions/runs/52003524909) — all nine checker QA checks passed, including the final Bloom Scan status-bar contrast adjustment. All six hosted previews and static assets returned HTTP 200 after deployment.

*No phone was touched, no native payload was run, and no Android APK was built or changed for this study.*
