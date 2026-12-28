# RootMyPoco — Material 3 & M3 Expressive Complete Redesign

**Version:** `0.4.0-alpha.10` (versionCode 23)  
**Branch:** Merged to `main` (PR #1 `a058796`, updated through `v0.4.0-alpha.8`)  
**Build & Verification:** 100% cloud-only (GitHub Codespaces + Blood Browser + GitHub Actions).

**Post-redesign releases (2026-12-28):** alpha.4 defaulted all 5 optional diagnostics ON; alpha.5 raised the anchor gate to 4×; alpha.6 made the gate adaptive (read-only re-sample) and moved the boot-marker commit to after the first real kernel write; alpha.7 made anchor acceptance proportional (`best >= 0.5 * samples`) with cross-sample agreement (≥2 of 3 at ≥3×, hard floor 3×); alpha.8 added per-run connection type (`USB` / `Wireless` / `USB + Wireless`) to History and mirrored history to `/data/local/tmp/rootmypoco-history.json` so updates no longer wipe it; alpha.9 added optional GitHub history sync (Settings → GitHub history sync, fine-grained token, auto-upload after each run to `history/device-history.json`; `INTERNET` is declared for this opt-in sync only); alpha.10 added the top-bar in-app long screenshot (full scroll content saved to `Pictures/RootMyPoco/`).

## Consolidation Blueprint (7 Screens → 4 Canonical Destinations)

| Destination | Replaces | Canonical Scope | Adaptive Wide Layout (`>= 840dp`) |
|---|---|---|---|
| **Session** | Home + Live + Recovery | Device/session hero, Shizuku grant CTA, collapsible **Optional root-child diagnostics** (5 allowlisted read-only toggles, none required for core verification) & returned `[session-cmd]` evidence, 6-phase timeline (`OUR PATH` on Stage 1), live field-notes terminal, and modal **Recovery Report** sheet. | Two-pane supporting layout (hero & actions left, timeline & terminal right). |
| **Diagnostics** | Checks + Integrity (+ removed duplicate Settings Integrity card) | Unified offline security & hardware proof: auto-running 7 expandable offline checks (`Observed`/`How`/`Scope`/`Raw`/`Tags`), live AndroidKeyStore TEE attestation with icon-first verdict rows + `Raw JSON result` modal dialog, and SPIC + Play Integrity API Checker `Play Integrity Result` card with local HTTPS server configuration (`no INTERNET permission`). | Dual-pane side-by-side (Offline Checks left, Hardware & Play Integrity right); M3 `PrimaryTabRow` on `< 840dp`. |
| **History** | History | Observed local reliability metrics (`RECORDED` / `VERIFIED` / `INTERRUPTED*` single-line) + honest small-sample disclaimer, selectable saved runs, featured verified proof chips (`uid 0`, `clean gid`, `full caps`, `ROOT_APP_OK`, `AUTO_RC=0`, `NATIVE_RC=0`), durable trace viewer, Copy, and Clear confirmation dialog. | Canonical List-Detail pane on `>= 600dp`. |
| **Settings** | Settings | M3 `SingleChoiceSegmentedButtonRow` (`System`/`Light`/`Dark`), Material You Dynamic Color `Switch`, safeguarded switches (interactive `Live log polling · 1200 ms`), 6-cell Payload & Build identity grid, and manual GitHub releases link. | Two-column structured grid on `>= 840dp`. |

## Key M3 & M3 Expressive Guarantees

- **Single Adaptive Root `Scaffold` (`M3Scaffold.kt`):** Edge-to-edge enabled via `enableEdgeToEdge()`, reactive light/dark system bars, strict safe-drawing insets, zero component overlap.
- **Adaptive Window Size Classes (`M3Navigation.kt`):**
  - `Compact (< 600dp)`: Bottom M3 `NavigationBar` + docked `ExtendedFloatingActionButton`.
  - `Medium (600–839dp)`: Collapsed leading `NavigationRail` + header `FloatingActionButton`.
  - `Expanded+ (>= 840dp)`: Expanded leading M3 Expressive `NavigationRail` with smooth collapse/expand toggle + header `ExtendedFloatingActionButton`.
- **Single-Source Action & Feedback Discipline:**
  - One global `TopAppBar` with auto-focused (`FocusRequester`) cross-destination Search trigger and contextual Diagnostics Refresh button (`↻`).
  - One canonical `ExtendedFAB` for Run root / Reboot.
  - One root `SnackbarHost`, nav icon `Badge` indicators, and `AlertDialog` / `ModalBottomSheet` dialogs.
- **Tonal Surface Hierarchy & Dynamic Color (`M3Theme.kt`):** Full 5-tier `surfaceContainerLowest`..`surfaceContainerHighest` color roles, Material You `dynamicDarkColorScheme`/`dynamicLightColorScheme` on Android 13+ (API 33+), plus M3 Expressive Violet fallback palette.
- **Honest Offline & Integrity Rules:** Hardware Key Attestation auto-runs on launch; Offline Checks auto-run once Shizuku permission is granted. Users can save/validate their own HTTPS Play Integrity verification server URL locally (`PlayIntegrityServerConfig`), while the offline APK declares zero `INTERNET` permission and never fabricates `PASS`.

## Wireless Usage (Without USB)

1. **Standalone phone-only mode (no PC):** Connect to Wi-Fi → enable **Developer options → Wireless debugging** → pair Shizuku once via the 6-digit pairing code → tap **Start** inside Shizuku (repeat after each reboot) → use RootMyPoco directly on-device.
2. **Optional wireless ADB from PC:** Connect PC and phone to the same Wi-Fi → `adb pair <IP>:<PAIR_PORT> <CODE>` once → `adb connect <IP>:<PORT>` (port changes after each reboot).

## Cloud & On-Device Verification Evidence

- **Cloud QA:** `.github/workflows/m3-redesign-qa.yml` runs Blood Browser across 8 viewport/theme checks (`360×800`, `768×1024`, `1440×900`, `1600×900`, Light & Dark) plus Headless Chromium parity checks.
- **Android Build & Tests:** `.github/workflows/build-munch-app.yml` runs **33 JVM unit tests**, assembles APK, verifies `munch-stamp` SHA-256 `f53e5737…fc8c308`, confirms zero `INTERNET` permission, and verifies persistent signing (`6a4a3181…fa0d`).
- **On-Device POCO F4 (`e4c17935`):**
  - Signed `v0.4.0-alpha.1` (`74be0941…e5cc`) and `v0.4.0-alpha.2` (`05189ea9…518b`) installed in place over `alpha12` preserving all 8 local run records with zero crashes.
  - Verified live: Dark & Light edge-to-edge themes, 4-tab `NavigationBar`, auto-focused Global Search → `Hardware & Play`, SPIC-style `Raw JSON result` dialog + Copy `Snackbar`, expandable offline checks (`5/7 CLEAR`), single-line History metrics, and `RecoveryReportSheet`.
  - App-driven `v0.4.0-alpha.2` trial on boot `f6ee366a-…` validated the full controller flow through fail-closed `perf mmap errno=12` (`NATIVE_RC=20`, zero kernel writes, `SELinux=Enforcing`). Verified-only UI states still require a fresh-boot run that reaches `ROOT_APP_OK`; Alpha9 remains the latest verified-root session on-device.
