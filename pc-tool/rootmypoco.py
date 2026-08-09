#!/usr/bin/env python3
"""
RootMyPoco — one-click no-BL root tool for POCO F4 (munch_global, SM8250).

Chain: fastboot ABL cmdline injection (SELinux permissive) -> boot -> KernelSU Manager
Jailbreak (Magica) -> root. Full details: ../README.md

Use only on devices you own.
"""

import os
import re
import shutil
import subprocess
import sys
import time
import urllib.request
import zipfile
from pathlib import Path

TOOL_DIR = Path(__file__).resolve().parent
REPO_DIR = TOOL_DIR.parent
PAYLOADS_DIR = TOOL_DIR / "payloads"
PLATFORM_TOOLS_URL = "https://dl.google.com/android/repository/platform-tools-latest-windows.zip"
KSU_RELEASE_URL = "https://github.com/tiann/KernelSU/releases/download/v3.2.5/KernelSU_v3.2.5_32525-release.apk"
KSU_APK_PATH = TOOL_DIR / "KernelSU_v3.2.5_32525-release.apk"

INJECTION_VARIANTS = [
    ["fastboot", "oem", "set-gpu-preemption-value", "0", "androidboot.selinux=permissive"],
    ["fastboot", "oem", "set-gpu-preemption", "0", "androidboot.selinux=permissive"],
    ["fastboot", "oem", "set-hw-fence-value", "0", "androidboot.selinux=permissive"],
]

CYAN = "\033[96m"
GREEN = "\033[92m"
YELLOW = "\033[93m"
RED = "\033[91m"
BOLD = "\033[1m"
RESET = "\033[0m"


def c(msg):  print(f"{CYAN}{msg}{RESET}")
def ok(msg): print(f"{GREEN}{msg}{RESET}")
def warn(msg): print(f"{YELLOW}{msg}{RESET}")
def err(msg): print(f"{RED}{msg}{RESET}")
def bold(msg): print(f"{BOLD}{msg}{RESET}")


def sh(args, timeout=60):
    """Run a command as a list (no shell), return (returncode, stdout+stderr text)."""
    try:
        r = subprocess.run(args, capture_output=True, text=True, timeout=timeout)
        return r.returncode, (r.stdout or "") + (r.stderr or "")
    except subprocess.TimeoutExpired:
        return -1, f"TIMEOUT after {timeout}s: {args}"
    except Exception as e:
        return -1, f"ERROR: {e}"


def find_adb_fastboot():
    """Locate adb/fastboot: PATH -> common dirs -> auto-download. Returns (adb, fastboot)."""
    adb = shutil.which("adb")
    fb = shutil.which("fastboot")
    if adb and fb:
        return adb, fb
    for d in [TOOL_DIR / "platform-tools", Path(r"C:\platform-tools"),
              Path.home() / "platform-tools"]:
        a, f = d / "adb.exe", d / "fastboot.exe"
        if a.exists() and f.exists():
            return str(a), str(f)
    warn("adb/fastboot not found. Downloading Google platform-tools (~5 MB)...")
    zpath = TOOL_DIR / "platform-tools.zip"
    try:
        urllib.request.urlretrieve(PLATFORM_TOOLS_URL, zpath)
        with zipfile.ZipFile(zpath) as z:
            z.extractall(TOOL_DIR)
        zpath.unlink()
    except Exception as e:
        err(f"Failed to download platform-tools: {e}")
        err("Download manually from https://developer.android.com/tools/releases/platform-tools and put adb.exe/fastboot.exe on PATH, then re-run.")
        sys.exit(1)
    a, f = TOOL_DIR / "platform-tools" / "adb.exe", TOOL_DIR / "platform-tools" / "fastboot.exe"
    if a.exists() and f.exists():
        return str(a), str(f)
    err("platform-tools extraction failed.")
    sys.exit(1)


def device_state(adb, fastboot):
    """Return 'adb' if a device is in adb mode, 'fastboot' if in fastboot, else None."""
    rc, out = sh([adb, "devices"])
    if rc == 0:
        for line in out.splitlines():
            if line.strip() and not line.startswith("*") and "\tdevice" in line:
                return "adb"
    rc, out = sh([fastboot, "devices"])
    if rc == 0 and out.strip():
        return "fastboot"
    return None


def wait_for(adb, fastboot, mode, timeout=120):
    c(f"Waiting for device in {mode} mode (up to {timeout}s)...")
    start = time.time()
    while time.time() - start < timeout:
        if device_state(adb, fastboot) == mode:
            ok(f"Device in {mode} mode detected.")
            return True
        time.sleep(2)
    return False


def getenforce(adb):
    rc, out = sh([adb, "shell", "getenforce"])
    if rc != 0:
        return None
    return out.strip().lower()


