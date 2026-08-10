#!/usr/bin/env python3
"""
align_vmlinux.py — align a rebuilt (symbol-rich) vmlinux onto the shipped
kernel.Image using unique string literals present in both binaries.

Why: Xiaomi stripped kallsyms from the shipped Image. We rebuild munch-s-oss
(same source, same shipped .config) to get a vmlinux WITH symbols, then use
string anchors shared by both binaries to compute a (possibly piecewise)
mapping from our vmlinux virtual addresses to shipped Image file offsets.

Usage:
    python align_vmlinux.py rebuilt/vmlinux shipped/kernel.Image

Output:
    - anchor table (string, vmlinux_va, image_off, delta)
    - estimated mapping for a given symbol: --symbol <name> uses nm output
"""

import re
import subprocess
import sys
from pathlib import Path

MIN_STR_LEN = 12          # ignore very short strings (too many false positives)
MAX_GAP = 0x2000          # ignore anchors with wildly different spacing
FILTER_RE = re.compile(rb"[!-~ ]{%d,}" % MIN_STR_LEN)


def strings(path: Path, min_len=MIN_STR_LEN):
    """Yield (offset, blob) of printable ASCII runs in a binary."""
    data = path.read_bytes()
    out = []
    for m in re.finditer(FILTER_RE, data):
        blob = m.group()
        if len(blob) >= min_len and b"%" not in blob[:2]:
            # dedupe: same string can appear twice; keep first occurrence
            out.append((m.start(), blob))
    return data, out


def unique_in(offsets: list, data: bytes):
    """Return dict blob -> [offsets] but only for blobs with exactly 1 hit."""
    seen = {}
    for off, blob in offsets:
        seen.setdefault(blob, []).append(off)
    return {b: o[0] for b, o in seen.items() if len(o) == 1}


def vmlinux_symbols(vmlinux: Path, names=None):
    """nm -n gives sorted (addr, type, name). Returns dict name -> addr."""
    r = subprocess.run(["nm", "-n", str(vmlinux)], capture_output=True, text=True)
    syms = {}
    for line in r.stdout.splitlines():
        parts = line.split()
        if len(parts) < 3:
            continue
        addr, typ, name = parts[0], parts[1], parts[2]
        try:
            a = int(addr, 16)
        except ValueError:
            continue
        if names is None or name in names:
            syms[name] = a
    return syms


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit(1)
    vmlinux = Path(sys.argv[1])
    image = Path(sys.argv[2])

    vdata, vstr = strings(vmlinux)
    idata, istr = strings(image)
    vuniq = unique_in(vstr, vdata)
    iuniq = unique_in(istr, idata)
    common = set(vuniq) & set(iuniq)
    print(f"strings: vmlinux={len(vstr)} uniq={len(vuniq)} | image={len(istr)} uniq={len(iuniq)} | common={len(common)}")

    anchors = []
    for blob in sorted(common):
        va = vuniq[blob]
        off = iuniq[blob]
        # skip anchors inside the vmlinux symbol-less zone? (keep all)
        anchors.append((va, off, blob))

    if not anchors:
        print("NO COMMON ANCHORS — binaries too different (wrong source/config?)")
        sys.exit(2)

    # A quick sanity model: assume image_off = va - BASE + C for a single (BASE,C).
    # Collect delta = (off - va) for each anchor; a tight cluster => linear fit is good.
    deltas = sorted((off - va) for va, off, _ in anchors)
    lo, hi = deltas[0], deltas[-1]
    print(f"anchors: {len(anchors)} | delta range {lo:#x} .. {hi:#x}  (span {hi-lo:#x})")

    # Report outliers beyond a threshold relative to the median
    med = deltas[len(deltas) // 2]
    outliers = [(va, off, b) for va, off, b in anchors if abs((off - va) - med) > MAX_GAP]
    print(f"median delta {med:#x} | outliers > {MAX_GAP:#x}: {len(outliers)}")
    for va, off, b in sorted(outliers)[:10]:
        print(f"   OUTLIER va={va:#x} off={off:#x} delta={off-va:#x} {b[:40]!r}")

    # Write anchor table for later tooling
    out_path = Path("anchors.tsv")
    with out_path.open("w") as f:
        for va, off, blob in anchors:
            f.write(f"{va:#x}\t{off:#x}\t{blob.decode('ascii', 'replace')}\n")
    print(f"anchor table -> {out_path}")

    # Optional: resolve specific symbols through the model
    if "--symbol" in sys.argv:
        want = sys.argv[sys.argv.index("--symbol") + 1]
        names = [s.strip() for s in want.split(",")]
        syms = vmlinux_symbols(vmlinux, set(names))
        model_off = lambda va: va + med
        print("\nsymbol estimates (image offset) using median delta:")
        for n, a in sorted(syms.items()):
            print(f"   {n:40s} vmlinux {a:#x} -> image {model_off(a):#x} (delta {med:#x})")


if __name__ == "__main__":
    main()
