# POCO F4 (munch) — 2026-12-22 research handoff

> **Build-environment rule (2026-12-22):** Do not use WSL or local compilation on the
> user's PC. Use GitHub Actions for builds/artifacts and GitHub Codespaces for
> interactive Linux processing. See `docs/BUILD-ENVIRONMENT-POLICY.md`. WSL has been
> shut down on the PC.

## Status in one paragraph

The project is **not rooted yet**. The previous session's pselect direct-write route had
several independent correctness defects, not merely a timing problem. One defect (the
custom FOPS payload was never placed in the kernel spray) was fixed and verified in
build `7c3824c`. On-device testing then showed that fixing it alone is insufficient:
the new oracle never fired, and a later timing test panicked and rebooted the phone.
Research after that reboot found two newer public Qualcomm 4.19.157 ports that claim
working root using a different, more deterministic primitive: a kernel-stack stamp
through `setsockopt(MCAST_BLOCK_SOURCE)` plus an ordered PI-futex rollback/trigger.
No public munch port exists. The recommended next step is a measured munch adaptation
of that stack-stamping route, not more blind pselect timing sweeps.

## Verified code change — branch `fix/direct-write-wiring`, commit `7c3824c`

The commit is on top of `47ec719` and was pushed to the private repository. GitHub
Actions run `50959018903` succeeded. The artifact is 154,000 bytes, ARM64 PIE,
SHA-256 `1f4de1f63aeadcf4d5492a71859469f4a951b6b7d3dedd42a485cd5fbb272fe9`.

What it fixes:

- `prepare_skb_payload()`'s custom `PAGE_PAYLOAD_FOPS` branch was nested inside the
  mutually exclusive `PAGE_PAYLOAD_SLIDE` branch and could never execute.
- The parent always sprayed the old SLIDE/W2 payload; the child's later
  `prepare_skb_payload(..., PAGE_PAYLOAD_FOPS)` only edited a COW-private userspace
  buffer after `sendmsg()` had copied the old bytes into the kernel.
- Direct mode now selects FOPS in the parent before the spray, validates shape 0/1,
  logs the actual `W0` pi links, and removes the misleading child "refresh".
- `--slide-only` with `SLIDE_DIRECT_TARGET` now checks the first eight raw `boot_id`
  bytes against `SLIDE_DIRECT_VALUE` and prints `DIRECT-WRITE VERIFIED` or
  `DIRECT-WRITE NOT LANDED`, with a dedicated `slide-direct-write-ok` parent marker.

This is a **partial fix only**. Do not treat `7c3824c` as a working root build.

## Device evidence from this session

Phone serial `e4c17935`, POCO F4 `munch_global` `22021211RG`, HyperOS V816.0.12.0,
Android 14, kernel `4.19.157-perf-g1f9b135a6fcc`, locked bootloader, SELinux enforcing.

| Test | Result |
|---|---|
| Baseline artifact recovery | Old artifacts expired; fresh main build `50958957287` succeeded. Baseline `munch` SHA-256 `96533e33…b52d169`, 152,776 bytes. |
| Patched `7c3824c --dry` | PASS: `fingerprint-ok`, `dry-ok waiter_word=15`, `overlap-ok words=21,22,23`; boot ID unchanged. |
| Patched direct attempt, `SLIDE_CONSUME_USEC=1000000`, 1 + 4 attempts | All five survived; each logged `slide direct payload prepared mode=FOPS` with `pi_pc=<VALUE>`, `pi_left=<TARGET>`, `waiter_task=<fake_task>`. Consumer `sched_setattr_tid` returned 0, waiter returned `ETIMEDOUT`, unlock returned 0, oracle reported `DIRECT-WRITE NOT LANDED`; `boot_id` stayed `c98ab0e3-f5cc-4bc4-b127-01d663149111`. |
| Patched direct attempt, `SLIDE_CONSUME_USEC=1100000`, one attempt | Waiter returned `ETIMEDOUT`; ADB dropped and the phone rebooted during the trigger. This is consistent with a kernel panic, but the exact faulting instruction/backtrace was not captured. |
| Recovery | ADB reconnected automatically after boot. New `boot_id=78a2168b-1a1d-490d-8a28-7caf4ec7760e`; boot completed, bootloader still locked, SELinux still enforcing. |

