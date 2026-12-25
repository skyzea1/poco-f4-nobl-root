# RootMyPoco app design proposals

These are **design mockups with simulated values**, not implemented features or
actual device results. No app code was changed for these proposals. The current
verified production UI remains the dark `v0.2.0-alpha.4` controller.

## Shared feature layout represented in the mockups

- Device identity and kernel compatibility.
- Live root trace while `auto` runs.
- Root/tamper checker summary.
- Offline hardware key attestation.
- Optional server-assisted Play Integrity verdicts.
- Clear reboot-to-restore-stock action.

## Design A — Aurora Command

![Aurora Command mockup](designs/design-a-aurora-command.png)

- Dense operations console based on the current mint/cyan palette.
- Hero device/root card with circular OK indicator.
- Large terminal-style live trace with timestamps and progress bar.
- Separate offline Root & Tamper Checker and Play Integrity cards.
- Bottom navigation: Overview / Checks / Logs / Settings.

Best if you want the app to feel like a technical instrument panel and keep the
current teal identity.

## Design B — Neon Pulse

![Neon Pulse mockup](designs/design-b-neon-pulse.png)

- High-contrast cyan, magenta and lime on near-black violet.
- Large central ROOT ACTIVE radial gauge.
- Five-node stage stepper: Boot → SELinux → Cred → Repair → Done.
- Terminal stream with event rate and expandable raw log.
- Four neon scanner tiles and prominent reboot button.

Best if you want the most distinctive, energetic visual identity.

## Design C — Obsidian Calm

![Obsidian Calm mockup](designs/design-c-obsidian-calm.png)

- Charcoal cards with restrained emerald, ice-blue and warm-gold accents.
- Large 100% verification ring and calm status hierarchy.
- Root checker and Key Attestation as paired summary tiles.
- Play Integrity rows with clear `MEETS` / `CHECK` badges.
- Vertical activity timeline and prominent gold reboot button.

Best if you want the most readable, premium-looking daily interface.

## Decision requested

Choose **A**, **B**, **C**, or a combination. After approval, the implementation
order would be:

1. live log polling and stage timeline;
2. offline root/tamper checker;
3. offline Key Attestation summary;
4. optional server-assisted Play Integrity panel with honest Not configured state;
5. selected visual redesign;
6. remote signed prerelease and phone validation.
