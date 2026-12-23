# Munch stack-stamping port — remote-built research candidate

**Status: compiled in GitHub Actions, NOT yet run on the phone. No munch root is claimed.**

This is an auditable munch adaptation of the newer 4.19 stack-stamping family
(`mouyase/...-alioth` / `Repobor/...-thyme`), not the old pselect direct-write route.
The source is GPL-2.0-only with upstream attribution retained in `gl12_munch.c`.

## Munch calibration in `target_munch_stamp.h`

The target profile was recovered from the exact supplied `firmware/kernel.Image`
with `vmlinux-to-elf` (135,665 symbols), independently cross-checked against munch
disassembly. Key values:

| Symbol | Image offset |
|---|---:|---:|
| `init_task` | `0x2d9c1c0` |
| `init_cred` | `0x2dabe18` |
| `init_thread_union` / `init_stack` | `0x2d80000` |
| `selinux_state` | `0x3b12000` (`enforcing` is byte `+1`; root stage writes aligned base) |
| `__schedule` | `0x148e930`, length `0xdf8` |
| `__arm64_sys_sched_setscheduler` | `0x827a0`, length `0x38` |
| `kallsyms_lookup_name` | `0x1263a0` |

Static disassembly of the munch ELF places the futex `rt_mutex_waiter` at
`SP0 - 0x198` and the `MCAST_BLOCK_SOURCE` 264-byte stack copy at `SP0 - 0x210`.
Therefore `STAMP_DEPTH - WAITER_DEPTH = 0x78`, and waiter fields land at
`buf + 0x78 + field_offset`. This matches alioth's relative geometry but is **not**
a copied offset table. Absolute top-relative VMAP-stack depths remain to be measured
on the exact device; the code uses only the statically verified relative delta.

## Safety changes over the alioth reference

- Munch KASLR anchors from the actual 512,596-sample munch KIP histogram.
- Candidate slides are scored by exact calibrated-anchor hits, with a runner-up
  margin gate; the inherited per-anchor voting could favor a wrong 2 MiB bucket.
- `current` comes only from `__schedule` `x25` after its `mrs` load, with
  `x20 == x25` agreement for the winning value. The unsafe v1 fallback is not used.
- The current leak is sampled twice and must return the same pointer; any failure
  exits before a write stage.
- Root stages are single-attempt per clean boot; the final stage requires cleanup
  `cal-ret=-110` and stops on failure. Do not loop or reuse a boot after an anomaly.
- The first-requeue gate is `-EDEADLK`, never `-EAGAIN`.

## Build

GitHub Actions workflow `.github/workflows/build-munch-stamp.yml` builds with NDK r29,
API 31, `-fPIE -pie -pthread`. No local or WSL build is used. The verified artifact is
stored under `research/poco-f4-nobl-root/` after download from the successful run.

Final hardened build: Actions run `51183116685`, commit `ba020a0`, artifact
`munch-stamp` 43,088 bytes, SHA-256
`6e13f3341263bd1d807859f76729888b27b13e2fc7f61561145d69c8d9c6aba7`.
Leak-only probe build: Actions run `51181206590`, commit `4e1a3be`, artifact
`munch-perf-leak` 11,680 bytes, SHA-256
`00028d1f77b9d7652cb381f6735d82b665f55199982b2a82302cfa0987c16759`.

## Required staged validation — not yet performed

1. Push only the leak-only probe `munch-perf-leak` from `ghostlock/probes/` and run
   `munch-perf-leak leak`. Require two identical canonical KASLR/current results.
   This is read-only sampling and does not enter any futex or write stage.
2. Only after reviewing that log: run `munch-stamp leak` (mode 6) on a fresh boot.
   Mode 6 returns before stamping. **Do not run `noop` or unknown modes as dry runs.**
3. Confirm the runtime `WAITER_DEPTH`/`STAMP_DEPTH` with a dedicated perf depth probe
   and record the exact build. The relative `+0x78` is statically supported; absolute
   depths and the untouched state of the leaked stack scratch page are still
   unmeasured on munch.
4. Only then consider a single harmless write-oracle stage, then r1/r2 with fresh
   boots and strict stop criteria from the research reports. Any panic means reboot,
   collect evidence, and do not automatically retry.

