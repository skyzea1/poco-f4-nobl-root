# RootMyPoco — Clear Project Roadmap

**Current status:** Temporary in-memory root is verified on the POCO F4. It is not
permanent root, and the native chain still needs hardening before a polished one-tap
app.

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

## Phase 2 — Native stabilization 🔄 Next priority

These are the critical prerequisites for a reliable one-tap app.

### 2.1 Fix or safely handle the corrupted supplementary gid

**Status note:** collateral corruption mapped to `init_cred+8` (gid/suid).
`setgroups()` and `setresgid()` both panicked when tried as repair paths and are
gated behind an opt-in diagnostic flag; repair remains open.

- [ ] Understand exactly which credential fields the collateral store corrupts
- [ ] Avoid corrupting `init_cred+8`, or repair the active process credentials safely
- [ ] Verify normal tools such as `id`, package manager calls, and shell commands without gid warnings
- [ ] Confirm behavior remains memory-only and reboot-restorable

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
- [ ] Record success rate and panic rate
- [x] Confirm behavior after normal reboot and after an intentional panic
- [x] Verify logs and cleanup behavior
- [ ] Confirm no persistent partition changes

**Done when:** root success is repeatable enough for a beta app and all limitations are documented.

---

## Phase 3 — Android one-tap controller app 🔜 After native stabilization

Modeled on Root My Galaxy and Root My Pixel: normal Compose app + Shizuku-launched native helper.

### 3.1 App foundation

- [ ] Create Android app module using Kotlin + Jetpack Compose
- [ ] Add exact-device compatibility screen: model, fingerprint, kernel string
- [ ] Add clear unsupported-device fail-closed screen
- [ ] Add warnings: temporary root, possible reboot, backup recommendation, reboot after use

### 3.2 Shizuku integration

- [ ] Detect whether Shizuku is running
- [ ] Request and verify Shizuku permission
- [ ] Execute native helper as uid 2000
- [ ] Stage bundled payload to `/data/local/tmp`
- [ ] Stream logs and process status back to the app

### 3.3 Native payload integration

- [ ] Bundle the munch native orchestrator as an app asset/native file
- [ ] Verify its SHA-256 before execution
- [ ] Start read-only preflight and display results
- [ ] Run the three stages with progress UI
- [ ] Verify final uid/euid and capabilities
- [ ] Provide temporary-root actions through the root-session helper
- [ ] Provide clear cleanup/reboot state

### 3.4 Remote APK builds

- [ ] Add GitHub Actions Gradle build workflow
- [ ] Build debug APK remotely
- [ ] Upload APK as Actions artifact
- [ ] Verify APK metadata, package name, ABI, and signing certificate
- [ ] Install on the connected phone and test end-to-end

**Done when:** a debug APK runs the complete native chain through Shizuku on your exact phone and reports verified root.

---

## Phase 4 — Release polish 🔜 After working beta app

- [ ] Improve UI: phase timeline, live logs, failure explanation, reboot button
- [ ] Add install history / last-run result
- [ ] Add version and payload hash display
- [ ] Add update checks only if desired
- [ ] Create stable signing keystore stored in GitHub Actions secrets
- [ ] Build signed release APK in Actions
- [ ] Publish GitHub release and changelog entry
- [ ] Test update installation over previous version

**Important:** a stable release needs one persistent signing key; CI-generated debug keys change every run and prevent normal app updates.

---

## Phase 5 — Optional integrations 🔜 Later, not required for first app

### KernelSU / SukiSU late-load

- [ ] Build or verify a munch-ABI-matching kernel module
- [ ] Validate module loading from the verified root session
- [ ] Validate `ksud` userspace packaging
- [ ] Review SELinux-policy and stub limitations
- [ ] Test stability and reboot behavior
- [ ] Only then expose a manager/root-manager integration in the app

### Broader compatibility

- [ ] Only for exact new firmware/kernel hashes
- [ ] Derive offsets and runtime geometry independently per build
- [ ] Never copy alioth/thyme offsets

---

## Out of scope ❌

- [ ] Permanent root
- [ ] Bootloader unlock
- [ ] Flashing or modifying partitions
- [ ] Bypassing device ownership/security protections
- [ ] Reusing other devices’ binaries or third-party password-protected archives

---

## Recommended order right now

1. **Fix/handle gid corruption**
2. **Build native root-session helper**
3. **Create one native orchestrator**
4. **Run repeat clean-boot reliability tests**
5. **Build Compose + Shizuku controller app**
6. **Build debug APK in GitHub Actions and test on phone**
7. **Polish UI and release signing**
8. **Optionally attempt KernelSU late-load afterward**
