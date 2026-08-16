#!/usr/bin/env python3
"""
refine_text.py — exact TEXT symbol placement in the shipped kernel.Image.

Step 1  Match extable entries between rebuilt vmlinux (2108) and shipped
        Image (2162) by MONOTONIC ALIGNMENT (both target sequences are
        increasing; the shipped set is a superset with ~54 inserts).
        Algorithm: classic LCS-style DP over "approximately equal target
        spacing" — cheaper: greedy two-pointer that resyncs on divergence
        by advancing the side with the smaller next-gap.
Step 2  Piecewise map from matched (our_va, shipped_off) pairs.
Step 3  For each wanted symbol: estimate via the map, then refine to the
        exact function entry by scanning +/-0x8000 for the best
        mnemonic-sequence match (capstone) against our function.
Step 4  Feasibility: extract frame sizes of core_sys_select / do_select /
        pselect6 path from the shipped disassembly and compute the
        pselect stack_fds waiter-word arithmetic.

Usage: python3 refine_text.py <vmlinux> <kernel.Image> <System.map> <out_dir>
"""
import bisect
import re
import struct
import subprocess
import sys
from pathlib import Path

try:
    import capstone
except ImportError:
    subprocess.run([sys.executable, "-m", "pip", "install", "--quiet", "capstone"], check=False)
    import capstone

MD = capstone.Cs(capstone.CS_ARCH_ARM64, capstone.CS_MODE_LITTLE_ENDIAN)
KBASE = 0xffffff8008080000     # link-time text base (== file offset 0)
SYMS = [
    "commit_creds", "prepare_kernel_cred", "core_sys_select", "do_select",
    "__arm64_sys_pselect6", "ksys_select", "futex_lock_pi",
    "futex_wait_requeue_pi", "futex_wait_setup", "futex_requeue",
    "task_blocks_on_rt_mutex", "rt_mutex_wait_proxy_lock", "do_futex",
    "enforcing_setup",
]


def sh(cmd):
    return subprocess.run(cmd, capture_output=True, text=True).stdout


def read_exact(path, off, n):
    with open(path, "rb") as f:
        f.seek(off)
        return f.read(n)