The public sibling success reports are maintainer claims, not munch validation. The
low-trust December munch README was reviewed and rejected as a payload/trigger
specification; see `research/poco-f4-nobl-root/munch-claim-review/REPORT.md`.

## Device validation log — 2026-12-24

- **Read-only perf leaks: PASS.** Remote-built probe recovered KASLR slide
  `0x1210400000` / text `0xffffff9218480000` with 651 anchor hits versus 221
  runner-up, and `current` with 57 `__schedule` hits and 40 `x25==x20` agreements.
- **Port exact `leak` mode: PASS.** Hardened build `b695a42` returned before any
  stamping. Two consecutive samples agreed on text `0xffffff9218480000` and
  `current=0xffffffd008b6b3c0` (61/98 hits/agree34, then 79/114 hits/agree47).
  Boot ID and enforcing state were unchanged.
- **Write-oracle mode 99: kernel panic/reboot.** Durable markers reached
  `r1-start`/`pre-trigger`; stack vote was strong; `setsockopt` returned expected
  `-99` after the stack copy. The phone rebooted during the H_B trigger.
- **Stack-only diagnostic mode 98: kernel panic/reboot.** All write targets were
  inside W's leaked stack scratch page, yet the trigger still rebooted the phone.
  Durable trace: `w-stack-votes=3297/3309`, base `0xffffff8034640000`,
  `stamp-ret=-99`, reached `pre-trigger`. No oracle write was verified.

Conclusion: the munch perf leaks are validated, but the inherited stamp/trigger
geometry is not yet valid on munch. Do not run root mode28 again until the trigger
panic is diagnosed (likely absolute stamp alignment or scratch-page contents).
After both diagnostic reboots the phone recovered automatically and remained
enforcing. No root was achieved on munch.

## Follow-up validation — runtime stack probe and first confirmed write

- Remote-built perf depth probe measured actual munch addresses in the same thread:
  waiter `0xffffff803541bcd8`, MCAST destination `0xffffff803541bc60`,
  `waiter-dest=120` bytes. Static `+0x78` geometry is therefore runtime-confirmed.
- Using `init_task + TASK_PI_WAITERS` (`0x2d9ca80`) as the fake zero `rt_mutex`
  instead of W's reused VMAP stack page fixed the trigger panic in the generic path.
- **First confirmed munch kernel write:** build `4303449`, mode `seldel` (generic
  path mode27), on boot `efe906a5-…`. Durable trace reached `post-trigger`; the phone
  stayed online on the same boot ID and `/sys/fs/selinux/enforce` changed from
  `Enforcing` to `Permissive`. This validates the stamp → H_B chainwalk →
  `rb_erase_cached` write primitive on munch.
- Build `490dc47` repeated the SELinux write successfully on boot `51933dd0-…`.
- The credential stage (`sudo` mode24, then a retry with `spincred` mode17 after a
  reboot) still panicked/rebooted at the trigger. No `uid=0` was observed. Root-stage
  path or leaked `current` task pointer remains to be diagnosed.
- Post-panic `/data/local/tmp` copies can be corrupted; always re-push, `sync`, and
  verify `sha256sum` before each run.

Phone recovered automatically and remained ADB shell uid 2000, SELinux Enforcing.
The project is still not rooted; the next step is validating the leaked `current`
task address and switching the credential stage to the proven generic trigger path.

## Round 2 validation — 2026-12-24

- Added a `getuid` perf probe that reads `x8` only at `__arm64_sys_getuid+0x04/+0x08`
  (after `mrs x8, sp_el0`, before `x8` is replaced by the cred pointer). On boot
  `f4631b35-…` it returned `current=0xffffffd4631c0000` with 16 hits, independently
  agreeing with the `__schedule` `x25` result from the same run.
- Confirmed `seldel` (generic SELinux stage) works on fresh boot `cf494c26-…`:
  Enforcing → Permissive on the same boot ID.
- **Fresh-boot `spincred` (mode17) survived and stayed alive.** It reached
  `pre-trigger`, stamped with `stamp-ret=-99`, and the logger kept ticking; the
  process was manually killed after inspection. Its `/proc/<pid>/status` still showed
  Uid 2000, but that interface reads the original real credentials and mode17
  deliberately makes no syscall after the swap, so `euid=0` was not independently
  observed.
