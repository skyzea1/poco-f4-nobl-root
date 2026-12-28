#!/usr/bin/env bash
# Build munch-s-oss (4.19.157) with the SHIPPED device config to recover a
# symbol table that Xiaomi stripped from the factory kernel.Image.
#
# Runs anywhere (GitHub Actions runner, Codespace, WSL):
#   bash tools/build_kernel.sh
#
# Layout (override with env: WORK=... SRC=... OUT=...):
#   $WORK/src              kernel source tree (tarball of MiCode munch-s-oss)
#   $WORK/out              System.map, symbols-nm.txt, build.log, stubs
#   default WORK=$HOME/f4build; the script fetches the source tarball itself.
#
# Why KALLSYMS/DEBUG_INFO off: we only need symbol ADDRESSES (nm/System.map of
# the unstripped vmlinux). KALLSYMS forces 3 extra relinks (OOM source) and
# DEBUG_INFO balloons link memory without changing .text/.data layout.
set -uo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
SHIPPED_CONFIG="$REPO/firmware/kernel.config"
WORK="${WORK:-$HOME/f4build}"
SRC="${SRC:-$WORK/src}"
OUT="${OUT:-$WORK/out}"

if [ ! -f "$SHIPPED_CONFIG" ]; then
  echo "FATAL: shipped config not found at $SHIPPED_CONFIG" >&2
  exit 1
fi

if [ ! -e "$SRC/Makefile" ]; then
  echo "==> fetching munch-s-oss source tarball"
  mkdir -p "$WORK"
  curl -sfL -o "$WORK/munch.tar.gz" \
    https://github.com/MiCode/Xiaomi_Kernel_OpenSource/archive/refs/heads/munch-s-oss.tar.gz
  rm -rf "$SRC"
  mkdir -p "$SRC"
  tar -xzf "$WORK/munch.tar.gz" -C "$SRC" --strip-components=1
fi

export ARCH=arm64
export CROSS_COMPILE=aarch64-linux-gnu-

# Toolchain self-install (idempotent; no-op where already present).
if ! command -v clang-14 >/dev/null || ! command -v aarch64-linux-gnu-ld >/dev/null \
   || ! command -v flex >/dev/null || ! command -v bison >/dev/null; then
  echo "==> installing toolchain (clang-14, aarch64 cross, deps)"
  sudo apt-get update -qq
  sudo apt-get install -y -qq clang-14 gcc-aarch64-linux-gnu binutils-aarch64-linux-gnu \
    cpio kmod bc libssl-dev python-is-python3 flex bison
fi

# CC must be passed on the make COMMAND LINE: the Xiaomi Makefile hardcodes
# `CC = python gcc-wrapper.py $(REAL_CC=gcc)`, which beats env vars. A CLI
# variable overrides it (and bypasses the py2 wrapper entirely).
MAKEARGS="ARCH=arm64 CC=clang-14 CROSS_COMPILE=aarch64-linux-gnu-"

mkdir -p "$OUT"
cd "$SRC"

echo "==> patch 0a: port Xiaomi's py2 gcc-wrapper.py to python3 (it wraps every CC call)"
python3 - <<'EOF'
from pathlib import Path
p = Path('scripts/gcc-wrapper.py')
t = p.read_text()
if 'python2' in t.splitlines()[0]:
    t = t.replace('#! /usr/bin/env python2', '#! /usr/bin/env python3')
    t = t.replace('print "error, forbidden warning:", m.group(2)',
                  'print("error, forbidden warning:", m.group(2))')
    t = t.replace('        for line in proc.stderr:\n            print line,\n            interpret_warning(line)',
                  '        for raw in proc.stderr:\n'
                  '            line = raw.decode("utf-8", "replace")\n'
                  '            sys.stderr.write(line)\n'
                  '            interpret_warning(line)')
    t = t.replace("            print args[0] + ':',e.strerror",
                  "            print(args[0] + ':', e.strerror)")
    t = t.replace("            print 'Is your PATH set correctly?'",
                  "            print('Is your PATH set correctly?')")
    t = t.replace("            print ' '.join(args), str(e)",
                  "            print(' '.join(args), str(e))")
    p.write_text(t)
    print('gcc-wrapper.py ported to python3')
else:
    print('gcc-wrapper.py already ported')
EOF

