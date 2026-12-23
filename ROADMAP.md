# Roadmap

The core temporary-root milestone is verified. Remaining work is about making it
cleaner, safer, and easier to use.

## Completed

- [x] Recover munch symbols and runtime stack geometry.
- [x] Validate KASLR and current-task leaks on the connected phone.
- [x] Confirm controlled kernel write through SELinux state change.
- [x] Replace both credential pointers on one boot using distinct fake locks.
- [x] Verify a uid-0 root child with full capabilities and a working shell child.
- [x] Move builds to GitHub Actions with SHA-256 verification.

## Next — hardening and usability

- [ ] Repair or avoid corrupting the supplementary gid field so common tools do not
  emit gid warnings.
- [ ] Replace the diagnostic long-lived parent with a controlled root-session helper
  that exits cleanly and documents cleanup/reboot behavior.
- [ ] Add a single orchestrator for the three stages with fail-closed gates and
  per-stage evidence.
- [ ] Add automated remote checks for source invariants and artifact reproducibility.

## Later — optional integrations

- [ ] Validate KernelSU late-load against a munch-built, ABI-matching module.
- [ ] Evaluate an optional one-tap Android wrapper only after the native chain is
  stable and well tested.
- [ ] Expand compatibility only when exact firmware/build offsets and runtime
  measurements have been independently derived.

## Out of scope

- Permanent bootloader unlock, partition flashing, or bypassing device ownership
  protections.
- Copying alioth/thyme/munch offsets between different kernel hashes.
- Supporting untrusted third-party binaries or password-protected archives.
