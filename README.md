# RootMyPoco — POCO F4 research project

A research project exploring temporary, memory-only rooting of the user's own
**POCO F4 (munch)** on its locked bootloader. The work targets the specific
HyperOS V816.0.12.0 firmware and kernel `4.19.157-perf-g1f9b135a6fcc`.

> **Current status: temporary in-memory root verified on munch.** The three-stage
> chain sets SELinux permissive and replaces both credential pointers, producing a
> working root child with uid/euid 0 and full capabilities. Root is lost on reboot;
> no partition or boot image is modified. The supplementary gid is corrupted by the
> write primitive, so some gid-dependent userspace tools may warn.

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
| `firmware/` | Supplied munch kernel image/config and offset notes used for offline analysis. |
| `kernelsu/` | KernelSU module artifact and integration notes; late-load is not yet validated. |
| `pc-tool/` | Earlier host-side utility; its original fastboot route is documented as ineffective on this firmware. |
| `tools/` | Offset extraction, kernel build helpers, and munch porting utilities. |
| `docs/` | Research, plans, test instructions, policies, and dated handoff notes. |
| `.github/workflows/` | Remote GitHub Actions builds for probes and payloads. |

## Documentation index

Technical details, historical logs, and commands live in the documents below. This
README intentionally stays a short overview and map.

### Start here — status and handoff

- [`ghostlock/munch_stamp/README.md`](ghostlock/munch_stamp/README.md) — current munch port: what works, what panics, device evidence, and next steps.
- [`docs/SESSION-2026-12-22-RESEARCH-HANDOFF.md`](docs/SESSION-2026-12-22-RESEARCH-HANDOFF.md) — dated research handoff, recovered constants, and the decision to pivot from pselect to stack stamping.
- [`docs/BUILD-ENVIRONMENT-POLICY.md`](docs/BUILD-ENVIRONMENT-POLICY.md) — remote-only build/processing rule: GitHub Actions/Codespaces, no WSL or local builds.

### Exploit research and porting

- [`ghostlock/README.md`](ghostlock/README.md) — original GhostLock research source overview and safety notes.
- [`docs/PORTING-F4.md`](docs/PORTING-F4.md) — munch porting notes and geometry.
- [`docs/SLIDE-DERIVATION-PLAN.md`](docs/SLIDE-DERIVATION-PLAN.md) — derivation plan for munch-specific addresses.
- [`docs/GITHUB-REPO-INDEX.md`](docs/GITHUB-REPO-INDEX.md) — catalog of upstream and sibling-device references.
- [`docs/research.md`](docs/research.md) — background research notes.
- [`docs/ghostlock-app-evaluation.md`](docs/ghostlock-app-evaluation.md) — evaluation of the one-tap app model.
- [`tools/munch_port/PATCH_LIST.md`](tools/munch_port/PATCH_LIST.md) — porting patch inventory.

### Testing and device handoff

- [`docs/STAGED-ADB-TEST-KIT.md`](docs/STAGED-ADB-TEST-KIT.md) — staged diagnostic kit and safety gates.
- [`docs/ADB-HANDOFF.md`](docs/ADB-HANDOFF.md) — earlier ADB handoff notes; historical context only.
- [`docs/NEXT-STAGE-PLAN.md`](docs/NEXT-STAGE-PLAN.md) — earlier next-stage plan; historical context only.

### Integrations and tooling

- [`kernelsu/README.md`](kernelsu/README.md) — KernelSU module build and late-load notes.
- [`pc-tool/README.md`](pc-tool/README.md) — earlier PC utility and why its original fastboot injection route does not work on this firmware.

## Verified progress at a glance

- Remote builds work through GitHub Actions.
- Munch KASLR slide and current-task leaks have been observed and repeated on-device.
- Runtime stack geometry has been measured and matches the static analysis.
- A controlled kernel write has been confirmed by changing SELinux from Enforcing to Permissive on the same boot.
- Credential replacement and a working uid-0 shell child have been verified on a clean boot; see the current port notes for the exact evidence and limitations.

## Contributing and documentation rules

1. Keep this README concise; put technical detail in the appropriate document above.
2. Record device-observed results separately from static analysis or upstream claims.
3. Add new Markdown files to this index in the most relevant category.
4. Never commit credentials, private signing keys, or personal device data.
5. Use only remote GitHub builds/processing; do not use WSL or local compilation on the user's PC.
