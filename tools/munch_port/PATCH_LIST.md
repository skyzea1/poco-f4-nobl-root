# Munch port patch list — Wtrwx smt878u-ionstack-poc → POCO F4 munch 4.19.157 VA39
# Sources: Wtrwx src/exploit/{offset.h,common.h,fops.c,slide.c} vs tools/munch_port/offset.h (58a565d, 57 fields)
# All work is cloud-only (Codespace 8c/32GB + Actions ubuntu-22.04) per user request.

## 1) Waiter shift 15 — res_out[1/2/3] res-race (core fix)

- **Upstream** `src/exploit/offset.h:33-35` `PSELECT_WAITER_WORD_SHIFT 16` / `SLIDE_PSELECT_WORD_SHIFT 16` (comment L23-32 heap fallback)
- **Munch** `tools/munch_port/offset.h:39-41` `15` (`futex waiter SP0-0x198` vs `pselect6 wrapper 0xa0+core 0x1c0 @sp+0x50 → fds base SP0-0x210 → waiter base word 15`; `select` word 11)
- **Math** `words_per_set=(320+63)/64=5`, `user_words=3*5=15 (0..14)`, `total=6*5=30`, `shift 15 → global 15..24` → `21/5=4 → res_out[1]`
- **Paint** `task@21=res_out[1] lock@22=res_out[2] prio@23=res_out[3]` — one word earlier than T878U `22/23/24=res_out[2/3/4]`
- **Fops** `src/exploit/fops.c:117 pselect_words_per_set()`, `:134 pselect_fake_waiter_words()=10 (0x50/8)`, `:138 pselect_fake_waiter_user_reachable()` returns false at 15 (by design—res-race bypasses the `in/out/ex` guard), `prepare_pselect_fdsets()` currently `out,2/3/4` must become `out,1/2/3`, `slide.c:9 SLIDE_PSELECT_NFDS`, `:13 SLIDE_PSELECT_WORD_SHIFT` fallback, `:20 SLIDE_WAITER_QWORDS=10`, `:87 slide_pselect_word_shift()`, `:185 prepare_slide_pselect_fdsets()` maps task@6,7 lock@7,8 prio@8 → global 21/22/23
- **common.h** `common.h:144 #ifndef PSELECT_WAITER_WORD_SHIFT 0` → ensure overridden via offset.h to 15
- **Action** `offset.h:34` `16→15` already done in `munch_port`; forked `offset.h` must carry 15; `fops.c:2100-2102` `out,2/3/4→out,1/2/3`; keep `pselect_fake_waiter_words()=10`; update log helpers `fops.c:148-163`, `slide.c:110-123`, `slide.c:352-362` consumer guard.

## 2) fops route caller — stay pselect (not select)

- `fops.c:122 pselect_bytes_per_set()=5*8=40`, `:120 pselect_uses_stack_bitmap()=40<=256/6 (42)` → true, so `pselect_can_install_fake_waiter()` (stack + res-race) stays feasible.
- Vehicle `fops.c:2092 prepare_pselect_fdsets()`, `2076 open_selected_fds()`, `2128 do_pselect_fake_lock_route()` + `2227 pselect(PSELECT_ROUTE_NFDS,&in,out,&ex,&pto)` — the pselect6 path (all-OUT-ready timerfd).
- `PSELECT_ROUTE_NFDS 320` unchanged (`offset.h:39`); `320*6*8=240<256 SELECT_STACK_ALLOC` keeps stack buffer.
- **Action** No nfds change; update `prepare_pselect_fdsets` mapping per #1; keep `do_pselect_fake_lock_route`; `common.h:140-141 PSELECT_ROUTE_NFDS 320` already matches.

## 3) Slide anchors — nfulnl_logger boot_id oracle

- **Upstream** `src/exploit/offset.h:98-115` `SLIDE_NFULNL_LOGGER_OFF 0x31a3e70`, `SLIDE_LOGGERS_0_1 0x31a3d98`, `SLIDE_RANDOM_BOOT_ID_DATA 0x02ef61f8`, `SLIDE_SYSCTL_BOOTID 0x03249f98` → `common.h:154-162 P0_DATA_ALIAS_CONST()`
- `slide.c:463 open("/proc/sys/kernel/random/boot_id")`, `460 slide_read_stext()` parses 16 hex L478-500, checks `leaked>>48==0xffff L501`, `507 off=p0_alias_image_offset(SLIDE_NFULNL_LOGGER)`, `508 stext=leaked-off`, `515 slide_child_leak_stext()` via `CMP_REQUEUE_PI` route L532, `540 slide_read_stext()`. Also `fops.c:2370 restore_slide_boot_id()` uses `SLIDE_RANDOM_BOOT_ID_DATA`/`SLIDE_SYSCTL_BOOTID`.
- **Munch** `tools/munch_port/offset.h:144-146 #warning "SLIDE_* TODO"` — no values yet.
- **Action** Fork `offset.h:98-115` — derive munch equivalents from `firmware/kernel.Image` kallsyms (`nfulnl_logger`, `loggers_0_1` in `net/netfilter/nfnetlink_log.c`, `random boot_id` in `drivers/char/random.c`, `sysctl bootid` table) + verify via `llvm-objdump`. Do not reuse `0x31a3e70` etc.

