# Security policy

## Supported scope

Security reports and testing notes apply only to the exact POCO F4 firmware/kernel
profile documented in `ghostlock/munch_stamp/README.md`. Other builds are
unsupported and offsets must not be assumed compatible.

## Reporting a problem

This repository is private. Report sensitive findings to the repository owner using
GitHub private vulnerability reporting or another private channel. Do not publish
working exploit details, signing material, or personal device data in public issues.

Include:

- affected commit and artifact SHA-256;
- phone model, firmware, kernel string, bootloader/SELinux state;
- exact stage reached and whether a reboot occurred;
- sanitized logs or durable markers.

## Safety expectations

- Treat all payloads as experimental. Kernel bugs can panic and reboot the phone.
- Do not run write stages without verified target calibration, hashes, and fresh-boot
  isolation.
- Do not use these tools on devices you do not own or lack authorization to test.
- No warranty is provided; see root `LICENSE`.
