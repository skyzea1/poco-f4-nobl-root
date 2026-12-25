# RootMyPoco app design proposals

These are **design mockups with simulated values**, not implemented features or
actual device results. No app code was changed for these proposals. The current
verified production UI remains the dark `v0.2.0-alpha.4` controller.

## Complete page-by-page mockup book

**[Open the complete RootMyPoco design proposal PDF](designs/RootMyPoco-Full-App-Design-Proposals.pdf)**
— 24 pages, one file, containing all three concepts and every proposed screen.

- **Pages 1–2:** cover and shared information architecture with truthfulness rules.
- **Pages 3–23:** 21 annotated phone screens — seven screens for each of Design A,
  Design B, and Design C. Every screen has its own full-size mockup plus its
  purpose, screen details, and behaviour/states annotations.
- **Page 24:** decision guide comparing the three directions and their trade-offs.
- **Individual phone PNGs:** `designs/full/A`, `designs/full/B`, and
  `designs/full/C` each contain the seven 540×1200 source screens.
- **PDF SHA-256:**
  `b6854a7464f6382eb36e627317649fa552f6344989264873e43bdffa85a93e6f`.

### Where each screen appears in the PDF

| Proposed screen | Design A · Aurora Command | Design B · Neon Pulse | Design C · Obsidian Calm |
|---|---:|---:|---:|
| Home / Overview | 3 | 4 | 5 |
| Live Root Session | 6 | 7 | 8 |
| Root & Tamper Checks | 9 | 10 | 11 |
| Integrity & Attestation | 12 | 13 | 14 |
| Logs & History | 15 | 16 | 17 |
| Settings & About | 18 | 19 | 20 |
| Session Interrupted / Recovery | 21 | 22 | 23 |

### Truthfulness rules carried into every concept

- The root checker separates **evidence from our temporary in-memory session**
  (uid/euid, repaired gid, capabilities, SELinux, cleanup markers) from a
  **persistent artifact scan** (`su`, root-manager traces, mounts, verified boot).
  A clean artifact scan does not mean the temporary root session is inactive.
- All Play Integrity rows show **`NOT CONFIGURED` / `NOT CHECKED`** in the mockups.
  Earlier illustrative pass badges were removed. A verdict is shown only after a
  trusted server configured for this app returns a real decoded result.
- Mock values such as `TEE verified`, `7 / 7 checks`, timestamps, durations, and
  stored history entries illustrate proposed UI states. They are **not** claims
  that these checks or features are implemented in the installed app.

## Shared feature layout represented in the mockups

- Device identity and kernel compatibility.
- Live root trace while `auto` runs.
- Root/tamper checker summary.
- Offline hardware key attestation.
- Optional server-assisted Play Integrity verdicts.
- Clear reboot-to-restore-stock action.

## Design A — Aurora Command

![Aurora Command home mockup](designs/design-a-aurora-command.png)

- Dense operations console based on the current mint/cyan palette.
- Hero device/root card with circular OK indicator.
- Large terminal-style live trace with timestamps and progress bar.
- Separate offline Root & Tamper Checker and Play Integrity cards.
- Bottom navigation: Overview / Checks / Logs / Settings.
- Dedicated pages add a segmented live-session view, detailed evidence rows,
  history cards with trace excerpt, dense settings, and a calm recovery report.

Best if you want the app to feel like a technical instrument panel and keep the
current teal identity.

## Design B — Neon Pulse

![Neon Pulse home mockup](designs/design-b-neon-pulse.png)

- High-contrast cyan, magenta and lime on near-black violet.
- Large central ROOT ACTIVE radial gauge.
- Five-node stage stepper: Boot → SELinux → Cred → Repair → Done.
- Terminal stream with event rate and expandable raw log.
- Neon scanner tiles, including Play Integrity explicitly shown as not configured.
- Dedicated pages reuse the same visual language for diagnostics, history,
  settings, and recovery.

Best if you want the most distinctive, energetic visual identity.

## Design C — Obsidian Calm

![Obsidian Calm home mockup](designs/design-c-obsidian-calm.png)

- Charcoal cards with restrained emerald, ice-blue and warm-gold accents.
- Large 100% verification ring and calm status hierarchy.
- Root checker and Key Attestation as paired summary tiles.
- Play Integrity rows explicitly shown as `NOT CHECKED`, with the backend
  `NOT CONFIGURED` until a real server integration exists.
- Vertical activity timeline and prominent gold reboot button.
- Dedicated pages continue the calmer typography and spacing across live logs,
  checks, integrity, history, settings, and recovery.

Best if you want the most readable, premium-looking daily interface.

## Decision requested

Choose **A**, **B**, **C**, or a combination (for example, “C layout with A's
terminal colors”). After approval, the implementation order would be:

1. live log polling and stage timeline;
2. offline root/tamper checker;
3. offline Key Attestation summary;
4. optional server-assisted Play Integrity panel with honest Not configured state;
5. selected visual redesign;
6. remote signed prerelease and phone validation.