- `sudo` (mode24) on a fresh boot still panicked before `post-trigger`. A second
  stage on the same boot is invalid anyway because the first stage dirties the
  `init_task.pi_waiters` fake lock.

Next: gate the credential stage on agreement between the `__schedule` and `getuid`
current leaks, and add a marker that observes `geteuid()` immediately after the
cred-pointer write without executing a credential-commit syscall. No root is claimed.

## Round 3 — credcheck diagnostic

- Exposed generic mode7 as `credcheck`: same `current->cred = init_cred` pointer write,
  followed only by a userspace delay and a direct `geteuid()` observation, avoiding
  the `setresgid/setresuid/commit_creds` path used by `sudo`.
- Build `0ef35a7` (hash verified on device) was tested on fresh boot `bd588ad7-…`.
  It panicked during the trigger before `post-trigger`; durable trace ended at
  `pre-trigger`, with leaked target `0xfffffff8507e87e8` (a page-aligned candidate
  `current` plus `0x7e8`).
- A previously survived fresh-boot `spincred` used a non-page-aligned candidate
  `0xffffffd44fb733c0`. This suggests the credential-stage failure may be an
  unreliable `current` candidate rather than the write target offset. Gate the
  credential write on independent `__schedule` + `getuid` agreement and reject
  suspicious page-aligned candidates unless confirmed by another source.

Phone recovered automatically; no root was observed. The next concrete task is to
integrate the validated `getuid` leak into `gl12_munch.c` and require both leaks to
agree before any `current->cred` write.

## Round 4 — dual-leak gate and remaining credential blocker

- Build `084c478` integrates the `getuid` x8 leak and requires agreement with the
  twice-confirmed `__schedule x25` result before any write.
- Fresh-boot `credcheck` logged `current-dual-confirmed`, then reached `stamped`,
  `stamp-ret=-99`, `pre-trigger`, and panicked with a plausible non-aligned target:
  `pc=0xffffff949422be18` (`init_cred`), `target=0xfffffff3ce4f3ba8` (`current+0x7e8`).
- Therefore the wrong-current hypothesis is ruled out. The remaining likely cause is
  the write primitive's unavoidable collateral store at `pc+8 = init_cred+8`:
  munch has `CONFIG_STRICT_KERNEL_RWX=y`, and `init_cred` may be in read-only
  after-init data. r1 succeeds because its `pc=init_stack` is writable.
- Next: verify `init_cred`'s section/permissions in the recovered ELF and choose a
  writable credential target or a write shape without a read-only collateral store.

Phone recovered healthy; no root was achieved.

## Round 5 — init_cred permission check and revised credential diagnosis

- Parsed the recovered munch ELF directly. `init_cred` is at
  `0xffffff800ae2be18`, section `.kernel2`, section flags `0x7` (WRITE|ALLOC|EXEC),
  mapping to a writable `PT_LOAD` segment. It lies **outside** both `__start_rodata`
  (`0xffffff8009600000`) and `__start_ro_after_init..__end_ro_after_init`
  (`0xffffff800a704418..0xffffff800a708bb1`). The read-only collateral hypothesis is
  therefore ruled out for `init_cred`.
- Re-examined control flow: modes 7 and 17 enter special userspace-spin branches
  before the ordinary `post-trigger` marker. Thus a trace ending at `pre-trigger`
  does not prove the fault occurred inside the trigger.
- Fresh-boot mode17 wrote the cred pointer and then survived indefinitely while
  making no syscalls. Mode7 wrote the same target, spun in userspace, then panicked
  on its first credential-reading syscall (`geteuid`) before writing its
  `spin done euid=` marker. The likely state is that `current->cred` was replaced but
  `current->real_cred` remained the old uid-2000 pointer, and the half-swapped
  credential state faults when a syscall path touches it (munch has
  `CONFIG_REFCOUNT_FULL=y` and `CONFIG_PANIC_ON_REFCOUNT_ERROR=y`).
- Next: test a credential-independent syscall after the write, then a single write
  targeting `real_cred`, and design a two-field credential update that does not reuse
  a dirtied fake lock. No root has been verified.

## Round 6 — distinct fake locks and fail-closed leak gate

- Added disjoint zero fake-lock regions for same-boot multi-stage root:
  - stage r1 (`seldel`, mode27): `init_task + 0x8c0` (PI waiters, existing)
  - stage real_cred (`realcred`, mode18): `init_task + 0x900`
  - stage cred (`cred2`, mode97): `init_task + 0x940`
