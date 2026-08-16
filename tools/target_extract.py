#!/usr/bin/env python3
"""
target_extract.py — produce the GhostLock munch target profile.

Inputs: rebuilt vmlinux (clang-14, symbols), shipped kernel.Image (clang-10,
kallsyms stripped), anchors.tsv (vmlinux-file-off <-> image-file-off string
anchors from align_vmlinux.py), System.map.

Mapping strategies:
  DATA  anchor windows (fixed columns: tsv col0 = vmlinux FILE OFFSET,
        col1 = IMAGE FILE OFFSET; col0 translated to VA via ELF sections).
  TEXT  the __ex_table trick: exception-table entries are emitted in source
        order and use RELATIVE offsets (target = entry_pos + s32), so entry k
        in our vmlinux corresponds to entry k in the shipped Image. Entries
        landing inside function F give the exact per-function delta
        (shipped_file_target - our_va_target). futex/select/core functions
        all do user accesses, so they carry extable entries.
  BSS   symbols past _edata have no file content; reported for runtime
        derivation instead.

Usage:
  python3 target_extract.py <vmlinux> <kernel.Image> <anchors.tsv> <System.map>
"""
import bisect
import re
import struct
import subprocess
import sys
from pathlib import Path

PROBE = {
    "task_comm": 0x7f0, "task_cred": 0x7e8, "task_real_cred": 0x7e0,
    "task_prio": 0xac, "task_pi_lock": 0x8b4, "task_pi_waiters": 0x8c0,
    "task_pi_top_task": 0x8d0, "task_pi_blocked_on": 0x8d8,
    "waiter_size": 0x50,
}


def sh(cmd):
    return subprocess.run(cmd, capture_output=True, text=True).stdout


def elf_sections(vmlinux):
    out = sh(["readelf", "-SW", str(vmlinux)])
    secs = []
    for line in out.splitlines():
        m = re.match(r"\s*\[\s*\d+\]\s+(\S+)\s+(\S+)\s+([0-9a-f]+)\s+([0-9a-f]+)\s+([0-9a-f]+)", line)
        if not m:
            continue
        name, typ, addr_s, off_s, size_s = m.groups()
        addr, off, size = int(addr_s, 16), int(off_s, 16), int(size_s, 16)
        if addr == 0 or typ == "NOBITS":
            continue
        secs.append((name, addr, off, size))
    secs.sort(key=lambda s: s[1])
    return secs


def off_of_va(secs, va):
    for name, addr, soff, size in secs:
        if addr <= va < addr + size:
            return soff + (va - addr)
    return None


def sec_of(secs, va):
    for name, addr, soff, size in secs:
        if addr <= va < addr + size:
            return name
    return None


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


def s32(v):
    return v - (1 << 32) if v & 0x80000000 else v


