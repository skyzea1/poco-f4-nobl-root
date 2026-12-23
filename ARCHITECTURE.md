# Architecture

This is a high-level map. Exact addresses, register layouts, and device logs belong
in `ghostlock/munch_stamp/README.md` and the research documents under `docs/`.

## Purpose

RootMyPoco explores temporary, memory-only privilege escalation on the user's own
POCO F4 (`munch`) running the exact firmware and kernel listed in the current port
notes. It does not unlock the bootloader or modify partitions.

## High-level flow

```text
GitHub Actions
  └─ cross-build ARM64 probes / munch port
       ↓ artifact + SHA-256 verification
Connected phone (ADB only)
  ├─ read-only probes: KASLR + current task pointer
  ├─ stage 1: SELinux permissive
  ├─ stage 2: replace real credential pointer
  └─ stage 3: replace effective credential pointer
       ↓
Root-credential process forks validation children
  └─ /system/bin/id, short root shell check
```

## Components

| Component | Responsibility |
|---|---|
| `ghostlock/munch_stamp/` | Active munch port, target constants, and validation log. |
| `ghostlock/probes/` | Read-only perf probes for KASLR, current pointer, and stack geometry. |
| `ghostlock/` | Earlier pselect-based research source and target definitions. |
| `firmware/` | Shipped kernel image/config used for offline symbol and disassembly analysis. |
| `tools/` | Offset extraction, kernel build helpers, and munch port utilities. |
| `kernelsu/` | Module artifact and future late-load integration notes. |
| `pc-tool/` | Earlier host utility; its original fastboot route is ineffective on this firmware. |
| `.github/workflows/` | Remote NDK builds for probes, legacy sources, and the munch port. |
| `docs/` | Research history, safety plans, policies, and handoff notes. |

## Stage design and safety

1. **Exact-target calibration.** Symbols and runtime geometry are derived from the
   supplied munch kernel image and verified on the phone before use.
2. **Read-only leaks first.** KASLR and current-task leaks are sampled and
   cross-checked. The getuid-based leak is diagnostic only on munch.
3. **Controlled write.** The stack-stamping chain produces a constrained kernel
   write. A first stage changes SELinux state, which is directly observable without
   rebooting.
4. **Credential pair replacement.** `real_cred` and `cred` are updated in separate
   stages using distinct zero fake-lock regions, so both pointers are consistent.
5. **Validation without cleanup panic.** The root-credential process forks children
   directly rather than calling the inherited credential-commit cleanup path.

## Build and trust boundaries

- Builds happen only in GitHub Actions or Codespaces, never locally or through WSL.
- Artifacts are downloaded, SHA-256 checked locally, pushed over ADB, re-hashed on
  device, and synced before execution.
- Temporary root is lost on reboot. No boot image or partition write is part of the
  working chain.