echo "==> patch 0b: add \$(success,...) to kconfig (init/Kconfig uses it; Xiaomi's OSS kconfig lacks it)"
python3 - <<'EOF'
from pathlib import Path
p = Path('scripts/kconfig/preprocess.c')
t = p.read_text()
if '#include <sys/wait.h>' not in t:
    t = t.replace('#include <stdlib.h>', '#include <stdlib.h>\n#include <sys/wait.h>')
if 'do_success' not in t:
    fn = '''
static char *do_success(int argc, char *argv[])
{
	FILE *p;
	char buf[256];
	int status;

	p = popen(argv[0], "r");
	if (!p) {
		perror(argv[0]);
		exit(1);
	}

	/* drain stdout so the command cannot block on a full pipe */
	while (fread(buf, 1, sizeof(buf), p) > 0)
		;

	status = pclose(p);
	if (status == -1 || !WIFEXITED(status) || WEXITSTATUS(status) != 0)
		return xstrdup("n");

	return xstrdup("y");
}

static char *do_shell(int argc, char *argv[])
'''
    t = t.replace('static char *do_shell(int argc, char *argv[])\n', fn, 1)
    t = t.replace('\t{ "shell",\t1,\t1,\tdo_shell },',
                  '\t{ "shell",\t1,\t1,\tdo_shell },\n\t{ "success",\t1,\t1,\tdo_success },')
    p.write_text(t)
    print('preprocess.c: added do_success')
else:
    print('preprocess.c: do_success already present')
EOF
rm -f scripts/kconfig/conf scripts/kconfig/*.o scripts/kconfig/zconf.tab.c

echo "==> patch 0c: fix invalid C (implicit int extern) in vendor smp.c"
python3 - <<'EOF'
from pathlib import Path
p = Path('arch/arm64/kernel/smp.c')
t = p.read_text()
old = 'extern in_long_press;'
new = 'extern int in_long_press;'
if old in t:
    p.write_text(t.replace(old, new)); print('fixed smp.c extern in_long_press')
else:
    print('smp.c already fixed / absent')
EOF

echo "==> preparing .config from shipped config"
cp "$SHIPPED_CONFIG" .config
scripts/config --file .config --disable LOCALVERSION_AUTO
scripts/config --file .config --disable DEBUG_INFO
if [ "${KEEP_KALLSYMS:-0}" = "1" ]; then
  # KernelSU build path: struct module layout (and therefore the genksyms
  # CRC of module_layout) depends on CONFIG_KALLSYMS*; keep the shipped
  # values so Module.symvers CRCs match the stock kernel.
  echo "==> KEEP_KALLSYMS=1: keeping shipped KALLSYMS/KALLSYMS_ALL/KALLSYMS_BASE_RELATIVE"
else
  scripts/config --file .config --disable KALLSYMS
  scripts/config --file .config --disable KALLSYMS_ALL
  scripts/config --file .config --disable KALLSYMS_BASE_RELATIVE
fi
make $MAKEARGS olddefconfig 2>&1 | tail -3

echo "==> patch 1: vendor trace-header include paths"
python3 - <<'EOF'
import os, re, pathlib
n = 0
for p in pathlib.Path('.').rglob('*.h'):
    t = p.read_text(errors='replace')
    if not re.search(r'^#define\s+TRACE_INCLUDE_PATH\s+\.\s*$', t, re.M):
        continue
    rel = os.path.relpath(str(p.parent), 'include/trace').replace('\\', '/')
    t2 = re.sub(r'^#define\s+TRACE_INCLUDE_PATH\s+\.\s*$',
                f'#define TRACE_INCLUDE_PATH {rel}', t, count=1, flags=re.M)
    if t2 != t:
        p.write_text(t2); n += 1
print(f'patched {n} header(s)')
EOF

echo "==> patch 2: downgrade blanket -Werror (clang-14 vs vendor clang-10)"
python3 - <<'EOF'
import pathlib, re
pat = re.compile(r'(^|\s)-Werror(\s|$)')
n = 0
for p in list(pathlib.Path('.').rglob('Makefile')) + list(pathlib.Path('.').rglob('Kbuild')):
    t = p.read_text(errors='replace')
    t2 = pat.sub(lambda m: m.group(1) + '-Wno-error' + m.group(2), t)
    if t2 != t:
        p.write_text(t2); n += 1
print(f'downgraded in {n} file(s)')
EOF

echo "==> patch 3: GSI genksyms packed return type"
python3 - <<'EOF'
from pathlib import Path
p = Path('drivers/platform/msm/gsi/gsi.c')
if p.exists():
    t = p.read_text()
    old = 'static union __packed gsi_channel_scratch __gsi_update_mhi_channel_scratch('
    new = 'static union gsi_channel_scratch __gsi_update_mhi_channel_scratch('
    if old in t:
        p.write_text(t.replace(old, new, 1)); print('fixed gsi.c')
    else:
        print('gsi.c: pattern already fixed or absent')
EOF

echo "==> patch 4: drop __rticdata (RTIC .bss.rtic section breaks ADRP range with modern ld; symbol-recovery build does not need RTIC placement)"
python3 - <<'EOF'
from pathlib import Path
p = Path('security/selinux/hooks.c')
t = p.read_text()
old = 'struct selinux_state selinux_state __rticdata;'
new = 'struct selinux_state selinux_state;'
if old in t:
    p.write_text(t.replace(old, new, 1)); print('fixed selinux_state placement')
elif new in t:
    print('selinux_state already fixed')
else:
    raise SystemExit('selinux_state declaration not found!')
EOF

echo "==> patch 5: stub stripped-techpack symbols (drm_sysfs references them; implementations lived in techpack/* which Xiaomi removed from the OSS tree)"
cat > drivers/gpu/drm/drm_stubs.c <<'EOF'
/*
 * Link-time stubs for techpack symbols stripped from the OSS release.
 * The SHIPPED config builds drm_sysfs.o (and friends) into vmlinux with
 * references to techpack/display functions that are not published in
 * munch-s-oss. This vmlinux is used ONLY for symbol recovery/alignment —
 * never booted — so the stubs just satisfy the linker.
 */
