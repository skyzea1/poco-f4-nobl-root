# RootMyPoco — POCO F4 No-BL Root Tool

One-click root tooling for **POCO F4 (munch / munch_global, 22021211RG, Snapdragon 870 SM8250)**
on a **locked bootloader**, via **CVE-2026-43499 ("GhostLock")** — the rtmutex
`remove_waiter()` use-after-free in the futex PI requeue rollback — ported to this
device's kernel (`4.19.157-perf-g1f9b135a6fcc`, HyperOS 14). No bootloader unlock,
no boot.img patching, no data wipe.

> ⚠️ **Temporary root.** Root is lost on a full reboot (cold boot). A *soft reboot* preserves it.
> Modules persist in `/data/adb/modules` and reactivate after re-rooting + soft reboot.

## Historical note: the fastboot/Magica route is DEAD (tested 2026-08-22)

An earlier alternative plan used `fastboot oem set-gpu-preemption-value 0
androidboot.selinux=permissive` (Qualcomm ABL cmdline injection, the
Skorpion96/mi_nobl_magisk technique) to boot SELinux permissive, then Magica +
KernelSU Jailbreak for uid 0. **Tested on-device with a libusb fastboot client:
all three known OEM command variants return `FAIL unknown command` on the V816
ABL — the debug commands are not present in this firmware.** The pc-tool remains
in the tree for the working adb/fastboot plumbing (reboot-to-bootloader, driver
setup) but its injection step cannot succeed on V816. The CVE-2026-43499 exploit
chain is the only viable path.

## What this does (the exploit chain)

1. **S1 slide**: CVE trigger (`FUTEX_CMP_REQUEUE_PI` EDEADLK rollback leaves a stale
   waiter with dangling `pi_blocked_on`) + pselect6 res-race overlay paints the stale
   waiter → PI chainwalk enters forged rt_mutex objects → rb_erase write primitive →
   boot_id oracle. KASLR slide obtained per-boot via perf kernel sampling
   (`perf_event_paranoid=-1`).
2. **S2 fops**: fake fops table + configfs buffer → arbitrary kernel read/write
3. **S3 root**: cred overwrite + SELinux disable → uid 0 → KernelSU late-load
4. **APK**: one-tap wrapper (YuKongA/ghostlock-app model)

## Device requirements (verified against munch_global)

| Check | Value needed | Your device |
|---|---|---|
| Model | POCO F4 (munch) | 22021211RG ✅ |
| SoC | Qualcomm (SD870 SM8250) | ✅ |
| Kernel | vulnerable 4.19 rtmutex (pre-fix) | 4.19.157-perf ✅ |
| SPL | before CVE-2026-43499 backport | 2025-04-01 ✅ |

## Status

