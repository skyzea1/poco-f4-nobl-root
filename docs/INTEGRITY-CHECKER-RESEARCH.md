# Root-checker and Play Integrity research

> **Update 27 December 2026 (`v0.4.0-alpha.3`):** The redesigned Diagnostics → Hardware & Play screen implements SPIC & Play Integrity API Checker verdict layouts, a `Raw JSON result` modal dialog, and local HTTPS verification server configuration (`PlayIntegrityServerConfig`) while keeping zero `INTERNET` permission in the offline APK. See [`M3-EXPRESSIVE-REDESIGN.md`](M3-EXPRESSIVE-REDESIGN.md).


Reviewed 2026-12-25 from the user-supplied research list. Repository metadata and
license identifiers were checked through GitHub; Play Integrity requirements were
checked against the projects' README files. None of these projects was installed or
executed during this review.

> **Update 27 December 2026:** for the deeper source/design review, verified licenses, RootMyPoco implementation proposals and six original mockups, see [`CHECKER-APP-RESEARCH.md`](CHECKER-APP-RESEARCH.md) and the [hosted checker gallery](https://skyzea1.github.io/poco-f4-nobl-root/checkers/).

## Offline root and tamper checkers

| Project | License | Reported focus | Fit for RootMyPoco |
|---|---|---|---|
| [scottyab/rootbeer](https://github.com/scottyab/rootbeer) | Apache-2.0 | `su`, test-keys, dangerous props, RW system mounts; widely used library | Strong reference for standard artifact checks; Apache-2.0 is compatible with our repository. |
| [KimChangYoun/rootbeerFresh](https://github.com/kimchangyoun/rootbeerFresh) | Apache-2.0 | RootBeer fork with Unix-domain-socket and file-stat checks associated with Magisk | Useful additional artifact checks, but still signature-based. |
| [Chill-Astro/FOSS-Root-Checker](https://github.com/Chill-Astro/FOSS-Root-Checker) | MIT | 40+ paths, `su -c id`, BusyBox and common root-manager traces; offline variant | Good UX/checklist reference. Direct `su -c id` is not applicable to our temporary memory-only root because we do not install `su`. |
| [reveny/Android-Native-Root-Detector](https://github.com/reveny/Android-Native-Root-Detector) | MIT | Native C/C++ syscall-level checks for root/hooking artifacts | Useful for a later native hardening pass; some checks target persistent frameworks we do not install. |
| [juanma0511/kknd-Root-Detector](https://github.com/juanma0511/kknd-Root-Detector) | Check source license before reuse | Kotlin plus many native checks for SELinux, props and hooks | Reference for advanced detection; avoid code reuse until license is explicit. |
| [Laert-Android/Advanced-Root-Checker](https://github.com/Laert-Android/Advanced-Root-Checker) | GPL-3.0 (verified in the 27 Dec deep review) | Offline multi-check app with TEE/verified-boot information | Product reference for an offline report layout; GPL-3.0 code must not be copied into this Apache-2.0 project. |

### Recommended RootMyPoco root/tamper checker

Implement our own **offline, no-network diagnostic panel**, with each item labeled as
an observation rather than an absolute "rooted/not rooted" verdict:

1. App-visible `uid/euid`, `getresuid/getresgid`, and SELinux context.
2. SELinux enforce value.
3. Android verified-boot properties and vbmeta digest.
4. Writable/overlay mounts on `/system`, `/vendor`, `/odm` and related paths.
5. Presence of `su` binaries or common Magisk/KernelSU/APatch paths and properties.
6. Optional Shizuku-assisted checks of `/proc/self/status` capability fields and
   native root-session result markers.

Important limitation: RootMyPoco's verified root is **temporary and memory-only** and
installs no `su`. Traditional checkers can therefore report "no root artifacts"
even while a repaired uid-0 child is active. The UI must explain this distinction
and show the native-session evidence separately.

## Play Integrity and hardware attestation

| Project | License | Reported focus | Requirements and limits |
|---|---|---|---|
| [1nikolas/play-integrity-checker-app](https://github.com/1nikolas/play-integrity-checker-app) | MIT | Displays `MEETS_BASIC_INTEGRITY`, `MEETS_DEVICE_INTEGRITY`, `MEETS_STRONG_INTEGRITY` | README requires its own verification server, a Play Store listing, and Play Integrity linked to a Google Cloud project. It warns sideloaded builds may not receive BASIC/STRONG verdicts. |
| [herzhenr/spic-android](https://github.com/herzhenr/spic-android) | MIT | Play Integrity request, raw result inspection, configurable server URL | README requires Play Console/Google Cloud configuration and response encryption keys for local decryption; server-assisted verification is recommended. |
| [vvb2060/KeyAttestation](https://github.com/vvb2060/KeyAttestation) | Check source license before reuse | Offline hardware-backed X.509 key attestation; bootloader state, verified-boot hash, TEE/StrongBox | No Play quota needed, but depends on device/TEE behavior and is not a Play Integrity verdict. |

### Feasibility decision

- **Offline root/tamper checker: yes.** It can be built directly into the dark
  controller without external accounts. Use original Kotlin code and cite projects
  only as references unless a compatible licensed implementation is deliberately
  reused with attribution.
- **Hardware Key Attestation: feasible next.** It is the best no-quota integrity
  signal for a personal sideloaded research app.
- **Play Integrity: conditionally feasible, server-assisted.** It needs:
  1. a Google Cloud project with Play Integrity API enabled;
  2. Play Console linkage for the package/signing certificate;
  3. a trusted backend that holds service-account credentials, decodes tokens and
     returns only the required verdict;
  4. preferably Play distribution for full verdict availability.

Never embed Google service-account credentials in the APK. Until a backend is
configured, the app should show **Not configured / server required**, never a fake
pass or fail. Testing may change verdicts because temporary root and Permissive
SELinux alter the running environment; report only the raw server-returned result.

## Live root logs

The native orchestrator already writes durable fsync'd markers to
`/data/local/tmp/gl12.log` and detailed output to `gl12.out`. The app currently
reads them only after `auto` exits. Live logs can be added by polling those files
through Shizuku while the remote `auto` process is still running and mapping
markers to stage/progress text.

Constraint: the native trigger has shown timing sensitivity. Log polling must be
low-frequency, run outside the exploit process, and be validated on clean boots
with and without streaming enabled so the UI feature does not reduce reliability.