The tested target/value were the old proof pair: `boot_id` direct-map alias
`0xffffff8002eb5848` and `INIT_TASK` alias `0xffffff8002e1c1c0`, shape 0. Research
showed `INIT_TASK` is a poor first proof value because shape-0 rb-erase also writes at
`VALUE+0x10/+0x18`; use a harmless pointer inside controlled scratch memory instead.

## Remaining pselect-route defects (all static/source-backed)

1. **The pselect overlay is zero, not the custom words.** `core_sys_select()` on 4.19
   lays out six 40-byte bitmaps for `n=320`: `in`, `out`, `ex`, then `res_in`, `res_out`,
   `res_ex`. The measured munch waiter base is word 15, the start of `res_in`. The
   result bitmaps are zeroed and only set for descriptors that `vfs_poll()` reports
   ready. The current code duplicates an **unarmed timerfd** onto every requested fd;
   `timerfd_poll()` returns no events, so all waiter words remain zero. Independent
   source review from both in-house kernel analysis and two external models agrees.
2. **pselect runs on the wrong thread.** `futex_wait_requeue_pi()` allocates the
   `rt_mutex_waiter` on the waiting thread T's kernel stack. The rollback bug leaves
   `T->pi_blocked_on` dangling to T's own stack. Current `main=pselect` paints main's
   stack; kernel stacks are per-thread. The public Linuxoid PoC and the K40 reference
   call pselect on T after its wait returns.
3. **The entry-paint geometry does not implement the direct primitive.** For plain
   4.19 waiter layout, words are tree pc/right/left (0–2), pi pc/right/left (3–5),
   task (6), lock (7), prio (8), deadline (9). Current direct mode paints both rb
   nodes as childless with `pc=(fake_lock+0x200)|1`, task=`INIT_TASK`, and
   `word8=(139<<32)|3`. Bit 0 set is `RB_BLACK`, not red, so a childless erase enters
   rebalance on zeroed scratch memory. Word 8 actually puts prio=3 in the real
   `int prio` field and 139 in padding; this kernel's waiter has no `wake_state`.
   Direct FOPS uses `task=fake_task`, `pi_top_task=fake_task`; mixing `INIT_TASK`
   misses the `rt_mutex_setprio()` early bail and touches the CPU0 rq path.
4. **The first-write design diverged from the reference.** Linuxoid's direct proof
   paints the stale stack waiter's tree entry with the target/value shape itself,
   so chainwalk `[7] rt_mutex_dequeue(fake_lock, waiter)` performs the rb-erase write.
   The current "benign stack entry, write later via sprayed W0 pi_tree" design is a
   new, deeper chainwalk path without public 4.19 evidence.
5. **Ready-fd paints return immediately.** Restoring `/dev/null` or another ready fd
   makes `res_*` nonzero, but `do_select()` then returns immediately. A real shot
   window needs a return-path stall/fault (the older file-backed `out` page or a
   COW-widened return path as in newer Pixel prior art), not an unarmed blocking fd.
6. **The shape-1 comment is not the actual rb-erase effect.** Shape 0 writes
   `*(TARGET)=VALUE` and collaterally writes `TARGET` at `VALUE+0x10` or `+0x18`.
   Shape 1 as coded (`pc=TARGET-8,right=VALUE,left=0`) writes to `TARGET+0x10/+0x08`
   and `*(VALUE)=TARGET-8`, not a clean arbitrary scalar write.
7. **Post-write stages are not wired.** `main.c` still runs the old boot_id leak and
   allocates a new FOPS page. The direct per-CPU/current-task root stage is not ported.
   `INIT_CRED`, `ENTRY_TASK`, `PER_CPU_OFFSET` are placeholders. The pre-hijack
   `--ks-probe` cannot read kernel memory through ordinary ashmem. Standalone `munch`
   links only the weak `su` installer. There are additional cred-capability,
   SELinux-offset, and root-oracle bugs documented in the review reports.

