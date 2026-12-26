# Changelog

All notable project milestones, newest first. Dates are in the project's local
development timeline. This project does not yet publish numbered releases.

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
- **Final Themes — three complete directions × two appearances:** added a theme mode on the standardized seven-screen layout with a direction/appearance toolbar and synchronized Settings appearance selection. Liquid Glass keeps its original dark direction and gains a new daylight palette with milky translucent glass, navy ink and pastel aurora. M3 Bloom keeps its original light direction and gains a deep tonal dark palette with lavender, rose, mint and sky containers. Soft Clay keeps its original light direction and gains a midnight navy clay palette with tinted shadows and luminous inset edges. Every direction covers Home, Live Root, Checks, Integrity, History, Settings and Recovery in both dark and light, with deep links such as #theme/d/dark/home and #theme/e/light/home.
- **Final Themes visual audit:** restored explicit tonal backgrounds for all four M3 Bloom Home tiles, fixing the unreadable Run History tile in dark and the default-gray tiles in light. Made destructive Clear history actions semantic classes with readable warm colours in M3 Bloom dark, Soft Clay dark and Liquid Glass light. Fixed Liquid Glass daylight artifact-badge contrast, Clear history contrast and appearance-helper contrast; made settings helper copy appearance-neutral; gave Liquid Glass Checks rows visible bottom breathing room; and completed the final Liquid Glass Integrity fit adjustment. Remote GitHub Actions run 51898593523 passed 63/63 lab screens, every interaction including all six theme modes, mobile smoke checks and zero browser errors. Added automated theme contrast and geometry assertions: M3 Bloom Home tile text measures 6.30–8.54:1 in dark and 5.89–11.50:1 in light; all tested destructive actions exceed 4.5:1. All 42 theme previews are hosted under /themes/.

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