#include <linux/kernel.h>
EOF
grep -q 'drm_stubs.o' drivers/gpu/drm/Makefile || echo 'obj-y += drm_stubs.o' >> drivers/gpu/drm/Makefile

build_once () {
  make $MAKEARGS -j2 vmlinux > "$OUT/build.log" 2>&1
  rc=$?
  if [ $rc -ne 0 ]; then
    echo "-- pass -j2 failed (rc=$rc), retrying serially"
    make $MAKEARGS -j1 vmlinux >> "$OUT/build.log" 2>&1
    rc=$?
  fi
  return $rc
}

for attempt in 1 2 3 4 5; do
  echo "==> build attempt $attempt"
  if build_once; then
    echo "==> LINK OK"
    break
  fi
  UNDEF=$(grep -oP "undefined reference to \`\K[A-Za-z0-9_]+" "$OUT/build.log" | sort -u)
  if [ -z "$UNDEF" ]; then
    echo "==> build failed with NO undefined-symbol errors (real failure):"
    tail -50 "$OUT/build.log"
    exit 1
  fi
  echo "-- undefined symbols this round:"
  echo "$UNDEF" | sed 's/^/     /'
  { echo; echo "/* auto-stubs round $attempt */"
    echo "$UNDEF" | while read -r s; do echo "long $s(void) { return 0; }"; done
  } >> drivers/gpu/drm/drm_stubs.c
done

if [ ! -f vmlinux ]; then
  echo "==> STUB LOOP EXHAUSTED, still failing:"
  tail -60 "$OUT/build.log"
  exit 1
fi

echo "==> collecting outputs"
nm -n vmlinux > "$OUT/symbols-nm.txt"
cp System.map "$OUT/System.map"
cp "$OUT/build.log" "$OUT/build-final.log" 2>/dev/null || true
cp drivers/gpu/drm/drm_stubs.c "$OUT/drm_stubs.c"
ls -la vmlinux System.map
wc -l "$OUT/symbols-nm.txt" "$OUT/System.map"

# Align rebuilt symbols onto the shipped Image (string-literal anchors).
# kernel.Image lives either in $WORK/extracted (manual layout) or the repo
# firmware/ dir (CI layout).
SHIP_IMG=""
for cand in "$WORK/extracted/kernel.Image" "$REPO/firmware/kernel.Image"; do
  [ -f "$cand" ] && SHIP_IMG="$cand" && break
done
if [ -n "$SHIP_IMG" ]; then
  echo "==> aligning symbols to shipped Image ($SHIP_IMG)"
  ( cd "$REPO" && python3 tools/align_vmlinux.py "$SRC/vmlinux" "$SHIP_IMG" )
  cp "$REPO/anchors.tsv" "$OUT/anchors.tsv" 2>/dev/null || true
else
  echo "!! shipped kernel.Image not found — skipping alignment"
fi
echo "==> BUILD DONE — outputs in $OUT"
