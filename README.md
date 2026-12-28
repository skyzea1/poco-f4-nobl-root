# RootMyPoco — POCO F4 research project

A research project exploring temporary, memory-only rooting of the user's own
**POCO F4 (munch)** on its locked bootloader. The work targets the specific
HyperOS V816.0.12.0 firmware and kernel `4.19.157-perf-g1f9b135a6fcc`.

> **Current status: temporary in-memory root verified on munch.** The three-stage
> chain sets SELinux permissive and replaces both credential pointers, producing a
> working root child with uid/euid 0 and full capabilities. Root is lost on reboot;
> no partition or boot image is modified. Matched fork children now repair the
> collateral gid/suid corruption before executing commands, producing clean uid/gid 0.

> **Android app status (2026-12-28):** **`v0.4.0-alpha.10`** (`versionCode 23`) in `android/` is the current **Material 3 & M3 Expressive** 4-destination adaptive controller (**Session**, **Diagnostics**, **History**, **Settings**) with a single edge-to-edge root `Scaffold`, Material You Dynamic Color, unified TopAppBar search (`FocusRequester` auto-focus), single canonical `ExtendedFAB`, `SnackbarHost`, collapsible optional root-child diagnostics (all 5 default ON), modal `RecoveryReportSheet`, SPIC / Play Integrity API Checker verdict layouts, `Raw JSON result` dialog and local HTTPS verification server configuration (zero `INTERNET` permission; `PASS` is never fabricated). Since alpha.4: the native payload gained an **adaptive KASLR anchor gate** — a single sample is trusted at ≥5× with `best ≥ 0.5 × samples`; 3×–5× is re-sampled read-only up to two more times; ≥2 of 3 samples returning the same slide are accepted at ≥3×; hard floor 3× (alpha.6–alpha.7) — and the per-boot marker is written only after a real kernel write. **History** now records the active connection type (`USB`, `Wireless`, `USB + Wireless`) per run and mirrors the archive to `/data/local/tmp/rootmypoco-history.json` so updates/reinstalls no longer wipe it (alpha.8). alpha.9 adds optional **GitHub history sync**: a Settings card (toggle + fine-grained token) uploads the archive to `history/device-history.json` after each run so it stays available on GitHub even if the local copy is deleted. alpha.10 adds an in-app **long screenshot** (top-bar camera action) that captures the full scroll content of a screen to `Pictures/RootMyPoco/`, working around HyperOS disabling its own scroll screenshot for Compose apps. Fresh-boot trials on alpha.7: **3 verified root sessions, 2 fail-closed refusals, 1 stage-1 kernel panic** (details in `ROADMAP.md` Phase 2.4 and `CHANGELOG.md`). **33 JVM unit tests** across 9 classes plus Blood Browser + Chromium UI QA run in GitHub Actions; see [`docs/M3-EXPRESSIVE-REDESIGN.md`](docs/M3-EXPRESSIVE-REDESIGN.md).

## Project goals

- Explore whether CVE-2026-43499 can provide temporary root without unlocking the
  bootloader or wiping data.
- Keep every experiment auditable, reversible where possible, and specific to the
  exact firmware/build.
- Build and process only in **GitHub Actions or GitHub Codespaces**; the connected
  phone is used only as the ADB test target.
- Never present an unverified maintainer claim or a partial stage as working root.

## Repository layout

| Path | What it contains |
|---|---|
| `ghostlock/` | Exploit research source, target headers, and the newer munch stack-stamping port. |
| `ghostlock/munch_stamp/` | Active munch-specific port and its validation notes. |
| `ghostlock/probes/` | Read-only diagnostic probes built through Actions. |
| `android/` | Compose + Shizuku controller MVP, bundled native payload, and remote APK build notes. |
| `firmware/` | Supplied munch kernel image/config and offset notes used for offline analysis. |
| `kernelsu/` | KernelSU module artifact and integration notes; late-load is not yet validated. |
| `pc-tool/` | Earlier host-side utility; its original fastboot route is ineffective on this firmware. |
| `tools/` | Offset extraction, kernel build helpers, and munch porting utilities. |
| `docs/` | Research, plans, test instructions, policies, and dated handoff notes. |
| `.github/workflows/` | Remote GitHub Actions builds for probes and payloads. |

## Documentation index

Every Markdown file is listed below. Technical details, historical logs, and commands
live in these documents; this README stays a short overview and map.

### 1. Core project documentation

- [`README.md`](README.md) — project overview and this documentation index.
- [`CHANGELOG.md`](CHANGELOG.md) — dated milestones, verified root result, and known limitations.
- [`ARCHITECTURE.md`](ARCHITECTURE.md) — high-level stages, components, and build/trust boundaries.
- [`ROADMAP.md`](ROADMAP.md) — completed work and next hardening/usability milestones.
- [`FAQ.md`](FAQ.md) — common questions about scope, permanence, gid warning, and integrations.

