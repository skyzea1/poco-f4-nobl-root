#!/system/bin/sh
# Phase 6 validation: runs as uid 0 in the module's u:r:ksu:s0 domain after init_module().
OUT=/data/local/tmp/ksu_setup.out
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
  echo '--- dmesg ksu ---'
  dmesg 2>/dev/null | grep -i -E 'kernelsu|ksu' | tail -n 40
  echo '--- done ---'
} > $OUT 2>&1
exit 0