- Build `cd795a3` was hash-verified and run on clean boot `e951dee3-…`.
- The dual-leak gate **correctly refused all writes** (`current-dual-disagree-fail-closed`)
  because the in-port `getuid` register leak found zero accepted candidates even
  though the standalone probe had succeeded. SELinux stayed Enforcing and boot ID
  was unchanged. No fake lock was dirtied.
- This is a safe fail-closed outcome, not a root attempt. Next: debug why the port's
  `collect(mode4)` yields no canonical `x8` candidates at `getuid+0x04/+0x08`
  (instrument raw offsets/registers), then resume the three-stage same-boot chain.

No root was achieved; phone stayed healthy and enforcing.

## Round 7 — three-stage same-boot chain reaches uid=0/euid=0

- Raw getuid-window samples proved that munch only reports getuid IPs at
  `+0x00/+0x14/+0x18`, where `x8` is the IP itself or return value `0x7d0`.
  The getuid leak is therefore diagnostic-only and disabled during writes; the
  twice-confirmed `__schedule x25` leak is the authoritative gate.
- Build `7c62dd9` (SHA-256 `1ab8e463…`) ran three sequential stages on boot
  `b3124f3a-7547-4dd8-bf02-05ed2906e72e`:
  1. `seldel` with fake lock `init_task+0x8c0`: Enforcing → Permissive, same boot.
  2. `realcred` with fake lock `init_task+0x900`: wrote `init_cred` to
     `current->real_cred`; survived and returned.
  3. `cred2` with fake lock `init_task+0x940`: wrote `init_cred` to `current->cred`.
     Durable trace recorded **`post-trigger uid=0 euid=0 gid=1414778088`** and
     `after-write`.
- This is the first verified munch credential-level root result: the kernel
  reported real and effective uid 0. The gid is corrupted because the rb-erase
  collateral store writes the target address into `init_cred+8`.
- The process then panicked in the inherited generic path, which attempts
  `setresgid/setresuid` after seeing euid 0. That commit/cleanup path is not yet
  usable as a stable root shell. Phone rebooted automatically and remained healthy.

Status: **credential-level temporary root verified in-kernel; stable root shell still
pending.** Next: bypass the panicking `setresgid` path, fork a child directly from
the root-credential process, and validate `/system/bin/id` in that child.

## Round 8 — usable temporary root verified

Build `55b95a4` added a dedicated mode97 success path that skips the panicking
`setresgid/setresuid` cleanup and forks children directly from the root-credential
process. On clean boot `bde4b5e6-a712-464c-b2a8-4083c4b796ca`, the same three stages
(`seldel` → `realcred` → `cred2`) succeeded without a reboot:

```text
post-trigger uid=0 euid=0 gid=1371875944 hb_ret=0 hb_done=0
after-write
root-cred-pair-active
root-id-child=5507 status=0x0
root-shell-start
root-shell-child=5508 status=0x0
root-shell-done

uid=0(root) gid=0(root) egid=0(root) groups=1371875944(root) context=u:r:kernel:s0
ROOT_SHELL_OK
Permissive
Uid: 0 0 0 0
Gid: 1371875944 1371875944 1371875944 1371875944
CapEff: 0000003fffffffff
```

Both root children exited with status 0. The parent process stayed alive on the same
boot ID. This is a verified usable **temporary in-memory root**: uid/euid/suid/fsuid
are all 0 with full effective capabilities and a working root shell child. The
supplementary gid is corrupted by the collateral store; uid-0 operations work, but
gid-dependent userspace tools may warn. Root is lost on reboot; no partition or
boot image was modified.

## Round 9 — stabilization experiments (not yet verified as root session)

- Credential field mapping from munch disassembly: `uid@0x04`, `gid@0x08`,
  `suid@0x0c`, `sgid@0x10`, `euid@0x14`, `egid@0x18`, `fsuid@0x1c`, `fsgid@0x20`.
  The rb-erase collateral store at `init_cred+8` corrupts gid/suid.
- `setgroups(0,NULL)` after the credential pair is active panics before returning.
- `setresgid(0,0,0)` also panics before returning; both repair attempts were gated
  behind `MUNCH_TRY_REPAIR` so the default root path remains the verified one.
