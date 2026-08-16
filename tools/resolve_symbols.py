#!/usr/bin/env python3
"""
resolve_symbols.py — map rebuilt-vmlinux symbols onto the SHIPPED kernel.Image.

The rebuilt kernel (clang-14) and the shipped kernel (clang-10) share source
order but not codegen, so there is no single global delta. Instead we use the
55k+ unique-string anchors (anchors.tsv) as a piecewise-linear map: for each
query symbol, take the anchors in a window around its vmlinux VA and use the
median of their (image_off - vmlinux_va) deltas as the local delta.

Confidence per symbol: spread of the window's deltas + distance to nearest
anchor. Data-section symbols (init_task, selinux_state, ...) also get landmark
verification where possible (e.g. init_task contains the inline "swapper"
comm string at task+0x7f0).

Usage:
  python3 resolve_symbols.py out anchors.tsv System.map [symbol ...]

Outputs a table: name, vmlinux_va, image_off, conf (window spread / distance),
plus landmark checks. image_off is a FILE OFFSET into kernel.Image.
"""
import bisect
import re
import struct
import subprocess
import sys
from pathlib import Path

WINDOW = 0x40000          # +/- 256KB anchor window around the symbol
COMM_OFF = 0x7f0          # offsetof(task_struct, comm) for this build (probe)


def elf_off_to_va(vmlinux_path):
    """Parse `readelf -SW` into a file-offset -> vaddr translation table."""
    out = subprocess.run(["readelf", "-SW", str(vmlinux_path)],
                         capture_output=True, text=True).stdout
    segs = []
    for line in out.splitlines():
        m = re.match(r"\s*\[\s*\d+\]\s+(\S+)\s+(\S+)\s+([0-9a-f]+)\s+([0-9a-f]+)\s+([0-9a-f]+)", line)
        if not m:
            continue
        name, typ, addr_s, off_s, size_s = m.groups()
        addr, off, size = int(addr_s, 16), int(off_s, 16), int(size_s, 16)
        if typ not in ("PROGBITS", "NOBITS", "NOTE") or size == 0:
            continue
        segs.append((off, size, addr, name))
    segs.sort()
    def translate(off):
        for o, size, addr, name in segs:
            if o <= off < o + size:
                return addr + (off - o)
        return None
    return translate


def load_anchors(path, translate):
    rows = []
    for line in Path(path).read_text().splitlines():
        f = line.split("\t")
        if len(f) < 2:
            continue
        va, off = int(f[0], 16), int(f[1], 16)
        real_va = translate(va)
        if real_va is None:
            continue
        rows.append((real_va, off))
    rows.sort()
    vas = [r[0] for r in rows]
    return vas, rows


def load_system_map(path):
    syms = {}
    for line in Path(path).read_text().splitlines():
        f = line.split()
        if len(f) >= 3:
            try:
                syms[f[2]] = int(f[0], 16)
            except ValueError:
                pass
    return syms


def resolve(vas, rows, va):
    """Return (image_off, spread, dist) using anchors within WINDOW of va."""
    lo = bisect.bisect_left(vas, va - WINDOW)
    hi = bisect.bisect_right(vas, va + WINDOW)
    if lo >= hi:
        return None, None, None
    deltas = sorted(rows[i][1] - rows[i][0] for i in range(lo, hi))
    med = deltas[len(deltas) // 2]
    spread = deltas[-1] - deltas[0]
    dist = min(abs(rows[i][0] - va) for i in range(lo, hi))
    return va + med, spread, dist


def main():
    img_path, anchors_path, map_path = sys.argv[1:4]
    vmlinux_path = sys.argv[4] if len(sys.argv) > 4 else "src/vmlinux"
    names = sys.argv[5:] or [
        "init_task", "init_cred", "selinux_state", "root_task_group",
        "kmalloc_caches", "pipe_buf_ops", "prepare_kernel_cred",
        "commit_creds", "core_sys_select", "do_select", "pselect6_common" if False else "do_sys_pselect6",
        "futex_wait_requeue_pi", "futex_lock_pi", "futex_wait_setup",
        "futex_requeue", "rt_mutex_wait_proxy_lock", "task_blocks_on_rt_mutex",
        "enforcing_setup", "security_hook_heads", "init_nsproxy",
        "init_files", "init_fs", "swapper_pg_dir", "_text", "_end",
        "secondary_startup", "kimage_voffset", "memstart_addr",
        "__primary_switched", "set_task_comm",
    ]
    translate = elf_off_to_va(vmlinux_path)
    vas, rows = load_anchors(anchors_path, translate)
    print(f"# anchors loaded: {len(rows)}", file=sys.stderr)
    smap = load_system_map(map_path)
    img = Path(img_path).read_bytes()

    print(f"{'symbol':34s} {'vmlinux_va':>14s} {'image_off':>10s} "
          f"{'spread':>8s} {'dist':>8s}  note")
    for n in names:
        if n not in smap:
            print(f"{n:34s} {'-':>14s} {'-':>10s} {'-':>8s} {'-':>8s}  NOT IN System.map")
            continue
        va = smap[n]
        off, spread, dist = resolve(vas, rows, va)
        if off is None:
            print(f"{n:34s} {va:#14x} {'-':>10s} {'-':>8s} {'-':>8s}  no anchors nearby")
            continue
        note = ""
        # landmark: init_task embeds "swapper" at +COMM_OFF in the image data
        if n == "init_task":
            hits = []
            start = 0
            while True:
                p = img.find(b"swapper\x00", start)
                if p < 0:
                    break
                hits.append(p - COMM_OFF)
                start = p + 1
            note = f"landmark init_task candidates: {[h for h in hits if 0 <= h < len(img)]}"
        print(f"{n:34s} {va:#14x} {off:>10x} {spread:>8x} {dist:>8x}  {note}")

    # arm64 Image header: text_offset @+8, image_size @+16, flags @+24
    magic, = struct.unpack_from("<I", img, 0)
    text_off, image_size = struct.unpack_from("<QQ", img, 8)
    flags, = struct.unpack_from("<I", img, 24)
    print(f"\nImage header: magic={magic:#x} text_offset={text_off:#x} "
          f"image_size={image_size:#x} flags={flags:#x} file_size={len(img):#x}")
    print(f"PAGE_SIZE_4K={bool(flags & 1)}  MPSA={bool(flags & 2)}  "
          f"KASLR(phys=64K aligned)={not (flags & 4) if False else 'see docs'}")


if __name__ == "__main__":
    main()
