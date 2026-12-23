# FAQ

## Is the project successful?

Yes, for its core research goal: temporary in-memory root was verified on the target
POCO F4. A root child reported uid/euid 0 with full effective capabilities and ran a
shell successfully.

## Is the bootloader unlocked?

No. The phone remains on its locked bootloader.

## Is root permanent?

No. Root is held only in memory and is lost on reboot. No boot image or partition is
modified by the verified chain.

## Will it wipe my data?

The verified chain does not write partitions or wipe data. Experimental kernel
exploits can still crash and reboot the phone, so keep backups and use only a device
you own.

## Which phone and firmware are supported?

Only the build documented in `ghostlock/munch_stamp/README.md`. Offsets and runtime
geometry are build-specific. Other munch firmware or sibling devices such as alioth
and thyme are not interchangeable.

## Why does `id` show a strange gid?

The kernel write also performs a collateral store into `init_cred+8`, which corrupts
the supplementary gid. uid, euid, and capabilities are root-level, but some
gid-dependent tools may warn. Cleaning this up is on the roadmap.

## Does it load KernelSU or provide a one-tap app?

Not yet as a verified deliverable. The native temporary-root chain is working; the
KernelSU module and app integration still require validation.

## Why were WSL and local builds removed?

The project policy requires remote builds in GitHub Actions or Codespaces. The user's
PC is used only for ADB transport to the connected phone.

## Can I reuse the binaries on another device?

No. The binary is calibrated to one exact kernel build and must not be reused on a
different device or firmware.

## Where are the technical details?

See `ghostlock/munch_stamp/README.md`, `ARCHITECTURE.md`, `CHANGELOG.md`, and the
research documents indexed in `README.md`.