def parse_our_extable(vmlinux, secs):
    for name, addr, off, size in secs:
        if name == "__ex_table":
            d = read_exact(vmlinux, off, size)
            out = []
            for k in range(size // 8):
                insn, fix = struct.unpack_from("<ii", d, 8 * k)
                pos = addr + 8 * k
                out.append((pos + insn, pos + 4 + fix))
            return out
    return []


def parse_shipped_extable(img, base, count):
    out = []
    for k in range(count):
        insn, fix = struct.unpack_from("<ii", img, base + 8 * k)
        pos = base + 8 * k
        out.append((pos + insn, pos + 4 + fix))
    return out


def align_monotonic(a, b, tol=0x180):
    """a: our insn targets (VA-KBASE), b: shipped insn targets (file off).
    Both strictly increasing. Greedy resync alignment; returns list of
    matched index pairs (i, j)."""
    pairs = []
    i = j = 0
    n, m = len(a), len(b)
    while i < n and j < m:
        da = a[i]
        db = b[j]
        if abs(da - db) <= tol:
            pairs.append((i, j))
            i += 1
            j += 1
            continue
        # advance whichever lags
        if da < db:
            # maybe a is missing (shipped insert): skip b entries closer to next a
            if i + 1 < n and b[j] < a[i + 1] - tol:
                j += 1
            else:
                i += 1
        else:
            if j + 1 < m and a[i] < b[j + 1] - tol:
                i += 1
            else:
                j += 1
    return pairs


def elf_sections(vmlinux):
    out = sh(["readelf", "-SW", str(vmlinux)])
    secs = []
    for line in out.splitlines():
        m = re.match(r"\s*\[\s*\d+\]\s+(\S+)\s+(\S+)\s+([0-9a-f]+)\s+([0-9a-f]+)\s+([0-9a-f]+)", line)
        if not m:
            continue
        name, typ, addr_s, off_s, size_s = m.groups()
        addr, off, size = int(addr_s, 16), int(off_s, 16), int(size_s, 16)
        if addr and typ != "NOBITS":
            secs.append((name, addr, off, size))
    return secs


def va_to_file(secs, va):
    for name, addr, off, size in secs:
        if addr <= va < addr + size:
            return off + (va - addr)
    return None


def mnemonics(blob, limit=160):
    out = []
    for insn in MD.disasm(blob, 0):
        out.append(insn.mnemonic)
        if len(out) >= limit:
            break
    return out


def sim(a, b):
    import difflib
    return difflib.SequenceMatcher(None, a, b).ratio()


def find_func_entry(img, ours_bytes, center, radius=0x8000):
    ours_m = mnemonics(ours_bytes)
    best = (0.0, None)
    n = len(ours_bytes)
    for pos in range(max(0, center - radius), min(len(img) - n, center + radius), 4):
        if img[pos] & 3:   # not 32-bit aligned start check (always 0 mod 4)
            continue
        cand_m = mnemonics(img[pos:pos + n])
        r = sim(ours_m, cand_m)
        if r > best[0]:
            best = (r, pos)
    return best


def load_map(path):
    syms = {}
    for line in Path(path).read_text().splitlines():
        f = line.split()
        if len(f) >= 3:
            try:
                syms.setdefault(f[2], int(f[0], 16))
            except ValueError:
                pass
    return syms


def func_len(smap_sorted, va):
    """next symbol above va (rough function length)"""
    import bisect as bs
    vals = [v for v, n in smap_sorted]
    i = bs.bisect_right(vals, va)
    if i < len(vals):
        return min(vals[i] - va, 0x800)
    return 0x400


def frame_size_from_disasm(code_bytes, base=0):
    """Parse prologue for total stack: stp x29,sp,#-N! predecrement + sub sp."""
    stp_pre = 0
    sub_sp = 0
    for insn in MD.disasm(code_bytes, base):
        if insn.mnemonic == "stp" and "sp, #-," in insn.op_str.replace(" ", "")[:60] and "x29" in insn.op_str:
            m = re.search(r"#-(0x[0-9a-f]+|\d+)", insn.op_str)
            if m:
                stp_pre = int(m.group(1), 0)
        if insn.mnemonic == "sub" and insn.op_str.startswith("sp, sp, #"):
            m = re.search(r"#(0x[0-9a-f]+|\d+)", insn.op_str)
            if m:
                sub_sp += int(m.group(1), 0)
        if insn.mnemonic not in ("stp", "sub", "str", "mov", "stp") and insn.address - base > 0x100:
            break
    return stp_pre + sub_sp


def main():
    vmlinux, img_p, map_p, out_dir = sys.argv[1:5]
    secs = elf_sections(vmlinux)
    smap = load_map(map_p)
    img = Path(img_p).read_bytes()
    Path(out_dir).mkdir(exist_ok=True)

    our = parse_our_extable(vmlinux, secs)
    sh_base, sh_count = 0x26fb000, 2162
    shp = parse_shipped_extable(img, sh_base, sh_count)
    a = [t - KBASE for (t, f) in our]
    b = [t for (t, f) in shp]      # shipped targets are already file offsets
    pairs = align_monotonic(a, b)
    print(f"# matched extable pairs: {len(pairs)} / our {len(a)} shipped {len(b)}")
    map_our2shipped = [(our[i][0], shp[j][0]) for (i, j) in pairs]
    xs = [p[0] for p in map_our2shipped]

    def estimate(va):
        i = bisect.bisect_left(xs, va)
        if i == 0 or i == len(xs):
            t, s = map_our2shipped[min(i, len(xs) - 1)]
            return s + (va - t)   # extrapolate with last delta
        (t0, s0), (t1, s1) = map_our2shipped[i - 1], map_our2shipped[i]
        f = (va - t0) / (t1 - t0) if t1 > t0 else 0.0
        return int(s0 + (s1 - s0) * f)

    smap_items = sorted(smap.items(), key=lambda kv: kv[1])
    smap_sorted = [(v, k) for k, v in smap_items]

    results = []
    for name in SYMS:
        if name not in smap:
            print(f"{name:28s} not in map")
            continue
        va = smap[name]
        est = estimate(va)
        flen = func_len(smap_sorted, va)
        vf = va_to_file(secs, va)
        ours_bytes = read_exact(vmlinux, vf, flen) if vf else b""
        r, pos = find_func_entry(img, ours_bytes, est, radius=0x8000)
        verdict = "OK" if r > 0.55 else ("weak" if r > 0.35 else "POOR")
        results.append((name, va, pos, r))
        print(f"{name:28s} va={va:#x} est={est:#x} -> off={hex(pos) if pos else '-'} "
              f"sim={r:.3f} [{verdict}]")

    with open(Path(out_dir) / "text_symbols.tsv", "w") as f:
        f.write("name\tour_va\tshipped_file_off\tsimilarity\n")
        for name, va, pos, r in results:
            f.write(f"{name}\t{va:#x}\t{hex(pos) if pos else ''}\t{r:.3f}\n")
    print(f"wrote {out_dir}/text_symbols.tsv")

    # --- feasibility: frame sizes on the shipped side -----------------------
    print("\n== frame sizes (shipped) ==")
    for name, va, pos, r in results:
        if name in ("core_sys_select", "do_select") and pos:
            code = img[pos:pos + 0x180]
            fs = frame_size_from_disasm(code)
            print(f"{name}: frame ~{fs:#x} (sim {r:.2f})")
            # dump prologue mnemonics for manual check
            m = [f"{i.mnemonic} {i.op_str}" for i in MD.disasm(code[:0x60], pos)][:16]
            for line in m:
                print("   ", line)


if __name__ == "__main__":
    main()