### 2. Current status, handoff, and build policy

- [`ghostlock/munch_stamp/README.md`](ghostlock/munch_stamp/README.md) — active port, device evidence, verified root result, and remaining limitations.
- [`docs/SESSION-2026-12-22-RESEARCH-HANDOFF.md`](docs/SESSION-2026-12-22-RESEARCH-HANDOFF.md) — dated research handoff and pivot from pselect to stack stamping.
- [`docs/BUILD-ENVIRONMENT-POLICY.md`](docs/BUILD-ENVIRONMENT-POLICY.md) — remote-only rule: GitHub Actions/Codespaces, no WSL or local builds.

### 3. Research and porting

- [`ghostlock/README.md`](ghostlock/README.md) — original GhostLock research source overview and safety notes.
- [`docs/PORTING-F4.md`](docs/PORTING-F4.md) — munch porting notes and geometry.
- [`docs/SLIDE-DERIVATION-PLAN.md`](docs/SLIDE-DERIVATION-PLAN.md) — derivation plan for munch-specific addresses.
- [`docs/GITHUB-REPO-INDEX.md`](docs/GITHUB-REPO-INDEX.md) — catalog of upstream and sibling-device references.
- [`docs/research.md`](docs/research.md) — background research notes.
- [`docs/ghostlock-app-evaluation.md`](docs/ghostlock-app-evaluation.md) — evaluation of the one-tap app model.
- [`tools/munch_port/PATCH_LIST.md`](tools/munch_port/PATCH_LIST.md) — porting patch inventory.

### 4. Testing and device handoff

- [`docs/STAGED-ADB-TEST-KIT.md`](docs/STAGED-ADB-TEST-KIT.md) — staged diagnostic kit and safety gates.
- [`docs/ADB-HANDOFF.md`](docs/ADB-HANDOFF.md) — earlier ADB handoff notes; historical context only.
- [`docs/NEXT-STAGE-PLAN.md`](docs/NEXT-STAGE-PLAN.md) — earlier next-stage plan; historical context only.

### 5. Integrations and tooling

- [`android/README.md`](android/README.md) — Android controller MVP scope, payload hash, build, and device-validation status.
- [`kernelsu/README.md`](kernelsu/README.md) — KernelSU module build and late-load notes.
- [`pc-tool/README.md`](pc-tool/README.md) — earlier PC utility and why its original fastboot route does not work on this firmware.

### 6. Contributing, security, and support

- [`CONTRIBUTING.md`](CONTRIBUTING.md) — contribution and evidence standards.
- [`SECURITY.md`](SECURITY.md) — private reporting guidance and safety expectations.
- [`SUPPORT.md`](SUPPORT.md) — where to ask for help in this private repository.

### 7. Legal, attribution, and credits

- [`LICENSE`](LICENSE) — Apache License 2.0 text (not Markdown; listed for completeness).
- [`AUTHORS.md`](AUTHORS.md) — project maintainer, contributors, and upstream credit pointer.
- [`NOTICE.md`](NOTICE.md) — third-party attribution and licensing notes.

### 8. AI-agent instructions and GitHub templates