## 4) KIMAGE VA39 geometry — direct-map, not text base

- `KIMAGE_TEXT_BASE 0xffffff8008080000` **identical** upstream `offset.h:13` = munch `offset.h:17` — no patch.
- VA39 differs:
  - `P0_PAGE_OFFSET` `upstream 0xffffffc000000000` → `munch 0xffffff8000000000`
  - `KERNELSNITCH_IDENTITY_*` `ffffffc000000000-ffffffffffffffff` → `ffffff8000000000-ffffff9000000000`
  - `DIRECT_MAP_BASE/END` `ffffffc.../ffffffffffffffff` → `ffffff8000000000/ffffff9000000000`
  - `VMEMMAP_START` `0xffffffbc00000000` → `0xffffffbffc000000`
- Affects `common.h:110 DIRECT_MAP_PAGES`, `134 P0_DATA_ALIAS_CONST(image)=P0_PAGE_OFFSET|((image-KIMAGE)+PHYS_DELTA)`, `data_addr()`, `p0_data_alias()`, kernelsnitch window, `pipe direct_to_page`.
- **Action** Keep `KIMAGE_TEXT_BASE`, replace `P0_PAGE_OFFSET/DIRECT_MAP_*/KERNELSNITCH_*/VMEMMAP_START` in forked `offset.h` with munch VA39; verify `P0_KERNEL_PHYS_LOAD 0x80080000 (DRAM 0x80000000+0x80000)` on-device.

## 5) rt_mutex PLAIN vs Samsung extended + dependent deltas

- **Upstream** `offset.h:125-130` extended: `WAIT_LOCK 0x00, OWNER_CPU 0x04, OWNER_TASK 0x08, WAITERS_ROOT 0x10, LEFTMOST 0x18, OWNER 0x20` (size 0x28)
- **Munch** `offset.h:107-111` PLAIN mainline 4.19: `WAIT_LOCK 0x00, WAITERS_ROOT 0x08 ← was 0x10, LEFTMOST 0x10 ← 0x18, OWNER 0x18 ← 0x20` (no OWNER_CPU/TASK)
- `rt_mutex_waiter` **identical** both: `offset.h:132-138 = munch:113-120` `WAITER_* 0x00/0x18/0x30/0x38/0x40/0x48 size 0x50`
- Impacts `fops.c:1283-1292 kernel_read64(fd, expected_lock+RTMUTEX_*)`, `1493 wait_lock_word` — shrinks 8 bytes.
- Also sync munch deltas already in `munch_port/offset.h`: `MM_STRUCT_SZ 0x380 L125` vs upstream `0x400 L172 / common.h:55 0x3c0`, `MM_OWNER_OFF 0x328 L124` vs `888 L171`, `TASK_* 0x638/0x538/0x8c0` L70-88 vs `0x640/0x540/0x8e0`, `CRED_* 0x24/0x30/0x78 L130-132` vs `36/40/120`, `FAKE_TASK_* L90-105`, `configfs_buffer CFG_*` L140-142 vs upstream `104/96/104/112/116 L165-169`
- **Action** Fork `offset.h:125-130 → munch 108-111`; keep waiter defs; carry over munch dependent deltas.

## 6) Configfs/KASLR — already patched / still TODO

- `configfs_buffer` **patched** in `munch_port/offset.h:140-158` (`fs/configfs/file.c:45-63`, mutex 32B per `mutex.h:53-66` + qspinlock + osq + list_head, `CONFIG_MUTEX_SPIN_ON_OWNER=y` verified). `TIF_SECCOMP 11` verified `arch/arm64/include/asm/thread_info.h:87`.
- `SLIDE_*` still TODO — requires `firmware/kernel.Image` kallsyms + `llvm-objdump` derivation.

## Build notes (cloud-only)

- Kernel build fits `ubuntu-22.04` standard via `DEBUG_INFO`/`KALLSYMS` off + `-j2→-j1` link retry (`tools/build_kernel.sh:222-250`, `build-kernel.yml:19 ubuntu-22.04`).
- PoC `ghostlock/Makefile` is Windows-only (`/d/Android ndk 25.1 windows-x86_64` L32-34, `API ?=28` L1). Cloud needs NDK r29 `linux-x86_64` + `API ?=31` + `ANDROID_NDK_HOME` + `NDK_HOST_TAG` logic (see subagent 3 patch).
- `pc-tool/payloads/README.md` + `docs/STAGED-ADB-TEST-KIT.md` (S0 dry → S1 slide → S2 ks-probe → S3 full last, 1-D kmalloc_caches[52] bucket 11 0x800) already created.
- `Linuxoid` repos: `Mi8E5-Unlocker` = docs-only (Release zip has ABLs, not in git); `Poc-Analysis` = `generate_target.py 1867L` porting framework (boot.img → target.h via kallsyms+BTF+objdump+derive_pselect_layout) with `preload.so` template — relevant for boot_id generation pass.