## New public lead: stack-stamping ports that claim working root

Research dated 2026-12-22 found two newer public SM8250 / 4.19.157 ports:

- `Repobor/ghostlock-cve-2026-43499-4.19-thyme` (Xiaomi 10S, main `23c3826a`,
  pushed 2026-11-28). README claims clean-boot verification and working root on
  2026-11-25.
- `mouyase/ghostlock-cve-2026-43499-4.19-alioth` (Redmi K40, main `705d7ac3`,
  pushed 2026-12-12). README and source claim uid 0 from shell uid 2000 with
  `r1-verified`, `r2-verified`, `child-exec`.

These are author claims, not independently reproduced here. Their mechanism differs
from pselect direct write:

- `do_ip_setsockopt()` copies a 264-byte `group_source_req` into a kernel stack frame.
  With measured build-specific depth alignment, that copy overwrites the stale waiter
  on waiter thread W's VMAP stack.
- Subtlety found in review: the public stamper writes `W_LEFT=0` at buffer offset
  `0x88`, which overlaps `gsr_source.ss_family`. Stock 4.19 then returns
  `-EADDRNOTAVAIL`, but only **after** `copy_from_user()` has already copied all 264
  bytes onto the stack. A nonzero setsockopt return therefore does not prove the copy
  missed; the public code's `g_w_stamped` flag and ignored return value are weak
  oracles, not evidence by themselves that fields landed at the intended depth.
- A timed PI-futex rollback and a later FULL chainwalk through a lock owned by W reach
  `rb_erase_cached()`, giving `*(right)=pc` plus a tolerated collateral write at
  `pc+8`.
- The claimed root sequence writes `selinux_state` to clear enforcing, writes
  `current->cred` to `init_cred`, verifies `/sys/fs/selinux/enforce==0` and
  `geteuid()==0`, then forks so the child gets consistent credentials before exec.
- Their KASLR/current/stack addresses come from perf software-event sampling and
  validated register/stack votes; every build has different offsets and absolute
  stack depths. Thyme and alioth differ despite the same version string.

**Never copy thyme/alioth addresses, depths, task offsets, or timing blindly onto
munch.** Munch's `init_task` offset is already known (`0x2d9c1c0`), but `init_cred`,
`init_thread_union`, `selinux_state`, `__schedule`, waiter depth and setsockopt copy
depth must be derived from munch's own shipped image and, for stack depths,
independently measured on the exact build.

## Recommended order of work

1. Freeze the pselect timing sweeps. Preserve `7c3824c` as a partial, tested fix.
2. Offline: derive munch symbol offsets and disassemble `do_futex` /
   `futex_wait_requeue_pi` and `do_ip_setsockopt` from `firmware/kernel.Image`; record
   provenance for every constant.
3. Build a munch-specific leak-only probe. Validate KASLR slide, current task, and
   own VMAP stack base with repeated/cross-checked samples before any stamping.
4. Measure waiter depth and setsockopt stack-copy depth on the exact phone/build with
   a read-only probe. A wrong depth writes a wrong kernel address and panics; there is
   no safe "try and see".
   The public ports also contain fail-open leak checks and automatic retries. A munch
   port must fail closed on ambiguous leaks, enforce cross-checks, use only exact
   leak-only modes before calibration, and treat every stamp/trigger mode as an active
   kernel-write experiment.
5. Only after those checks: implement a single harmless proof-of-write stage against
   a disposable oracle, verify it, then proceed to SELinux/credential writes with one
   fresh futex word set per stage and strict stop criteria.
6. Treat KernelSU late-load and the one-tap APK as later deliverables; the current
   `.ko` has no successful load evidence and no packaging/APK exists.

## Additional munch constants recovered offline later on 2026-12-22