def parse_our_extable(vmlinux_path, secs):
    """Return (entry_base_va, [(our_target_va, our_fixup_va), ...]).
    Relative extable: target = &field + s32(field)."""
    for name, addr, off, size in secs:
        if name == "__ex_table":
            with open(vmlinux_path, "rb") as f:
                f.seek(off)
                data = f.read(size)
            entries = []
            for k in range(size // 8):
                insn, fix = struct.unpack_from("<ii", data, 8 * k)
                pos = addr + 8 * k
                entries.append((pos + insn, pos + 4 + fix))
            return addr, entries
    return None, []


def find_shipped_extable(img, hint_center, expect=2108, max_target=0x1800000):
    """Locate the shipped __ex_table near the anchor-estimated file offset.

    A real extable satisfies: (a) 8-byte entries, insn+fixup relative targets
    inside the text file region, (b) fixup targets cluster in the small .fixup
    region (stddev < 0x10000), (c) run length close to `expect`.
    """
    n = len(img)
    lo = max(8, hint_center - 0x400000)
    hi = min(n - 8 * 16, hint_center + 0x400000)

    def run_at(p):
        fixes = []
        k = 0
        while p + 8 * (k + 1) < n and k < expect * 2:
            insn, fix = struct.unpack_from("<ii", img, p + 8 * k)
            t1, t2 = p + 8 * k + insn, p + 8 * k + 4 + fix
            if not (0 <= t1 < max_target and 0 <= t2 < max_target):
                break
            fixes.append(t2)
            k += 1
        return k, fixes

    best = (0, None)
    p = lo & ~7
    while p < hi:
        k, fixes = run_at(p)
        if k >= expect * 0.5:
            # fixup cluster check
            if fixes:
                fs = sorted(fixes)
                med = fs[len(fs) // 2]
                inside = sum(1 for f in fs if abs(f - med) < 0x20000)
                if inside >= len(fixes) * 0.9 and k > best[0]:
                    best = (k, p)
        p += 8
    return best[1], best[0]


def shipped_targets(img, base_off, count):
    out = []
    for k in range(count):
        insn, fix = struct.unpack_from("<ii", img, base_off + 8 * k)
        pos = base_off + 8 * k
        out.append((pos + insn, pos + 4 + fix))
    return out


def main():
    vmlinux_p, img_p, anchors_p, map_p = sys.argv[1:5]
    secs = elf_sections(vmlinux_p)
    smap = load_map(map_p)
    img = Path(img_p).read_bytes()

    text_filesz = smap["_etext"] - smap["_text"]
    print(f"# text file size: {text_filesz:#x}", file=sys.stderr)

    # --- anchors (columns: vmlinux_file_off, image_file_off) -------------
    rows = []
    for line in Path(anchors_p).read_text().splitlines():
        f = line.split("\t")
        if len(f) < 2:
            continue
        voff, ioff = int(f[0], 16), int(f[1], 16)
        va = None
        for name, addr, soff, size in secs:
            if soff <= voff < soff + size:
                va = addr + (voff - soff)
                break
        if va is not None:
            rows.append((va, ioff))
    rows.sort()
    vas = [r[0] for r in rows]
    print(f"# usable anchors: {len(rows)}", file=sys.stderr)

    def anchor_delta(va, window):
        lo = bisect.bisect_left(vas, va - window)
        hi = bisect.bisect_right(vas, va + window)
        if lo >= hi:
            return None, None, 0
        deltas = sorted(rows[i][1] - rows[i][0] for i in range(lo, hi))
        return deltas[len(deltas) // 2], deltas[-1] - deltas[0], hi - lo

    # --- extable mapping ---------------------------------------------------
    ext_base, our_ext = parse_our_extable(vmlinux_p, secs)
    # anchor-estimate where our extable section lands in the shipped image
    lo = bisect.bisect_left(vas, ext_base - 0x200000)
    hi = bisect.bisect_right(vas, ext_base + 0x200000)
    deltas = sorted(rows[i][1] - rows[i][0] for i in range(lo, hi))
    hint = ext_base + deltas[len(deltas) // 2] if deltas else len(img) // 2
    print(f"# extable hint file off: {hint:#x}", file=sys.stderr)
    sh_base, sh_count = find_shipped_extable(img, hint, expect=len(our_ext))
    print(f"# our extable: {len(our_ext)} entries @va {ext_base:#x} | "
          f"shipped extable: {sh_count} entries @file {hex(sh_base) if sh_base else None}",
          file=sys.stderr)
    m = min(sh_count, len(our_ext)) if sh_base else 0
    deltas_by_entry = []
    for k in range(m):
        oinsn = our_ext[k][0]
        sinsn = shipped_targets(img, sh_base, m)[k][0]
        deltas_by_entry.append((oinsn, sinsn - oinsn))

    def extable_estimate(va):
        """Piecewise-linear interpolation of delta over our-VA.
        Returns (est_file_off, nearest_gap)."""
        if not deltas_by_entry:
            return None, None
        pts = deltas_by_entry
        i = bisect.bisect_left([p[0] for p in pts], va)
        if i == 0:
            t, d = pts[0]
            return va + d, abs(va - t)
        if i == len(pts):
            t, d = pts[-1]
            return va + d, abs(va - t)
        (t0, d0), (t1, d1) = pts[i - 1], pts[i]
        # linear interpolation on VA
        frac = (va - t0) / (t1 - t0) if t1 != t0 else 0.0
        d = d0 + (d1 - d0) * frac
        return int(va + d), min(va - t0, t1 - va)

    # --- data symbols -------------------------------------------------------
    data_syms = ["init_task", "init_cred", "init_nsproxy", "init_user_ns",
                 "init_pid_ns", "init_files", "init_fs", "kmalloc_caches",
                 "security_hook_heads", "init_cred", "memstart_addr",
                 "kimage_voffset", "swapper_pg_dir", "selinux_state",
                 "root_task_group", "__tracepoint_sched_switch"]
    print("\n== DATA ==")
    for n in dict.fromkeys(data_syms):
        if n not in smap:
            print(f"{n:28s} not in System.map")
            continue
        va = smap[n]
        sec = sec_of(secs, va) or "bss?"
        med, spread, cnt = anchor_delta(va, 0x200000)
        if med is None:
            print(f"{n:28s} va={va:#x} sec={sec:14s} NO ANCHORS (bss or isolated)")
            continue
        note = ""
        if n == "init_task":
            cands = []
            start = 0
            while True:
                p = img.find(b"swapper\x00", start)
                if p < 0:
                    break
                cands.append(p - PROBE["task_comm"])
                start = p + 1
            cands = [c for c in cands if 0 <= c < len(img)]
            match = [hex(c) for c in cands if abs(c - (va + med)) < 0x4000]
            note = f"landmark_swapper_candidates={[hex(c) for c in cands]} match={match}"
        print(f"{n:28s} va={va:#x} sec={sec:14s} off={va+med:#10x} "
              f"spread={spread:#x} n={cnt} {note}")

    # --- text symbols via extable ------------------------------------------
    text_syms = ["prepare_kernel_cred", "commit_creds", "core_sys_select",
                 "do_select", "futex_wait_requeue_pi", "futex_lock_pi",
                 "futex_wait_setup", "futex_requeue", "rt_mutex_wait_proxy_lock",
                 "task_blocks_on_rt_mutex", "enforcing_setup",
                 "__arm64_sys_pselect6", "do_sys_select", "do_futex",
                 "futex_wake", "futex_wait", "get_fd_set", "put_fd_set",
                 "set_fd_set", "core_sys_select"]
    print("\n== TEXT (extable-interpolated estimates) ==")
    for n in dict.fromkeys(text_syms):
        if n not in smap:
            print(f"{n:28s} not in System.map")
            continue
        va = smap[n]
        est, gap = extable_estimate(va)
        if est is None:
            print(f"{n:28s} va={va:#x} no extable map")
            continue
        print(f"{n:28s} va={va:#x} -> est_file_off={est:#10x} (interp gap {gap:#x})")

    # delta curve diagnostics: how smooth is the extable delta over text?
    print("\n== extable delta curve (sampled) ==")
    step = max(1, len(deltas_by_entry) // 20)
    for i in range(0, len(deltas_by_entry), step):
        t, d = deltas_by_entry[i]
        print(f"   our_va={t:#x} delta={d:+#x}")


if __name__ == "__main__":
    main()
