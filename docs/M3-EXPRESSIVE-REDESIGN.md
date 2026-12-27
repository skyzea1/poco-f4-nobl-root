# RootMyPoco — Material 3 & M3 Expressive Complete Redesign

**Version:** `0.4.0-alpha.1` (versionCode 14)  
**Branch:** `feat/material-3-redesign`  
**Build & Verification:** 100% cloud-only (GitHub Codespaces + Blood Browser + GitHub Actions).

## Consolidation Blueprint (7 Screens -> 4 Canonical Destinations)

| Destination | Replaces | Canonical Scope | Adaptive Wide Layout (`>= 840dp`) |
|---|---|---|---|
| **Session** | Home + Live + Recovery | Device/session hero, Shizuku grant CTA, allowlisted root-session actions & returned evidence, 6-phase timeline (`OUR PATH` on Stage 1), live field-notes terminal, and modal **Recovery Report** sheet. | Two-pane supporting layout (hero & actions left, timeline & terminal right). |
| **Diagnostics** | Checks + Integrity (+ removed duplicate Settings Integrity card) | Unified offline security & hardware proof: 7 expandable offline checks (`Observed`/`How`/`Scope`/`Raw`/`Tags`), 8-cell hardware & live AndroidKeyStore TEE attestation grid, expandable Raw Attestation Record JSON, and honest `Play Integrity · Not configured` card (4 `NOT CHECKED` rows). | Dual-pane side-by-side (Offline Checks left, Hardware & Play Integrity right); M3 `PrimaryTabRow` on `< 840dp`. |
| **History** | History | Observed local reliability metrics + honest small-sample disclaimer, selectable saved runs, featured verified proof chips (`uid 0`, `clean gid`, `full caps`, `ROOT_APP_OK`, `AUTO_RC=0`, `NATIVE_RC=0`), durable trace viewer, Copy, and Clear confirmation dialog. | Canonical List-Detail pane on `>= 600dp`. |
| **Settings** | Settings | M3 `SingleChoiceSegmentedButtonRow` (`System`/`Light`/`Dark`), Material You Dynamic Color `Switch`, safeguarded switches (interactive `Live log polling · 1200 ms`), 6-cell Payload & Build identity grid, and manual GitHub releases link. | Two-column structured grid on `>= 840dp`. |

## Key M3 & M3 Expressive Architectural Guarantees

- **Single Adaptive Root `Scaffold` (`M3Scaffold.kt`):** Edge-to-edge enabled via `enableEdgeToEdge()`, reactive light/dark system bars, strict safe-drawing insets, zero component overlap.
- **Adaptive Window Size Classes (`M3Navigation.kt`):**
  - `Compact (< 600dp)`: Bottom M3 `NavigationBar` + docked `ExtendedFloatingActionButton`.
  - `Medium (600–839dp)`: Collapsed leading `NavigationRail` + header `FloatingActionButton`.
  - `Expanded+ (>= 840dp)`: Expanded leading M3 Expressive `NavigationRail` with smooth collapse/expand toggle + header `ExtendedFloatingActionButton`.
- **Single-Source Action & Feedback Discipline:**
  - One global `TopAppBar` with unified cross-destination Search trigger (zero per-screen search bars) and contextual Diagnostics Refresh button (removed duplicate refresh buttons).
  - One canonical `ExtendedFAB` for Run root / Reboot (removed 3 duplicate Run/Reboot buttons).
  - One root `SnackbarHost` replacing raw `Toast.makeText` calls, plus `Badge` indicators on nav icons and `AlertDialog`/`ModalBottomSheet` for confirmations and recovery reports.
- **Tonal Surface Hierarchy & Dynamic Color (`M3Theme.kt`):** Full 5-tier `surfaceContainerLowest`..`surfaceContainerHighest` color roles, Material You `dynamicDarkColorScheme`/`dynamicLightColorScheme` on Android 13+ (API 33+), plus M3 Expressive Violet fallback palette.
- **100% Preserved Safety & Domain Logic:** Exact `munch` + kernel `4.19.157-perf-g1f9b135a6fcc` fail-closed gate, pinned native payload `2a934e5` (`6337bc73…b37377`), crash-safe pending-run journal, watchdog aborts, allowlisted read-only actions, real TEE attestation probe, and zero `INTERNET` permission.

## Interactive Web Preview & Blood Browser Verification

- Responsive 1:1 M3 Expressive preview: `docs/designs/m3-redesign/index.html`
- Blood Browser verification: `docs/designs/m3-redesign/qa/verify-blood.sh`
- Headless Chromium Mode 5 parity check: `docs/designs/m3-redesign/qa/verify-chromium.mjs`
- CI workflow: `.github/workflows/m3-redesign-qa.yml`