`stamp-port-plan` reconstructed a symbolized ELF from the supplied
`firmware/kernel.Image` with `vmlinux-to-elf`; its banner exactly matches the phone's
`4.19.157-perf-g1f9b135a6fcc`, built Apr 17 2026. Verified values:

| Symbol | Image offset from `_text` |
|---|---:|
| `_text` VA | `0xffffff8008080000` |
| `init_task` | `0x2d9c1c0` |
| `init_cred` | `0x2dabe18` (replaces the old zero placeholder) |
| `init_thread_union` / `init_stack` | `0x2d80000` |
| `selinux_state` | `0x3b12000` (`enforcing` byte at `+1`) |
| `__schedule` | `0x148e930`, length `0xdf8` |
| `__arm64_sys_sched_setscheduler` | `0x827a0`, length `0x38` |
| `kallsyms_lookup_name` | `0x1263a0` |
| `do_futex` VA | `0xffffff8008196858` |
| `do_ip_setsockopt` VA | `0xffffff80092dd268` |
| `rb_erase_cached` VA | `0xffffff80095034e0` |

These are offline-derived constants, not yet validated by a munch device run. The
existing `ghostlock/tools/kallsyms.txt` is not a reliable munch image-offset source.
The absolute `WAITER_DEPTH`, `STAMP_DEPTH`, and their delta remain **unmeasured**;
the old `SP0-0x198` pselect arithmetic does not replace top-relative VMAP-stack depth
calibration. `stamp-geometry/REPORT.md` gives the measurement procedure.

`perf-leak-port` also found a likely cause of the old in-process sampler's
"counts but zero records": `ghostlock/src/slide.c` reads perf ring metadata at
`0x50/0x58/0x60`, while munch's own `include/uapi/linux/perf_event.h` places
`data_head/data_tail/data_offset/data_size` at `0x400/0x408/0x410/0x418`. The
software CPU-clock + register-sampling leak draft and munch hot offsets are in
`perf-leak-port/REPORT.md` and `munch_perf_leak_probe.c`; they are uncompiled and
device-unverified. Never use a false KASLR/current leak for a write stage.

## Research artifacts (outside the repository)

All under `C:\dsh-workspace\research\poco-f4-nobl-root`:

- `kernel-walk\REPORT.md` — actual munch 4.19 source trace, wrong-thread and geometry
  analysis, proposed experiments.
- `poc-diff\REPORT.md` — public PoC comparison and direct-root gaps.
- `repo-history\REPORT.md` — frozen `47ec719` bug audit, including zero result overlay.
- `crash-observability\REPORT.md` — safe oracle/timing/instrumentation plan.
- `device-forensics\REPORT.md` — baseline phone logs and config reconstruction.
- `root-stage-review\REPORT.md` — S2/S3/KernelSU/APK audit and fixes.
- `upstream-research\REPORT.md` plus `sources\` — dated public-port research and raw
  reference sources (thyme, alioth, OPPO probe, Pixel slide612).
- `stamp-port-plan\REPORT.md`, `stamp-geometry\REPORT.md`,
  `munch-symbols\REPORT.md`, `perf-leak-port\REPORT.md` and
  `stamp-safety-review\REPORT.md` — munch-specific offline symbol recovery,
  geometry measurement plan, leak-only probe draft, and fail-closed review.
- `ci-artifacts\REPORT.md` — baseline and patched build verification.
- `device-tests\` — logs from the patched-binary tests in this session.
- `git-archaeology\REPORT.md` — old checkout/unreachable objects; no recoverable fix.
- `external\` — external-model outputs: Neon high and Codex Astra both independently
  confirmed Linux 4.19 select semantics/thread-stack isolation on benign prompts;
  exploit-framed prompts were refused by provider safety filters; other models were
  blocked or hit quota. No external model ran device code.

## Honest completion assessment

The session produced a verified payload-arming/oracle fix and narrowed the old route's
failure to specific kernel-level defects. It did **not** achieve arbitrary write,
root, KernelSU loading, or an APK. The stack-stamping sibling ports are the strongest
new direction, but they require munch-specific offline derivation and on-device
measurement before a single write attempt is justified.
