# RootMyPoco — one-click PC tool

Double-click `run.bat` (Windows). Requires Python 3 (any modern install) — the tool
auto-downloads Google platform-tools if adb/fastboot are not found.

## What it does

```
[0] locate adb/fastboot (PATH → C:\platform-tools → auto-download)
[1] check device state (adb or fastboot)
[2] reboot to bootloader
[3] inject: fastboot oem set-gpu-preemption-value 0 androidboot.selinux=permissive
    fallback variants: set-gpu-preemption / set-hw-fence-value
[4] fastboot continue → wait for boot
[5] verify: getenforce == Permissive
[6] install KernelSU Manager v3.2.5 (official GitHub release)
[7] instructions: press Jailbreak → root; then setenforce 1
```

## Payloads (advanced)

If `payloads/ksud` and `payloads/magica` exist in this directory, the tool will push them
to `/data/local/tmp` and offer the manual late-load path. This is how the fully-automatic
jailbreak will work once the 4.19 KernelSU module is built (see `../kernelsu/`).