- Added a prototype `session` mode that should expose line-oriented shell commands
  over stdin and log results to `gl12.out`; its first build reached the trigger but
  panicked at `pre-trigger`, so the session interface is **not yet device-verified**.
- Trigger reliability varies across clean boots. The verified reference artifact
  remains build `55b95a4` (`fa8a2dd4…`) which produced the root children documented
  above. Repeatability testing is still required before an app should rely on it.

### Controlled root session verified

- Build `8779a99` (SHA-256 `7fd1b3ee…`) was tested on clean boot
  `7b72ad43-f171-4168-b56b-de7e21bec07c` using the three-stage chain on one boot.
- The `session` mode read line-oriented shell commands from stdin, forked a shell
  child for each, logged output to `/data/local/tmp/gl12.out`, and recorded durable
  markers in `/data/local/tmp/gl12.log`.
- Verified commands: `getenforce` → `Permissive`; `/proc/self/status` →
  `Uid: 0 0 0 0`, `CapEff: 0000003fffffffff`; `echo SESSION_HELLO_FROM_ROOT`;
  `exit`. All shell children reported `status=0x0`.
- After `exit`, markers were `session-eof` then `session-shutdown`. The process
  returned status 0 to ADB, the boot ID was unchanged, and no `munch-stamp` process
  remained. Plain `id` returns an error for the corrupted gid; gid repair is still
  open, but the root session itself is usable for uid-0 operations and clean exit.

## Round 10 — unified `auto` orchestrator verified

- Build `7868fb4` (SHA-256 `5598648a…`) adds `auto`: one invocation performs native
  preflight (exact kernel release, uid 2000, initial SELinux Enforcing, boot-ID marker),
  runs `seldel`, verifies `/sys/fs/selinux/enforce == 0`, runs `realcred`, then
  replaces itself with `session` so the caller's stdin/stdout drive root commands.
- On clean boot `d2c7220a-1d62-4051-81b6-bae40a0dabad`, `auto < session-test.cmds`
  returned `AUTO_RC=0`. Durable markers showed `auto-start`, `auto-preflight-ok`,
  three `leak-start`/`after-write` stage blocks, `auto-stage1-ok`, `auto-stage2-ok`,
  `auto-stage3-exec`, `root-cred-pair-active`, `session-ready`, five shell children
  with `status=0x0`, `session-eof`, and `session-shutdown`.
- Root output included `uid=0(root)`, `Uid: 0 0 0 0`, `CapEff: 0000003fffffffff`,
  `Permissive`, and `SESSION_HELLO_FROM_ROOT`. No process was left behind.
- A second `auto` invocation on the same boot was refused before any write:
  `SECOND_AUTO_RC=13`, `auto-refuse-not-enforcing`.
- The gid is still the corrupted collateral value and plain `id` resolves it to a
  strange group name; uid-0 operations work. Reliability across repeated clean boots
  remains to be measured before app integration.

## Round 11 — reliability trial and weak-sample fail-closed gate

- Trial 1 of `auto` build `7868fb4` on clean boot `3644e979-…` succeeded
  (`AUTO_RC=0`, 43.1 s, all three stages and clean root-session shutdown).
- Trial 2 on the next clean boot `1d869f5a-…` panicked at stage 1 `pre-trigger`.
  Its durable trace showed only `w-stack-votes=1590/1593 n=1593`, versus roughly
  `2700–4900` samples in successful runs.
- Build `df32dfb` adds a conservative fail-closed gate in `leak_own_stack`:
  if `n < 2200` or majority votes `< 2100`, W aborts and spins without creating a
  waiter; the stage returns failure before triggering. Marker:
  `w-stack-weak-fail-closed`.
- Hardened build `df32dfb` (SHA-256 `93bf4332…`) then completed a fresh-boot `auto`
  run on `189271d3-…`: `AUTO_RC=0`, 43.4 s, final-stage stack vote `3037/3060`,
  root children status 0, clean `session-shutdown`, no reboot. The weak-sample
  refusal itself has not yet been observed live; it is designed to avoid the panic
  pattern, not proven to eliminate all trigger failures.