- [`AGENTS.md`](AGENTS.md) — build, safety, evidence, and documentation rules for coding agents.
- [`docs/AI-REVIEW-LOG.md`](docs/AI-REVIEW-LOG.md) — record of Codex/subagent reviews, refusals, and the DSH questioning skill.
- [`docs/ROOT-MY-GALAXY-PIXEL-NOTES.md`](docs/ROOT-MY-GALAXY-PIXEL-NOTES.md) — verification notes on the supplied Google Search export about Root My Galaxy, Root My Pixel, UniRoot-Next, JingMatrix pixel-ksu-root and NebuSec CyberMeowfia: confirmed metadata, corrections (GhostLock is a futex stack-UAF; current Root My Pixel description also names CVE-2026-98260), unverified AI claims, and relation to RootMyPoco.
- [`docs/INTEGRITY-CHECKER-RESEARCH.md`](docs/INTEGRITY-CHECKER-RESEARCH.md) — root-checker, Key Attestation, and Play Integrity feasibility/licensing review.
- [`docs/APP-DESIGN-PROPOSALS.md`](docs/APP-DESIGN-PROPOSALS.md) — nine genuinely different UI directions in an [interactive HTML review](docs/designs/html/index.html), also **[hosted on GitHub Pages](https://skyzea1.github.io/poco-f4-nobl-root/)** with custom comparison selection, an autosaving seven-step My Mix studio, the user-selected standardized Final Edition, and Final Themes: Liquid Glass, M3 Bloom and Soft Clay as appearance-only dark/light skins over the frozen seven-screen Final Edition layout.
- [`docs/CHECKER-APP-RESEARCH.md`](docs/CHECKER-APP-RESEARCH.md) — deep source/design review of three root checkers and two Play Integrity checkers, licensing boundaries, and how their best ideas are applied **inside the existing M3 Bloom app** and implemented in alpha11 — with an interactive full-length [applied gallery](docs/designs/checkers/index.html), also **[hosted on GitHub Pages](https://skyzea1.github.io/poco-f4-nobl-root/checkers/)**, showing every bottom tab plus Integrity and Recovery; the Integrity screen now includes the final SPIC/Play Integrity API Checker result patterns with an honest not-configured default and a clearly labelled illustrative future-backend preview.
- [`docs/PLAYSTORE-CHECKER-RECREATIONS.md`](docs/PLAYSTORE-CHECKER-RECREATIONS.md) — all **22 unique Google Play screenshots** from SPIC, Play Integrity API Checker and Advanced Root Checker, rebuilt as interactive HTML for every tab/state (SPIC 4 tabs · PI Checker 4 verdict states · Advanced Root Checker 5 tabs), with all original photos in the **[hosted Play Store photo gallery](https://skyzea1.github.io/poco-f4-nobl-root/playstore/)**.
- [`docs/SCREEN-COMPARISON.md`](docs/SCREEN-COMPARISON.md) — side-by-side comparison of the **alpha10 baseline** versus the **new applied design**, now implemented for current-build features in alpha11, for all seven screens, with rendered heights, changed/unchanged notes and an interactive **[before/after gallery](https://skyzea1.github.io/poco-f4-nobl-root/compare/)**.
- [`docs/M3-BLOOM-CONTROLLER.md`](docs/M3-BLOOM-CONTROLLER.md) — M3 Bloom controller alpha12: evidence-first Compose UI, on-device Integrity/Checks/Settings/History observations, alpha11 watchdog recovery and two native reliability failures; alpha9 remains the latest verified-root/attestation evidence, with remaining phone-validation work recorded.
- [docs/M3-EXPRESSIVE-REDESIGN.md](docs/M3-EXPRESSIVE-REDESIGN.md) — Material 3 & M3 Expressive 4-destination redesign, adaptive Scaffold, and Blood Browser verification.
- [`.github/copilot-instructions.md`](.github/copilot-instructions.md) — short GitHub Copilot guidance.
- [`.github/PULL_REQUEST_TEMPLATE.md`](.github/PULL_REQUEST_TEMPLATE.md) — pull request safety and docs checklist.
- [`.github/ISSUE_TEMPLATE/bug_report.md`](.github/ISSUE_TEMPLATE/bug_report.md) — reproducible problem template.
- [`.github/ISSUE_TEMPLATE/feature_request.md`](.github/ISSUE_TEMPLATE/feature_request.md) — scoped improvement/research request template.

> Governance, code-of-conduct, maintainer-roster, and public-profile README files are
> intentionally omitted because this is a private, single-maintainer research repo.

## Verified progress at a glance

- Remote builds work through GitHub Actions.
- Munch KASLR slide and current-task leaks have been observed and repeated on-device.
- Runtime stack geometry has been measured and matches the static analysis.
- A controlled kernel write has been confirmed by changing SELinux from Enforcing to Permissive on the same boot.
- Credential replacement and a working uid-0 shell child have been verified on a clean boot; see the current port notes for exact evidence and limitations.
- A controlled native root-session helper now executes staged shell commands as uid 0 and exits cleanly on `exit`/EOF; matched fork children repair the collateral gid/suid before commands run.
- The Android controller is at **`v0.4.0-alpha.10`** (`versionCode 23`, Material 3 & M3 Expressive 4-destination adaptive redesign): 33 JVM unit tests, optional GitHub history sync, in-app long screenshot, cloud Blood Browser + Chromium QA (`.github/workflows/m3-redesign-qa.yml`), SPIC/PIChecker Integrity layout with local server configuration, adaptive KASLR anchor gate (agreement-based acceptance, hard floor 3x) and per-run connection type + durable history mirror. Alpha.7 fresh-boot trials: 3 verified root sessions (`uid=0(root)`, `CapEff=0000003fffffffff`, `ROOT_APP_OK`, clean `session-shutdown`), 2 fail-closed refusals (zero writes, boot retryable), 1 stage-1 kernel panic (boot `082d842c`).
- A unified `auto` orchestrator now runs preflight, all three stages, and root-session handoff in one command with fail-closed dirty-boot refusal.

## Contributing and documentation rules

1. Keep this README concise; put technical detail in the appropriate document above.
2. Record device-observed results separately from static analysis or upstream claims.
3. Add new Markdown files to this index in the most relevant category.
4. Never commit credentials, private signing keys, or personal device data.
5. Use only remote GitHub builds/processing; do not use WSL or local compilation on the user's PC.
