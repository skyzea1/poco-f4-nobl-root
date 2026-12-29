#!/system/bin/sh
# Phase 6 validation: runs as uid 0 after init_module(). On 4.19 there is no
# u:r:ksu:s0 domain, so this runs in u:r:kernel:s0 with SELinux kept permissive.
OUT=/data/local/tmp/ksu_setup.out
KSUD=/data/local/tmp/ksud
APK=/data/local/tmp/kernelsu-manager.apk
{
  echo '== ksu setup =='
  date
  echo '--- id ---'
  id
  echo '--- context ---'
  cat /proc/self/attr/current
  echo '--- getenforce ---'
  getenforce
  echo '--- /proc/modules ---'
  cat /proc/modules
  echo '--- grep ksu in /proc/modules ---'
  grep -i -E 'kernelsu|ksu' /proc/modules
  echo '--- /data/adb ---'
  ls -la /data/adb 2>&1
  echo '--- /data/adb/ksu ---'
  ls -la /data/adb/ksu 2>&1
  echo '--- manager apk ---'
  ls -l "$APK" 2>&1
  echo '--- ksud binary ---'
  ls -l "$KSUD" 2>&1
  if [ -x "$KSUD" ]; then
    echo '--- ksud --version ---'
    "$KSUD" --version 2>&1
    echo '--- ksud debug get-sign manager apk (production signature) ---'
    "$KSUD" debug get-sign "$APK" 2>&1
    echo '--- ksud debug info (KernelSU UAPI) ---'
    "$KSUD" debug info 2>&1
    echo '--- ksud debug version ---'
    "$KSUD" debug version 2>&1
    echo '--- ksud debug mark get 1 ---'
    "$KSUD" debug mark get 1 2>&1
  else
    echo 'ksud not staged'
  fi
  echo '--- dmesg ksu ---'
  dmesg 2>/dev/null | grep -i -E 'kernelsu|ksu' | tail -n 80
  echo '--- done ---'
} > $OUT 2>&1
exit 0