- Trial 4 (`df32dfb`) succeeded in 41.2 s with stack votes `3306/3331`, `2660/2668`,
  `3358/3380`. Trial 5 sampled only `1680` and triggered the weak gate live
  (`w-stack-weak-fail-closed`, `w-weak-spin-abort`) without panic, but that build
  hung because W was parked; build `7445ed0` changes the generic path to terminate
  the stage (`stage-abort-no-stack`) rather than falling back. The first validation
  run of `7445ed0` panicked, so that build is not yet verified.
- First app-driven run (bundled `df32dfb`) passed the sample gate with `n=2802` but
  still panicked at stage 1 `pre-trigger`. Low sample count is therefore not the
  only cause of trigger failures; the exact reliability rate remains unproven.
- Second app-driven run (after restarting Shizuku via USB ADB) reached
  `auto-stage1-ok`, then stage 2 stamped (`n=3964`, `stamp-ret=-99`) and panicked
  before `post-trigger`. The phone rebooted. Multi-stage runs can still fail at
  later stages even when sampling is strong; end-to-end app success is not verified.
- Build `7445ed0` (clean weak-sample termination) panicked on both validation runs.
  The trial on boot `8f5e839a-…` recorded `w-stack-votes=3921/3926 n=3926`,
  `stamp-ret=-99`, `pre-trigger`, then panic/reboot after 26.5 s. Recovered boot
  `74786aa0-…` was healthy, AVB green with unchanged vbmeta digest. Strong sampling
  is necessary evidence but not sufficient; the remaining failure is a trigger race
  rather than simply low sample count.

## Round 12 — handshake hardening and immediate H_B release

- Trial with build `9e76997` produced a controlled stage-2 failure without reboot:
  T2's 1500 ms timed wait on M2 expired before T1 was queued on M1 (`T2 lock M2 ->
  -110`, `requeue#1=-3`, `AUTO_RC=22`).
- Build `e062094` adds `g_t2_arm_timer`: T2 waits for main to confirm T1 is queued
  on M1 before starting the 1500 ms timed lock. Clean-boot trial succeeded
  (`AUTO_RC=0`, 44.7 s).
- Independent read-only review identified the larger trigger hazard: after W stamps
  the forged waiter on its live kernel stack, generic root modes performed printf,
  fsync-based marks, and setpriority before releasing H_B. Interrupt/softirq activity
  on W could overwrite the shallow waiter. The review also noted unchecked return
  states and that `init_task+0x900/+0x940` are not PI fields and must be zero at
  runtime.
- Build `28d31d7` hardens root modes 27/18/96/97: do priority and logging before
  stamping, release H_B immediately after `g_w_stamped`, check `r2==1`,
  `g_w_ret==0`, `g_t2_ret==-110`, `g_stamp_ret==-99`, and abort before release on
  mismatch. First clean-boot trial succeeded: `AUTO_RC=0`, 43.5 s, stack samples
  `4544/4374/4562`, all stages reached `post-trigger`, final uid/euid 0, clean
  session shutdown. This is one verified run; further trials are still needed.

## Round 13 — gid repair and cleanup verified

- Correction: the earlier `setresgid`/`setgroups` panics were `commit_creds()`'s
  `BUG_ON(task->cred != task->real_cred)` in the long-lived parent, not gid/suid
  corruption. The detached `realcred` child wrote only its own task and was useless
  to the parent; it has been removed from `auto`.
- `session` now forks a command child, which receives a fresh matched credential
  pair from `copy_creds()`, calls raw `setresgid(0,0,0)` then `setresuid(0,0,0)`,
  and only then execs the shell.
- Build `2a934e5` on boot `d0846d9e-…`: `AUTO_RC=0` in 30.1 s. Both effective stages
  logged `cal-ret=-110` and `generic-cleanup-ok`. All five session commands logged
  `session-child-repair rg=0 ge=0 ru=0 ue=0`; `id` returned
  `uid=0(root) gid=0(root) groups=0(root)` and `/proc/self/status` showed
  `Uid: 0 0 0 0`, `Gid: 0 0 0 0`, `CapEff: 0000003fffffffff`. Session shut down cleanly.
- Remaining reliability caution: fake-lock regions `init_task+0x900/+0x940` overlap
  live non-PI task fields. A proposed safe replacement is a fresh zeroed fake lock
  inside the MCAST stack copy scratch; this still needs calibration and trials.