def main():
    bold("\n=== RootMyPoco — POCO F4 (munch) no-BL root ===")
    warn("WARNING: Temporary root. Lost on full reboot (soft reboot preserves it).")
    warn("Only for devices you own. Running an exploit chain — you accept the risk.\n")

    adb, fastboot = find_adb_fastboot()
    ok(f"adb:      {adb}")
    ok(f"fastboot: {fastboot}")

    # ---- Step 0: device state ------------------------------------------------
    state = device_state(adb, fastboot)
    if state is None:
        err("No device found in adb or fastboot mode.")
        err("Connect your phone via USB, enable Developer options -> USB debugging,")
        err("then re-run. (If it is already in fastboot, that works too.)")
        sys.exit(1)
    ok(f"Device found in {state} mode.")

    # ---- Step 1: reboot to bootloader ---------------------------------------
    if state == "adb":
        c("\n[1/6] Rebooting to bootloader...")
        sh([adb, "reboot", "bootloader"])
        if not wait_for(adb, fastboot, "fastboot", timeout=90):
            err("Phone did not reach fastboot. Check USB drivers, then re-run.")
            sys.exit(1)
    else:
        c("\n[1/6] Already in fastboot mode.")

    # ---- Step 2: inject permissive ------------------------------------------
    c("[2/6] Injecting SELinux permissive via ABL cmdline (trying known variants)...")
    injected = False
    for variant in INJECTION_VARIANTS:
        pretty = " ".join(variant[1:])
        rc, out = sh([fastboot] + variant[1:])
        text = out.strip()
        ok(f"    {pretty}")
        if "OKAY" in text or (rc == 0 and "FAILED" not in text.upper()):
            ok(f"    -> {text[:80] or 'OK'}")
            injected = True
            break
        warn(f"    -> {text[:120] or '(no output)'}")
    if not injected:
        err("\nAll injection variants FAILED on this bootloader.")
        err("The phone will still boot normally. Options:")
        err("  - This ABL may be patched (needs SPL before Feb 2026).")
        err("  - Check XDA thread for newer command variants.")
        err("  - Fallback: GhostLock kernel port (see docs/research.md).")
        # still continue the phone to normal boot
        sh([fastboot, "continue"])
        sys.exit(2)

    # ---- Step 3: boot --------------------------------------------------------
    c("[3/6] Booting (fastboot continue)...")
    sh([fastboot, "continue"])
    if not wait_for(adb, fastboot, "adb", timeout=180):
        err("Phone did not come back to adb. Give it a moment, then re-run.")
        sys.exit(1)
    time.sleep(3)  # let adbd settle

    # ---- Step 4: verify permissive ------------------------------------------
    c("[4/6] Verifying SELinux state...")
    mode = getenforce(adb)
    if mode == "permissive":
        ok("SELinux is PERMISSIVE. Exploit chain is open.")
    elif mode == "enforcing":
        warn("SELinux is still ENFORCING — injection did not take effect.")
        warn("Try the variants manually or check the XDA thread. Continuing anyway...")
    else:
        warn(f"Could not read getenforce ({mode!r}). Continuing...")

    # ---- Step 5: install KernelSU Manager ------------------------------------
    c("[5/6] Ensuring KernelSU Manager is installed...")
    rc, out = sh([adb, "shell", "pm", "list", "packages", "me.weishu.kernelsu"])
    if "me.weishu.kernelsu" in out:
        ok("KernelSU Manager already installed.")
    else:
        if not KSU_APK_PATH.exists():
            c("    Downloading official KernelSU v3.2.5 APK...")
            try:
                urllib.request.urlretrieve(KSU_RELEASE_URL, KSU_APK_PATH)
            except Exception as e:
                err(f"    Download failed: {e}")
                err("    Grab the APK from https://github.com/tiann/KernelSU/releases and install it manually.")
                KSU_APK_PATH.unlink(missing_ok=True)
                sys.exit(1)
        ok("    Installing APK...")
        rc, out = sh([adb, "install", "-r", str(KSU_APK_PATH)])
        if "Success" in out:
            ok("    Installed.")
        else:
            warn(f"    Install output: {out.strip()[:160]}")

    # ---- Step 5.5: optional payload push --------------------------------------
    ksud = PAYLOADS_DIR / "ksud"
    magica = PAYLOADS_DIR / "magica"
    if ksud.exists() and magica.exists():
        c("[+] payloads/ found — pushing ksud + magica (advanced mode)...")
        for p in (ksud, magica):
            sh([adb, "push", str(p), "/data/local/tmp/"])
            sh([adb, "shell", "chmod", "777", f"/data/local/tmp/{p.name}"])
        ok("    Pushed. You can run:  adb shell /data/local/tmp/magica  then  adb shell /data/local/tmp/ksud late-load")

    # ---- Step 6: instructions ------------------------------------------------
    bold("\n[6/6] DONE — final steps on the phone:")
    ok("  1. Open the KernelSU Manager app")
    ok("  2. Press the orange 'Jailbreak' button (it may take a few seconds)")
    ok("  3. Verify: adb shell su -c id   ->  uid=0(root)")
    ok("  4. Restore security: adb shell su -c setenforce 1")
    warn("\nRemember: this root is temporary. A full reboot removes it; a soft reboot keeps it.")
    warn("Modules stay in /data/adb/modules and reactivate after re-root + soft reboot.")
    warn("Do NOT install any 'GhostLock' or 'root' APKs from random Telegram/DM links.")


if __name__ == "__main__":
    main()
