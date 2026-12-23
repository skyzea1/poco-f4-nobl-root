# Third-party notices and attribution

RootMyPoco is a device-specific research port and is not the original discovery of
the underlying vulnerability. Preserve upstream license headers in adapted files.

## Repository license

The root `LICENSE` contains the Apache License 2.0 text. Some adapted source files
carry explicit upstream license terms; for example, `ghostlock/munch_stamp/gl12_munch.c`
retains the GPL-2.0-only header and attribution of the sibling-port lineage. Those
terms apply to those files.

## Principal upstream projects

- **NebuSec/CyberMeowfia** — original IonStack / GhostLock research lineage.
- **Wtrwx/smt878u-ionstack-poc** — 4.19 pure-C res-race porting donor.
- **Linuxoid-cn/CVE-2026-43499-Poc-Analysis** — public direct-write/root reference.
- **Repobor/ghostlock-cve-2026-43499-4.19-thyme** — newer GPL-2.0-only stack-stamping
  sibling port.
- **mouyase/ghostlock-cve-2026-43499-4.19-alioth** — GPL-2.0-only alioth adaptation
  used as the source basis for the munch port.
- **Xiaomi/Xiaomi_Kernel_OpenSource / munch-s-oss** — reference kernel source.

Additional references and research provenance are listed in
`docs/GITHUB-REPO-INDEX.md`, `docs/research.md`, and `docs/SESSION-2026-12-22-RESEARCH-HANDOFF.md`.

## Trademarks

POCO, Xiaomi, HyperOS, Android, KernelSU, and other names are trademarks of their
respective owners. This project is unofficial and unaffiliated with those vendors.