- [x] One-click PC tool (`pc-tool/`) — Route B fastboot injection + Magica + KernelSU Jailbreak (temp root, EOL `2025-04-01` `SPL < 2026-02` open)
- [x] Kernel source identified (`MiCode/Xiaomi_Kernel_OpenSource` **munch-s-oss** = 4.19.157, matches `4.19.157-perf-g1f9b135a6fcc`)
- [x] Firmware located + verified carve (mifirm.net/download/21656, `firmware/kernel.Image` `49 MB` `boot.img[4096:+0x3048810]` `e4cdc1`)
- [x] **Kallsyms recovered** `135,664 syms` (`vmlinux-to-elf` `shipped.elf` `55 MB`, `init_task ffffff800ae1c1c0 OFF 0x02d9c1c0` landmark PASS, Codespace `special-umbrella` verified; earlier “stripped” was `3-byte-shift` artifact)
- [x] **Symbol-recovery kernel build** (`tools/build_kernel.sh`, Actions `build-kernel-symbols` + Codespace `8c/32GB`, `munch-s-oss` + shipped `firmware/kernel.config`, `125k syms`) — `5edeab7` `32007329457` green `52s`
- [x] **Struct offsets extracted** (`tools/offsets_probe/` + `tools/munch_port/offset.h` `57 fields` `VA39` + `PLAIN rt_mutex` `0x08/0x10/0x18`): `task_struct` `rt_mutex_waiter` `selinux_state` `cred` layouts for this config
- [x] **KernelSU `.ko` BUILT** `160 KB` `kernelsu/kernelsu.ko` `vermagic 4.19.157-perf-g1f9b135a6fcc` exact match (`kernelsu/README.md`) — load test pending (phone not connected)
- [x] **GhostLock POC port — Wtrwx T878U `gts7l` `4.19.113` base** → **munch `word 15` res-race** `task@21/lock@22/prio@23=res_out[1/2/3]` (`ghostlock/src/fops.c` `out[1/2/3]` one earlier than `T878U 2/3/4`), `CFG_* 0x0..0x70` `32B mutex`, `PSELECT/SLIDE shift 15`. **SLIDE anchors CORRECTED**: `boot_id` data buffer is `0x02e35848` (live ctl_table entry `procname@img 0x2997c80`, `data@+8`, `handler proc_do_uuid@+48` — verified by pointer-walk); the old `0x032ea2c4` was a wrong `.bss` object near `bootid_spinlock` = panic source + no-leak. `nfulnl_logger 0x02d92478`, `loggers 0x02d923a0`
- [x] **NDK r29 `munch` artifacts built** (`pc-tool/payloads/` + Codespace): `PIE` `~139 KB` with staged flags `--dry/--slide-only/--ks-probe`, fail-closed fingerprint guard (`UKQ1.231207.002` baked as target.h default), donor-parity instrumentation, fsync'd logging (panic-proof), `200µs` waiter timer, `30ms` consumer entry delay
- [x] **Cloud-only infra** `.devcontainer` `setup-ndk-r29.sh` `build-munch-poc.yml` `nttld/setup-ndk r29 linux-x86_64 API 31` + `Codespace` `special-umbrella` synced
- [x] **S0 dry PASSED on device** (`e4c17935`): `fingerprint-ok`, `waiter_word=15 shift=15 words=21,22,23 res_out=1,2,3`, `overlap-ok no kernel write`
- [x] **S1 slide campaign (5 runs, on device)** — root-caused & fixed along the way:
  - donor's pselect-slide variant was **dead code in the donor itself** (never-ready timerfd fds → `res_*` never painted) → replaced with `/dev/null O_RDWR` always-ready fds (`c8f1d39`)
  - restored donor step-by-step instrumentation + 120s bounded attempt wait (hang → clean abort)
  - `boot_id` anchor corrected `0x032ea2c4 → 0x02e35848` (panic-when-race-hit eliminated)
  - waiter timeout `30s → 200µs` + consumer delay `0 → 30ms`
  - **Current state: the full choreography runs stably on-device** — `CMP_REQUEUE_PI ret=0` (bug fires), waiter wakes via timer, overlay paints, consumer `sched_setattr` walks the PI chain (`sched_ok=1`), **20/20 attempts zero mid-run panics**. The one remaining gap: the kernel's result copy-out completes in µs and the overlay evaporates before the walk's rb-erase consumes the forged links → write never lands → boot_id unchanged (delayed post-run panics from leftover corruption: reboot between campaigns)
  - verdict on references: **no public repo demonstrates this path** — K40 (4.19 SM8250-class) leaks via kallsyms/dmesg (both SELinux-denied on munch) and ships the boot_id rb-gadget **disabled** ("would panic with placeholder"); Wtrwx slides via TCP-zerocopy (munch's 4.19 uapi struct too small — verified); 6.x ports slide via direct user words (munch = word 15). Munch is forced onto the hardest path: res-race **as the leak itself**
- [x] **S1 deep-dive (Aug 22)** — four more root causes found & fixed via munch rtmutex.c source-tracing:
  - **4.19 setscheduler gate**: nice-only changes never call `rt_mutex_adjust_pi` (needs RT-band crossing) → the `sched_setattr` consumer trigger is inert on 4.19 (6.x-only behavior). Fixed: timed `FUTEX_LOCK_PI` consumer trigger (blocks 30ms, forces the FULL chainwalk through owner→chain→waiter→stale-waiter→fake_lock)
  - **W0 prio must rank BELOW the requeued waiter** (139, was 130) — the erase-write branch (`waiter == rt_mutex_top_waiter`) only fires when the waiter tops W0 after requeue
  - **EDEADLK is the trigger**: `ret=0` requeue = clean path, no bug. The CVE corruption (dangling `pi_blocked_on`) only forms on the EDEADLK rollback. Added 2ms settle (owner's block must land before the requeue fires) + 20ms waiter wake (still in-futex at requeue time, paints overlay before kernel-side walk)
  - **Skip chain UNLOCK_PI on wait error**: the EDEADLK rollback corrupts the chain; unlocking it walks the corruption and hangs the waiter (observed: stuck in syscall after EDEADLK wake)
  - **fadvise(DONTNEED) stall**: window now ~190ms (was µs) — timing eliminated as a blocker
  - On-device evidence: EDEADLK attempts now fire; waiter wakes through them; phone survives (reboots only from accumulated corruption after runs)
- [x] **S1 timing sweep (Aug 22 PM)**: settle=3000/wake=20ms lands the FULL CHAIN on-device: EDEADLK fires → waiter wakes (no hang) → overlay paints → **crash moved INTO the final walk** (was: before anything). The write machinery now executes on real corrupted state; crash is in forged-object geometry (fake_task/fake_lock fields) — bounded fix, not discovery
- [ ] **S1 next session**: (1) boot permissive via `pc-tool/run.bat` (working chain) → pstore becomes readable → rerun exploit → read `/sys/fs/pstore/console-ramoops-0` for the EXACT panic backtrace; (2) fix the crashing forged field; (3) leak lands → S2 → S3. Audit notes: `rt_mutex_setprio` early-bail already satisfied (prio=120, pi_top_task=INIT_TASK set) — crash is elsewhere in walk (suspects: rb rebalance on waiter tree links parent_color=1; `rt_mutex_enqueue_pi` on stale frame; consumer walk entering fake_lock with garbage wait_lock). Timing that works: `SLIDE_SETTLE_USEC=3000 SLIDE_WAKE_NSEC=20000000 SLIDE_CONSUME_USEC=1500`
- [ ] **S1 remaining**: pure timing sweep — the EDEADLK + overlay + chainwalk must land in one attempt (settle/wake/consume delays). All machinery is in place and individually verified; no new root causes expected
- [ ] **S1 remaining options (ranked):** (1) widen the copy-out window with real page-cache eviction — `posix_fadvise(DONTNEED)` in the stall loop forces an actual F2FS disk read on refault (~ms window vs current µs); (2) test whether KASLR is even enabled (no `kaslr-seed` ⇒ slide=0 hardcoded ⇒ slide stage skippable — fops write is physmap-alias, KASLR-independent); (3) iov-stamp vehicle (user data parked on-stack via faulting iovec — novel build, days)
- [ ] Device test `S2 ks-probe` → `S3 full` (blocked behind S1 leak)

## Quick start

```bat
pc-tool\run.bat
```

The tool will:
1. Find (or auto-download) adb/fastboot platform-tools
2. Reboot your phone to bootloader, inject permissive (tries all known command variants), boot
3. Verify SELinux is permissive
4. Install the official KernelSU Manager APK (v3.2.5)
5. Tell you to press **Jailbreak** in the app, then restore enforcing

## Safety notes

> ⚠️ **RAM-only — panic = reboot, not brick. Back up data.**
> The locked bootloader rejects unsigned partition writes. A failed kernel write (GhostLock future path) **cannot brick** the device — worst case is a kernel panic → automatic reboot. 4.19 munch has **no KDP/DEFEX/RKP**, so a false-positive oracle base can corrupt memory and panic **minutes later** (even during an unrelated download) — see skill `references/on-device-exploit-failure-run6.md` run #4. Expect panics while iterating, reboot cleanly between runs, stop and reassess rather than pushing through repeated panics.

- **Temp-root (soft vs cold).** Root is **lost on cold boot** (full `reboot`/`reboot -p`); it **survives soft reboot** (`setprop ctl.restart zygote` / KernelSU soft-reboot). Modules persist in `/data/adb/modules` and reactivate after re-rooting + soft reboot. Do **not** take any OTA (munch is EOL so there are none; if you ever flash a newer ROM, the injection dies). The ABL hole is fixed in the Feb-2026 SPL.
- This is a real privilege-escalation chain. Only run binaries built from source you trust.
- You cannot write to `/system`; `/data` is fully writable while permissive.
- If the fastboot injection fails (`FAILED` on all variants), the phone still boots normally — nothing is modified.
- **Leak-only pattern (GhostLock future path):** before any kernel write, ship a `KS_LEAK_ONLY=1` diagnostic that stops after the KernelSnitch `mm_struct` leak. The child **must** `write(pipe_result_write_fd, &base, …)` before `_exit()` or the parent reads EOF → `status 255` misreports a good leak as failure (Lesson A, fix `9f6cd76`). Bound the leak with `APP_MAX_DIRECT_RAM_OFFSET` / `APP_IS_PLAUSIBLE_MM_BASE` — `is_direct_ptr()` alone passes 38 GiB false positives that panic no-KDP kernels (Lesson B). See `ghostlock/README.md` and `references/on-device-exploit-failure-run6.md`.
- **Stale-tag trap (CI):** `release.yml` creates tag `v<versionName>` **before** building. A failed run leaves a stale tag that poisons every re-run with the same error even after a code fix. Diagnose `gh api …/git/ref/tags/vX.Y.Z --jq .object.sha` vs `git rev-parse HEAD`; fix `gh api -X DELETE …/git/refs/tags/vX.Y.Z`. Delete locally too.
- **Future APK signing:** each ephemeral runner mints a fresh debug keystore → every APK has a different signature → Android refuses updates ("package conflicts with an existing package"). For a stable release fork, create **one** PKCS12 keystore (Python `cryptography`; **store password == key password** or `Given final block not properly padded`), store as `RELEASE_KEYSTORE_B64`/`RELEASE_KEYSTORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD`, add `signingConfigs.create("release")` + `buildTypes.release`, build `assembleRelease` (NOT debug). `lintVitalRelease` runs on release — `ExtraTranslation` fails release while debug passes. Verify with `scripts/apk_v2_cert.py` (pair `0x7109871a`). First hop after switching keys needs **one uninstall**, then updates are direct. Back up the keystore outside the repo.

## References

See `docs/research.md` for the full source trail (XDA, KernelSU, Magica, NebuSec).

**Use only on devices you own.**

## Session 2026-08-22 — bisection sweep results (S1 slide stage)

**Infrastructure wins:** Zadig WinUSB bound to fastboot 18d1:D00D (Google INF
lacks D00D); Google fastboot.exe blind to it — wrote pyfb.py (libusb1) fastboot
client, getvar OKAY works. All 3 ABL permissive-injection OEM variants →
`FAIL unknown command` on V816 ABL ⇒ fastboot permissive path dead. pstore
denied under enforcing ⇒ pstore forensics dead.

**Sweep findings (runtime knobs, one build):**
- V-off (no consumer): survive ⇒ pselect/overlay/rollback all safe.
- futex walk is THE trigger (sched_setattr nice-only does NOT enter
  rt_mutex_adjust_pi on 4.19 despite sched/core.c:5190 trace).
- futex+noowner: survive ⇒ fake page valid, walk enters/exits cleanly.
- futex+full+links=1 (prev session): CRASH on landed attempt.
- futex+full+links=0: survive-no-write per attempt; 20-attempt run crashed at
  attempt 5 ⇒ landed ⇒ W0 erase complex kills.
- W2-anchor geometry (run 8): still crashed on landed attempt 3.
- KASLR: kona-perf_defconfig (matches -perf suffix) has RANDOMIZE_BASE=y, but
  all painted SLIDE_* are P0 direct-map aliases (not randomized on arm64
  4.19) ⇒ painted pointers stay valid.
- Delta sweep ±64B × 17 (after defeating F2FS checkpoint rollback with
  per-iteration repush+sync): zero landings on that (cold/loaded) boot.
- Landing correlates with warm/unloaded system (runs 6-8: first landed
  attempt crashed; cold back-to-back sweep: 50+ attempts zero landings).
  SLIDE_UPTIME_MIN guard added; SLIDE_PROBE=nullwake 1-bit landing oracle.

**Design flaw discovered:** the alias-parent erase writes a CONSTANT into
boot_id (alias is slide-independent) — cannot yield the KASLR slide. S1's new
goal: prove arbitrary write (boot_id ← our page addr), then S2 flips
kptr_restrict/dmesg_restrict via the write ⇒ /proc/kallsyms readable ⇒ true
slide + all symbols ⇒ fops chain.

**Ops notes:** every panic may revert un-synced /data writes (F2FS
checkpoint) — repush binary + `sync` after each reboot; adb pull needs
MSYS_NO_PATHCONV=1 for device paths.

## Session 2026-08-22 (cont.) — warm-run confirmation + infrastructure moves

**Run 9 (8.2h uptime, idle):** landed on attempt 1 of 12 (vs ~50 misses on
cold/loaded boots) — warm+idle system is the landing condition, confirmed.
W2-anchor geometry STILL crashed inside the walk ⇒ the faulting access is
still unidentified; line-by-line walk audit dispatched (enumerate every
memory access vs exact forged bytes; suspects: setprio non-bail path reading
zeroed thread_info / wrong KIMAGE sched_class constant under KASLR, augment
callback descent into BOOT_ID child, rb container_of offset mismatch).

**Infrastructure:** skyzea1 Codespace quota exhausted → dssa21 added as repo
collaborator, gh CLI logged in (device flow, codespace scope), new Codespace
`turbo-fishstick` (devcontainer gained sshd feature, b495524; NDK r29 via
onCreate; `make munch` verified). Stale codespaces deleted. adb pull needs
MSYS_NO_PATHCONV=1; after PC restarts adb may need kill-server + phone-side
re-auth.

**S2 design (source-verified, kernel/kallsyms.c:690):** /proc/kallsyms shows
real addresses iff kptr_restrict==0 AND (perf_event_paranoid<=1 OR
CAP_SYSLOG). Plan once S1 write is proven: flip kptr_restrict (and check
perf_event_paranoid) via the erase-write, then read slide + all symbols
directly — sidesteps the constant-alias-leak flaw entirely. NOTE the
erase-write value is constrained (parent|color) — value-shaped targets need
low-32-zero parents or a different write; verify kallsyms readability on the
device first (may already be open).

## Session 2026-08-22 (cont.2) — perf-based slide leak + bp oracle + k40 reference

**KASLR slide SOLVED via perf:** `perf_event_paranoid=-1` on HyperOS grants
kernel-space sampling to shell. `simpleperf record -e cpu-cycles:k` yields
live kernel IPs; fingerprinted against firmware/shipped.elf (135k symbols,
vmlinux-to-elf) the slide is unambiguous — the correct 2MB candidate puts
every hot cluster at function-entry residuals (e.g. `_raw_spin_unlock+0x38`,
`__pi_memcpy+0x0`), wrong candidates land in dense tails. Cross-boot
invariant trick: the same hot function's image offset is constant, so
`slide_new = r_new(top_cluster) − off_const` — one subtraction per boot.
Feed via `KASLR_SLIDE=0x...` env; `kaslr_base` seeds all text_addr() paints
(sched_class etc.). Slides observed: 0x2385400000, 0x267b400000 (per-boot).

**Crash elimination cascade (landed attempts crash inside the walk):**
- usage@0x68 refcount theory eliminated (was already painted correctly —
  the stale src/target.h is dead code, munch header effective).
- pi-offset dual-set (0x8b4/0x870 bases) — still crashed.
- SLIDE_WORD_SHIFT 15 vs 16 — both crash on landing ⇒ geometry or landing
  itself wrong.
- **Perf hw-breakpoint oracle added**: watchpoints on fake W0's prio field
  (fires iff the walk's tree comparator dereferences OUR node = payload
  landed) and on the boot_id buffer (fires iff the erase-write primitive
  executed). Observable in userspace regardless of walk survival; misses
  cost nothing. bp_type raw constants (NDK header lacks hw_breakpoint.h).

**Reference repos (from CVE-2026-43499-links.md, user-maintained):**
- yijiacloud/ghostlock-cve-2026-43499-4.19-k40 — K40/alioth SM8250,
  4.19.157-perf: closest SoC/kernel twin to munch; geometry diff in
  progress.
- Cxyofficial/k50g-pocof4gt-cve-2026-43499-test — live test logs.
- skyzea1/poco-f4-nobl-root remains the only munch effort (links file
  status snapshot 2026-08-22).

**Codespace:** turbo-fishstick (dssa21 account, sshd feature b495524).

## Session 2026-08-22 (cont.3) — k40-shape results & instruments

**k40 design adopted (SLIDE_SHAPE=k40):** leak write = [7] rb_erase of the
PAINTED stale waiter's own tree links (parent / left=BOOT_ID), fake_lock
empty + no owner — no fake_task descent at all. Findings on munch:
- LOGGERS parent: fired write crashed instantly ⇒ LOGGERS+8 collateral not
  inert on munch (offset was analogy-derived).
- own-page scratch parent: ALSO crashed first walk — but with the boot_id
  watchdog thread active, LATER runs survived all attempts cleanly ⇒ the
  crash is a TIMING RACE, not deterministic geometry; walk can complete.
- boot_id watchdog thread (500us poll + fsync) works — catches writes
  inside the crash window.
- perf hw-breakpoint oracle: perf_event_open EINVAL even with attr.size
  capped at VER4 — arm64 4.19 bp constraints; needs attr/bp_type
  iteration (RW type, len 4, sample_period).
- No write fired in surviving runs yet: walk returning 110 cleanly means
  iteration-2 exits before [7] on those attempts (pi_waiters/top_waiter
  state race) — next: instrument to distinguish "reached fake_lock" vs
  "early exit", then re-arm the write only when reached.

**QEMU forensics dead:** munch kernel lacks PL011 (CONFIG_SERIAL_AMBA_PL011
not set) — cannot console on -M virt.

**Current active hypothesis:** the walk's iteration-2 entry gate
(task_has_pi_waiters(T) / top_waiter equality) races with the EDEADLK
rollback state; when the gate blocks, no write; when it passes with
certain timing, [7] erase runs and something in it races-crashes. Next
session: (1) fix bp EINVAL (bp_type RW/len4/period), (2) use lock_root
watch to bin attempts into reached/early-exit, (3) sweep consumer timing
(SLIDE_CONSUME_USEC/SETTLE) against the binned outcomes.

---

## References — everything used in this project (chronological)

Full ecosystem index maintained by the user in `CVE-2026-43499-links.md` (~175 links).
Below is every resource this project actually used or tested, from the beginning.

### The vulnerability
- NVD: https://nvd.nist.gov/vuln/detail/CVE-2026-43499 (CVSS 7.8, CWE-416)
- kernel.org CVE announce + per-branch fixes: https://lore.kernel.org/linux-cve-announce/2026052158-CVE-2026-43499-1294@gregkh/T
- Fix commit: https://github.com/torvalds/linux/commit/3bfdc63936dd4773109b7b8c280c0f3b5ae7d349
- Bug-introduction commit (2.6.39): https://github.com/torvalds/linux/commit/8161239a8bcce9ad6b537c04a1fa3b5c68bae693
- Primary research (NebuSec IonStack part II): https://nebusec.ai/research/ionstack-part-2/

### Exploit code (used directly)
- **NebuSec/CyberMeowfia** https://github.com/NebuSec/CyberMeowfia — original author PoC
  (IonStack/CVE-2026-43499); upstream ancestor of the whole port lineage.
- **Wtrwx/smt878u-ionstack-poc** https://github.com/Wtrwx/smt878u-ionstack-poc — THE porting
  donor: Samsung SM-T878U 4.19.113 pure-C res-race PoC. Our slide/fops geometry, rt_mutex
  PLAIN layout, SLIDE anchors scheme, kernelsnitch integration and skb-spray choreography
  all derive from this tree.
- **yijiacloud/ghostlock-cve-2026-43499-4.19-k40** https://github.com/yijiacloud/ghostlock-cve-2026-43499-4.19-k40
  — K40/alioth SM8250 4.19.157-perf twin. Mined 08-22: k40-shape leak design (pure [7]
  rb_erase of the painted stack waiter, empty unowned fake_lock), unconditional
  fake_task survival paints, fops prio=3 remap bug, KASLR shortcut order. (Their runtime
  waiter offsets are donor-6.x values and were NOT adopted — our disasm-verified 4.19
  rb-tree layout is authoritative.)
- **YuKongA/ghostlock-app** https://github.com/YuKongA/ghostlock-app — the one-tap APK
  execution model requested for the final deliverable.

### Tested and ruled out (dead ends on V816)
- **Skorpion96/mi_nobl_magisk** https://github.com/Skorpion96/mi_nobl_magisk — Magisk on
  locked Xiaomi via fastboot cmdline permissive + MQSAS; basis of `pc-tool/rootmypoco.py`.
  The fastboot OEM injection variants are absent from our ABL (`FAIL unknown command`).
- XDA "KernelSU root without unlocked bootloader for Qualcomm Xiaomi"
  https://xdaforums.com/t/kernelsu-root-without-unlocked-bootloader-for-most-qualcomm-xiaomi-devices.4781779/
  — source of the `fastboot oem set-gpu-preemption` variants; dead on V816.
- securityresear.ch OnePlus 3/3T precedent (2017):
  https://securityresear.ch/2017/01/11/fastboot-oem-selinux-permissive/

### Kernel source & analysis
- **MiCode/Xiaomi_Kernel_OpenSource (munch-s-oss branch)**
  https://github.com/MiCode/Xiaomi_Kernel_OpenSource — exact kernel source for every
  walk audit (rtmutex.c chainwalk line-by-line, rtmutex_common.h, select.c overlay
  geometry, sched/core.c setprio early-bail, kallsyms.c gating).
- Firmware: boot.img kernel carve (`firmware/kernel.Image`) from mifirm.net package 21656.
- **vmlinux-to-elf** — shipped.elf reconstruction, 135,664 symbols (slide fingerprinting,
  anchor offsets).
- **KernelSnitch** (vendored in the donor lineage, `src/kernelsnitch/`) — mm_struct leak
  via futex-hash timing; provides the order-3 slab page the skb spray reclaims.

### Device-side relatives (from the links file, monitored)
- Cxyofficial/k50g-pocof4gt-cve-2026-43499-test — POCO F4 GT live test logs
- NothingFumo/ghostlock-aresin — POCO F3 GT 4.14 (our original stale target template
  `src/target.h` came from this lineage; replaced by the munch header)
- datfooldive/ghostlock-emerald, Linuxoid-cn/CVE-2026-43499-Poc-Analysis (70★ Xiaomi
  analysis), ctn-Qvo/auto_extract_offsets, yijiacloud/GhostLock-OPPO-PCKM00 (4.14.180)
  — queued for triage.

### Tooling
- Zadig (libwdi v1.5.1) — WinUSB binding for the fastboot interface (Google's INF lacks D00D)
- Google platform-tools + usb_driver_r13 — adb/fastboot
- GitHub Codespaces + Actions — all builds (cloud-only rule)
- pyfb.py (in-house, libusb1/python) — fastboot client bypassing Google's blind fastboot.exe

## Session 2026-08-22 (cont.4) — KIP sampler: panic-proof kernel forensics

**In-process perf walk sampler** (the breakthrough instrument): perf_event_open
cpu-cycles, kernel-only, pid-scoped, 5000-cycle overflow period, armed only for
the 30ms futex window; mmap ring drained by a thread that fsyncs every sample
line to the log (`slide KIP <addr>`). Verified across two real crashes: 190/290
kernel IPs survived each panic (simpleperf's userspace buffering loses
everything — verified 133KB of zeros). Offline mapping (kip_map.py vs
shipped.elf + slide self-calibration) resolved run 1's tail to
f2fs_fsync_node_pages/radix_tree_next_chunk/find_get_pages_range_tag — led to
the F2FS-stall-competition theory (memfd stall now default; crashes persist,
so it was likely background activity, not the death site — the µs-long walk
gets ~2 samples at this period and wasn't captured).

**Watchpoints ruled out**: CONFIG_HW_BREAKPOINT not set (only the HAVE_ hook) —
perf breakpoints structurally unavailable. QEMU ruled out (no PL011). Static
RELA anchor scan ruled out (reconstructed ELF lacks findable reloc table).

**Next session plan**: dense-window KIP sampling (period 500–1000, retry loop
until a walk is captured), slide self-calibration from dense samples, symbol
map the walk path itself → finally see exactly where iteration-2 turns around
or dies. All machinery is in place and committed.

## Session 2026-08-22 (final) — KIP sampler debugging trail

The in-process sampler's remaining blocker, isolated by direct experiment:
- per-cpu system-wide events (pid=-1, cpu=X): **EPERM** for shell
- per-task events (pid=getpid(), cpu=-1): open fine (fd>=0) but **count stays 0**
- ioctl-enable, always-on, ring offsets — all ruled out (stats logging added:
  count/head per window)
- simpleperf's 82k-sample capture proves kernel sampling works for shell —
  its attr/attachment shape differs in some detail (next session: attr
  matrix probe — drop exclude_hv, drop sample_period, fork+attach variants —
  until our event counts; then the walk path finally becomes visible).

Also this session: memfd stall (F2FS out of the reclaim race), tree0 hybrid
shape (populated tree + NULL owner), SLIDE_KIP_PERIOD knob, TID-tagged
samples, consumer tid logged, mmap ring offsets fixed to the 4.19 layout
(data_head@0x50, data_tail@0x58).

## Session 2026-08-22 (sampler saga, final state)

attr-matrix results: `exclude_hv=0` fixed counting (variant0 WORKS,
3-6M cycles/window). But on EVERY working variant the ring head never
advances — zero records reach userspace (flush-stats added to prove it:
no flush lines at all). Ring layout (data_head@0x50), overflow resync,
10ms drains, IP-only vs IP|TID, inherit, self-monitor variants — all
ruled out. Limits are not it (max_sample_rate=100k, mlock=516KB).
Window ioctls identified and removed as active saboteurs (RESET zeroed
the count and ENABLE never re-armed). Remaining open question, exactly
bounded: which 4.19 sample-delivery gate (kernel/events_core.c
perf_event_output / arch arm64 pmu throttling / SELinux perf hook)
prevents per-task sample records from reaching the mmap ring while
counting works and simpleperf's process-profiling demonstrably samples.
Next session: trace that path in munch-s-oss, or pivot to
PERF_EVENT_IOC_REFRESH / signal-delivery variants.

## Session 2026-08-22 (sampler endgame)

Source-verified breakthroughs this stretch:
- perf_mmap (events/core.c:5792): per-task + inherit=1 → mmap EINVAL —
  the cause of all six rings failing; inherit=0 (we enumerate threads
  ourselves) → all 6 per-thread rings arm cleanly.
- SET_OUTPUT across different threads' events → EINVAL (different ctxs);
  replaced by per-thread rings.
- attr.size fallbacks 128/112/104 added.
- Final remaining gap: rings armed + events counting, but zero sample
  records reach userspace. simpleperf's -p attach (inherit=1, 279 records)
  still works — next experiment: capture simpleperf's actual syscalls
  (its verbose/dump modes or a syscall tracer) during an attach and diff
  against ours — the delta is now guaranteed small and mechanical.

## Session 2026-08-22 (final-final) — sampler matrix complete

Every delivery model now tested, with the attr fully mirrored from a
captured working simpleperf attach (size fallbacks 128/112/104,
sample_type 0x1c7, read_format 0x7, hv, mmap/comm/sample_id_all/
use_clockid, inherit=0, post-mmap ENABLE, period 20000):
- per-task single event, self ring: counts, no records
- per-thread enumerated events, self rings: armed, no records
- consumer self-open (pid=0 own ctx): armed, no records
- cross-process helper child owning rings on parent threads (simpleperf's
  exact topology): 6 rings armed, no records
- per-cpu system-wide: EPERM (shell)
- simpleperf -p attach on the same process: 279 records (works)
The residual delta is below observable surface (needs ftrace/kprobe-level
tracing, unavailable to shell). Next-session alternatives: (a) aosp
simpleperf source diff of its EventSelectionThread attach path vs ours,
(b) /proc/<tid>/syscall PC polling as a cheap one-sample tracer for the
blocked/hanging consumer (shows the futex-wait PC; a spinning walk would
show the spin-loop address), (c) accept instrument limits and return to
geometry sweeps with the watchdog as the only oracle.

## Session 2026-08-23 — walk visible via simpleperf-as-sampler (BREAKTHROUGH: instrument milestone)

- Wrong-device incident: wireless adb pair was a Samsung S20; munch fingerprint guard aborted
  no-write, files cleaned. Lesson: fingerprint every device before runs.
- Root cause of zero-record sampler: (1) helper grandchild held the attempt pipe write-end
  open — parent read() blocked forever, SLIDE_ATTEMPTS>1 silently never ran (exit=124);
  (2) helper enumerated tids once — per-attempt pselect stallers never got rings.
  Fixes: close fds 3..1023 in helper, parent-death exit, 60ms rescan (fdcf3e3).
- Own-ring sampler STILL zero records (kernel counts but never delivers) — abandoned in
  favor of simpleperf-as-instrument around the munch process:
  `simpleperf record -p $PID -e cpu-cycles:k -c 20000 --duration 25` → 512,596 samples,
  0 lost. Phone panicked after 7/100 attempts (crash window: mid-walk attempt 7).
- Symbol mapping (self-calibrated slide, panicked boot): slide=0x14b3e00000
  (live kimage 0xffffff94bbe80000; hotspot invariant 0x1495b00 holds).
  WALK PATH SAMPLED: rt_mutex_adjust_prio_chain 594 (loop-head pi_lock trylock +0x100,
  EDEADLK exit branch +0xfc), rt_mutex_cleanup_proxy_lock 152, futex_lock_pi 89,
  plist_add 39, plist_del 9, plist_requeue 3, futex_requeue 2, rt_mutex_remove_waiter 0
  (microsecond window). Samples concentrate at loop head → walk enters, detects the
  deadlock cycle, exits; crash is in the rollback race, as designed.
- Artifacts: docs/analysis/2026-08-23-walk-visible-simpleperf.txt, kips-2026-08-23.txt,
  s1-run-2026-08-23.log.
- Next: use visible walk for S1 geometry (remove_waiter rb_erase paint landing on
  boot_id word; readback still garbage 3a46a08065c169a9 on non-crash attempts).

## Session 2026-08-23 (part 2) — k40-faithful S1 re-port: mechanism restored, write pending

ROOT CAUSE of the never-landing S1 write — the original munch port broke the
k40 donor design in four load-bearing places (found by diffing against
f4-root-work/k40-ghostlock, the actual donor source):
1. /dev/null always-ready fds -> pselect returned in microseconds (ret=153);
   k40 uses an UNARMED TIMERFD so pselect parks its fdsets ON THE WAITER
   THREAD KERNEL STACK for the full 5s window (that stack copy IS the paint).
2. `out` fdset moved to a memfd page -> w5..w9 could never paint the kernel
   stack; k40 keeps ALL THREE sets on the stack.
3. word table mis-mined: 10 words with task=w6/lock=w7; k40 paints the FULL
   14-word 4.19 rt_mutex_waiter layout (task=w10, lock=w11, wake=w12).
4. chain FUTEX_UNLOCK_PI skipped on wait-error AND ordered before the paint;
   k40 runs it UNCONDITIONALLY AFTER the window — that unlock walks the
   corrupted chain-lock waiters tree (still holding the stale waiter) and is
   the CONSUMER that runs remove_waiter on the painted words = the S1 write
   trigger. With the paint in place it returns ret=0 (no longer hangs).

STATE AFTER RE-PORT (binary munch-k40e, b8d68276):
- 5s blocking window works (pselect ret=0), sched consumer fires (calls=1
  sched_ok=1), unlock trigger ret=0.
- Paint demonstrably reaches the kernel-stack waiter: no-paint runs survive,
  paint runs crash (walk derefs painted/adjacent stack data).
- SLIDE_PAINT_ONLY=csv knob added for word-set bisection.
- Watchdog tightened to 100us.

NOT LANDED YET: the write. Trigger (errno=35) is racy (~1/8 in the gated
sweep); when it fires, the unlock walk crashes pre-write at every tested
shift (-6..10). No BOOTID-WATCHDOG ffffff-line in any run = boot_id never
written yet. Two false-positive traps documented: per-fork watchdog logs
"changed" on first read per child; cross-boot UUID comparison (shift=6
"write" was just the next boot UUID).

NEXT:
1. Forensics on the triggered crash (timed simpleperf --duration<N sync).
2. Trigger reliability: settle/wake sweep gated on errno=35.
3. Alignment hunt: the "slide payload fake=full write_pc=<page> write_left=
   BOOT_ID" line shows the sprayed-page waiter as an alternative write
   vehicle; the crash is pre-erase — find the deref (pstore blocked).
Artifacts: docs/analysis/2026-08-23-geom/.

## Session 2026-08-23 (part 3) — stable pipeline + STRATEGY: port the poc direct-write route

PIPELINE NOW STABLE (binary munch-mainps 48af5108): EDEADLK trigger fires
100% of attempts (SETTLE=3000 + PSELECT_SEC=2), unconditional post-window
chain unlock returns ret=0, zero panics across every consumer mode tested,
watchdog+readback oracle clean. Word table corrected to OUR kernels RB

## Session 2026-08-23 (part 3) — stable pipeline + STRATEGY: port the poc direct-write route

PIPELINE NOW STABLE (binary munch-mainps 48af5108): EDEADLK trigger fires
100% of attempts (SETTLE=3000 + PSELECT_SEC=2), unconditional post-window
chain unlock returns ret=0, zero panics across every consumer mode tested,
watchdog+readback oracle clean. Word table corrected to OUR kernel's RB
layout (tree@0 / pi@24 / task@48=w6 / lock@56=w7 — verified via
mark_wakeup_next_waiter disasm: waiter+56 lock check, BUG() brk #0x800 on
mismatch — painting task/lock is FORBIDDEN for unlock-path walks).

FINDINGS:
- The stack-paint entry is silent on our kernel in every consumer/timing
  config tested (walks either exit at the EDEADLK branch (+0xfc) or run
  post-cleanup when stale pointers are gone).
- The pre-re-port 1-in-7 panics proved stale-pointer walks DO sometimes
  happen — timing-sensitive, not yet captured deliberately.
- pselect moved to child-main after the requeue (main=pselect route label;
  main's stack hosts the freed proxy waiter; main is RUNNING at T0 so its
  pselect paints while pointers are live). Waiter thread now waits out the
  window then unlocks.

STRATEGY SHIFT — the definitive answer was in triage all along:
CVE-2026-43499-Poc-Analysis/source has the complete PROVEN route our port
lacks: set_pselect_custom(target,value,shape) + put_direct_waiter builds
an ARBITRARY 64-bit write in the SPRAYED PAGE (shape0: parent=VALUE,
left=TARGET, the erase writes value to target; shape1: parent=target-8,
right=value, childless unlink write), verified by a boot_id sidecar oracle
(raw[8]==value&0xff), then run_direct_root_stage: read per_cpu_offset,
walk to cpu __entry_task, patch task/cred, root. The slide/boot_id leak
path is vestigial there. NEXT MAJOR WORK: port the direct-write route
(custom target/value payload + shape1 childless erase + sidecar oracle),
then the percpu root stage. Refs: f4-root-work/triage/CVE-2026-43499-Poc-Analysis.

## Session 2026-08-23 (part 4) — direct-write route PORTED + deliberate UAF hits

PORT COMPLETE (binary munch-direct2 96533e33): poc direct-write route wired —
SLIDE_DIRECT_TARGET/VALUE/SHAPE env -> pselect_custom_* globals ->
prepare_skb_payload FOPS custom branch (shape0: pc=VALUE,left=TARGET;
shape1: pc=TARGET-8,right=VALUE childless unlink) + child-side FOPS payload
refresh + direct-mode entry paint on the stack waiter (childless red links,
task=INIT_TASK, lock=fake_lock -> walk redirected into the page).

RESULT: 15/15 triggers fire, all stable. With SLIDE_CONSUME_USEC=1000000
(walk fired at T0+1s = the waiter's timeout-cleanup window) the phone
PANICKED on attempt 2 — the UAF interleaving now lands ON DEMAND via the
consume-delay knob (first controllable hit; previously 1-in-7 luck).
The crash is pre-write: the mid-cleanup walk reads unpainted stale state.
Boot_id untouched in all runs (readback = boot UUID constant).

NEXT: consume-delay fine sweep around the 1s boundary
(0.4/0.6/0.8/0.9/0.95/1.0/1.05/1.1/1.2/1.5s) x attempts, oracle =
WATCHDOG ffffff line / boot_id marker; the offset where the paint is
live during the reachable stale state converts crashes into writes.
Then the poc read oracle (shape0 boot_id sidecar) and root stage.
