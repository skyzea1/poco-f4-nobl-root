// MUNCH (POCO F4) PORT of Wtrwx/smt878u-ionstack-poc — offset.h
// Kernel: 4.19.157-perf-g1f9b135a6fcc (HyperOS V816.0.12.0.ULMMIXM, A14)
// Sources: kallsyms recovered from shipped boot.img (135k symbols, init_task
//          landmark-verified) + offsetof probe built against munch-s-oss with
//          the shipped .config (tools/offsets_probe), + shipped disassembly
//          frame arithmetic.
#ifndef OFFSET_H
#define OFFSET_H

#define BUILD_VARIANT_LABEL "munch_22021211RG_ULMMIXM"
// Set at runtime by host tool from getprop ro.build.fingerprint
#ifndef BUILD_FINGERPRINT
#define BUILD_FINGERPRINT   "POCO/munch_global/munch:14/UKQ1.231207.002/V816.0.12.0.ULMMIXM:user/release-keys"
#endif

/* POCO F4 munch / 4.19.157 / VA_BITS=39 */
#define KIMAGE_TEXT_BASE 0xffffff8008080000ULL
#define P0_PAGE_OFFSET 0xffffff8000000000ULL
#define P0_PHYS_OFFSET 0x80000000ULL
#define P0_KERNEL_PHYS_LOAD 0x80080000ULL   /* DRAM 0x80000000 + text_offset 0x80000; verify on-device */
#define KERNELSNITCH_IDENTITY_START 0xffffff8000000000ULL
#define KERNELSNITCH_IDENTITY_END 0xffffff9000000000ULL
#define DIRECT_MAP_BASE 0xffffff8000000000ULL
#define DIRECT_MAP_END 0xffffff9000000000ULL
#define VMEMMAP_START 0xffffffbffc000000ULL /* VA39: PAGE_OFFSET - struct-page area; verify */

/*
 * MEASURED geometry (shipped disasm):
 *   futex waiter (inlined requeue_pi in do_futex) = SP0 - 0x198
 *   pselect6: wrapper 0xa0 + core_sys_select 0x1c0, stack_fds @ sp+0x50
 *             -> fds base SP0-0x210 -> waiter base word 15
 *   select:   wrapper 0x80 -> fds base SP0-0x1F0 -> waiter base word 11
 * Vehicle: pselect6 res-race (paint res_out[1/2/3] via all-OUT-ready bits)
 *   task  @ word 15+6 = 21 = res_out[1]
 *   lock  @ word 15+7 = 22 = res_out[2]
 *   prio  @ word 15+8 = 23 = res_out[3]
 * (Samsung T878U: base 16 -> res_out[2/3/4]; ours is one word earlier.)
 */
#define PSELECT_ROUTE_NFDS 320
#define PSELECT_WAITER_WORD_SHIFT 15
#define SLIDE_PSELECT_WORD_SHIFT 15

/* Symbols (image offsets relative to _text == 0). */
#define ASHMEM_MISC_FOPS_OFF 0x2edca18ULL     /* ashmem_misc */
#define ASHMEM_FOPS_OFF 0x20b3288ULL
#define ASHMEM_LLSEEK_OFF 0xc4f1d8ULL
#define ASHMEM_READ_ITER_OFF 0xc4f278ULL
#define ASHMEM_IOCTL_OFF 0xc4f330ULL
#define ASHMEM_COMPAT_IOCTL_OFF 0x0ULL        /* NOT PRESENT in munch kallsyms */
#define HAVE_ASHMEM_COMPAT_IOCTL 0
#define ASHMEM_MMAP_OFF 0xc4fcb0ULL
#define ASHMEM_OPEN_OFF 0xc4fe28ULL
#define ASHMEM_RELEASE_OFF 0xc4fea0ULL
#define ASHMEM_SHOW_FDINFO_OFF 0xc4ffb8ULL
#define CONFIGFS_READ_FILE_OFF 0x2f5cd8ULL
#define CONFIGFS_WRITE_FILE_OFF 0x2f5e38ULL
#define NOOP_LLSEEK_OFF 0x242e00ULL
#define NO_LLSEEK_OFF 0x242e08ULL
#define INIT_TASK_OFF 0x2d9c1c0ULL            /* landmark-verified */
#define ROOT_TASK_GROUP_OFF 0x304fd80ULL
#define SELINUX_BLOB_SIZES_OFF 0x0ULL
#define HAVE_SELINUX_BLOB_SIZES 0
#define SELINUX_ENFORCING_OFF 0x3b12000ULL    /* selinux_state (bss), enforcing@+1 */
#define SECURITY_HOOK_HEADS_OFF 0x2684bb8ULL
#define KMALLOC_CACHES_OFF 0x26846b8ULL
#define ANON_PIPE_BUF_OPS_OFF 0x18ea940ULL
#define MODPROBE_PATH_OFF 0x2dac410ULL
#define FAIR_SCHED_CLASS_OFF 0x1589da0ULL

/* Computed addresses (image VA = KIMAGE_TEXT_BASE + _OFF) */
#define ASHMEM_MISC_FOPS (KIMAGE_TEXT_BASE + ASHMEM_MISC_FOPS_OFF)
#define ASHMEM_FOPS (KIMAGE_TEXT_BASE + ASHMEM_FOPS_OFF)
#define ASHMEM_LLSEEK (KIMAGE_TEXT_BASE + ASHMEM_LLSEEK_OFF)
#define ASHMEM_READ_ITER (KIMAGE_TEXT_BASE + ASHMEM_READ_ITER_OFF)
#define ASHMEM_IOCTL (KIMAGE_TEXT_BASE + ASHMEM_IOCTL_OFF)
#define ASHMEM_COMPAT_IOCTL (KIMAGE_TEXT_BASE + ASHMEM_COMPAT_IOCTL_OFF)
#define ASHMEM_MMAP (KIMAGE_TEXT_BASE + ASHMEM_MMAP_OFF)
#define ASHMEM_OPEN (KIMAGE_TEXT_BASE + ASHMEM_OPEN_OFF)
#define ASHMEM_RELEASE (KIMAGE_TEXT_BASE + ASHMEM_RELEASE_OFF)
#define ASHMEM_SHOW_FDINFO (KIMAGE_TEXT_BASE + ASHMEM_SHOW_FDINFO_OFF)
#define CONFIGFS_READ_FILE (KIMAGE_TEXT_BASE + CONFIGFS_READ_FILE_OFF)
#define CONFIGFS_WRITE_FILE (KIMAGE_TEXT_BASE + CONFIGFS_WRITE_FILE_OFF)
#define CONFIGFS_READ_ITER CONFIGFS_READ_FILE
#define CONFIGFS_BIN_WRITE_ITER CONFIGFS_WRITE_FILE
#define COPY_SPLICE_READ (KIMAGE_TEXT_BASE + COPY_SPLICE_READ_OFF)
#define NOOP_LLSEEK (KIMAGE_TEXT_BASE + NOOP_LLSEEK_OFF)
#define NO_LLSEEK (KIMAGE_TEXT_BASE + NO_LLSEEK_OFF)
#define INIT_TASK (KIMAGE_TEXT_BASE + INIT_TASK_OFF)
#define ROOT_TASK_GROUP (KIMAGE_TEXT_BASE + ROOT_TASK_GROUP_OFF)
#define SELINUX_BLOB_SIZES (KIMAGE_TEXT_BASE + SELINUX_BLOB_SIZES_OFF)
#define SELINUX_ENFORCING (KIMAGE_TEXT_BASE + SELINUX_ENFORCING_OFF)
#define SECURITY_HOOK_HEADS (KIMAGE_TEXT_BASE + SECURITY_HOOK_HEADS_OFF)
#define KMALLOC_CACHES (KIMAGE_TEXT_BASE + KMALLOC_CACHES_OFF)
#define ANON_PIPE_BUF_OPS (KIMAGE_TEXT_BASE + ANON_PIPE_BUF_OPS_OFF)
#define MODPROBE_PATH (KIMAGE_TEXT_BASE + MODPROBE_PATH_OFF)
#define FAIR_SCHED_CLASS (KIMAGE_TEXT_BASE + FAIR_SCHED_CLASS_OFF)

/* Aliases expected by ghostlock codebase (common.h/root.c/util.c) */
#define INIT_CRED (KIMAGE_TEXT_BASE + 0x0ULL) /* patched via cred probe; not static on munch */
#define ENTRY_TASK INIT_TASK
#define PER_CPU_OFFSET INIT_TASK

/* selinux cred blob (compat for root.c; blob offsets via CONFIGFS aliases above) */
#define SELINUX_CRED_BLOB_OFF 0
#define SELINUX_CRED_OSID_OFF 0
#define SELINUX_CRED_SID_OFF 4

/* seccomp / cred compat (read via pipe_physrw path on munch) */
#define SECCOMP_MODE_OFF 0x00
#define SECCOMP_FILTER_COUNT_OFF 0x04
#define SECCOMP_FILTER_OFF 0x08
#define STRUCT_PAGE_SIZE 0x40
#define STRUCT_SLAB_CACHE_OFF 0x08
#define STRUCT_PAGE_TYPE_OFF 0x30
#define PIPE_BUF_FLAG_CAN_MERGE 0x10

/* KASLR-independent helpers already in common.h; ensure no duplicate:
 * INIT_TASK / SELINUX_ENFORCING / SECURITY_HOOK_HEADS / KMALLOC_CACHES /
 * ANON_PIPE_BUF_OPS are defined above as computed addresses. */

/* Legacy compat shims expected by ghostlock src - aresin-style offsets.h */
#define COPY_SPLICE_READ_OFF 0x0ULL
#define RIGHT_OFF 0x4440
#define LEFT_OFF 0x5550
#define PIPE_BUFFER_SLOTS 32
#define PIPE_BUFFER_SIZE 0x28

/* SLIDE anchors — derived from firmware/kernel.Image 49M shipped carve
 * (boot.img[4096:+0x3048810], KIMAGE 0xffffff8008080000) via
 * shipped.elf kallsyms (vmlinux-to-elf 135k, init_task landmark 0x2d9c1c0) +
 * llvm-objdump -t. Fast DATA path: OFF = VA - KIMAGE. */
#define SLIDE_NFULNL_LOGGER_OFF 0x02d92478ULL       /* T878U 0x31a3e70 -> munch 0x2d92478 (nfulnl_logger) */
#define SLIDE_LOGGERS_0_1_OFF 0x02d923a0ULL         /* T878U 0x31a3d98 -> munch 0x2d923a0 (loggers) */
#define SLIDE_RANDOM_BOOT_ID_DATA_OFF 0x02e35848ULL /* live kern entry: boot_id procname@0x2997c80, data@+8 = 0xffffff800aeb5848 (proc_do_uuid hex-prints this buffer) */
#define SLIDE_INIT_TASK_OFF INIT_TASK_OFF
#define SLIDE_ROOT_TASK_GROUP_OFF ROOT_TASK_GROUP_OFF
#define SLIDE_SYSCTL_BOOTID_OFF 0x02e35848ULL       /* same boot_id data buffer (was 0x32ea2c4 = wrong .bss object near bootid_spinlock -> panics + no leak) */
#define SLIDE_NFULNL_LOGGER_IMAGE (KIMAGE_TEXT_BASE + SLIDE_NFULNL_LOGGER_OFF)
#define SLIDE_LOGGERS_0_1_IMAGE (KIMAGE_TEXT_BASE + SLIDE_LOGGERS_0_1_OFF)
#define SLIDE_RANDOM_BOOT_ID_DATA_IMAGE (KIMAGE_TEXT_BASE + SLIDE_RANDOM_BOOT_ID_DATA_OFF)
#define SLIDE_INIT_TASK_IMAGE (KIMAGE_TEXT_BASE + SLIDE_INIT_TASK_OFF)
#define SLIDE_ROOT_TASK_GROUP_IMAGE (KIMAGE_TEXT_BASE + SLIDE_ROOT_TASK_GROUP_OFF)
#define SLIDE_SYSCTL_BOOTID_IMAGE (KIMAGE_TEXT_BASE + SLIDE_SYSCTL_BOOTID_OFF)

/* task_struct (probe, shipped config) */
#define TASK_PID_OFF 0x638
#define TASK_TGID_OFF 0x63c
#define TASK_STACK_OFF 0x60
#define TASK_REAL_PARENT_OFF 0x648
#define TASK_ATOMIC_FLAGS_OFF 0x608
#define TASK_REAL_CRED_OFF 0x7e0
#define TASK_CRED_OFF 0x7e8
#define TASK_COMM_OFF 0x7f0
#define TASK_TASKS_OFF 0x538
#define TASK_PI_LOCK_OFF 0x8b4
#define TASK_PI_WAITERS_OFF 0x8c0
#define TASK_PI_TOP_TASK_OFF 0x8d0
#define TASK_PI_BLOCKED_ON_OFF 0x8d8
#define TASK_THREAD_INFO_FLAGS_OFF 0x00
#define TASK_SECCOMP_OFF 0x890
#define TASK_SECCOMP_FILTER_OFF 0x898
#define TASK_SCHED_CLASS_OFF 0xc0
#define TASK_POLICY_OFF 0x4c0

/* fake task fields */
#define FAKE_TASK_USAGE_OFF 0x68
#define FAKE_TASK_CPU_OFF 0x84
#define FAKE_TASK_PRIO_OFF 0xac
#define FAKE_TASK_STATIC_PRIO_OFF 0xb0
#define FAKE_TASK_NORMAL_PRIO_OFF 0xb4
#define FAKE_TASK_RT_PRIORITY_OFF 0xb8
#define FAKE_TASK_SCHED_CLASS_OFF 0xc0
#define FAKE_TASK_POLICY_OFF 0x4c0
#define FAKE_TASK_DL_RUNTIME_OFF 0x3f0
#define FAKE_TASK_DL_FLAGS_OFF 0x428
#define FAKE_TASK_TASK_GROUP_OFF 0x3c8
#define FAKE_TASK_PI_LOCK_OFF 0x8b4
#define FAKE_TASK_PI_WAITERS_OFF 0x8c0
#define FAKE_TASK_PI_TOP_TASK_OFF 0x8d0
#define FAKE_TASK_PI_BLOCKED_ON_OFF 0x8d8

/* rt_mutex (PLAIN layout — NOT Samsung's extended one!) */
#define RTMUTEX_WAIT_LOCK_OFF 0x00
#define RTMUTEX_WAITERS_ROOT_OFF 0x08
#define RTMUTEX_WAITERS_LEFTMOST_OFF 0x10
#define RTMUTEX_OWNER_OFF 0x18

/* rt_mutex_waiter (identical to Samsung) */
#define WAITER_LOCAL_OFF 0x80
#define WAITER_TREE_ENTRY_OFF 0x00
#define WAITER_PI_TREE_ENTRY_OFF 0x18
#define WAITER_TASK_OFF 0x30
#define WAITER_LOCK_OFF 0x38
#define WAITER_PRIO_OFF 0x40
#define WAITER_DEADLINE_OFF 0x48
#define FAKE_WAITER_SIZE 0x50

/* Wtrwx compat shims (same values, different names) */
#define FAKE_WAITER_TREE_ENTRY_OFF WAITER_TREE_ENTRY_OFF
#define FAKE_WAITER_PI_TREE_ENTRY_OFF WAITER_PI_TREE_ENTRY_OFF
#define FAKE_WAITER_TASK_OFF WAITER_TASK_OFF
#define FAKE_WAITER_LOCK_OFF WAITER_LOCK_OFF
#define FAKE_WAITER_PRIO_OFF WAITER_PRIO_OFF
#define FAKE_WAITER_DEADLINE_OFF WAITER_DEADLINE_OFF

/* Legacy aresin shims — different layout, only 2 extras needed after above */
#define FAKE_WAITER_TREE_PRIO_OFF 0x18
#define FAKE_WAITER_TREE_DEADLINE_OFF 0x20
#define FAKE_WAITER_PI_TREE_PRIO_OFF 0x40
#define FAKE_WAITER_PI_TREE_DEADLINE_OFF 0x48
#define FAKE_WAITER_WAKE_STATE_OFF 0x60
#define FAKE_WAITER_WW_CTX_OFF 0x68

/* file_operations field offsets (arm64 4.19, from Wtrwx offset.h:216-228) */
#define FOPS_OWNER_OFF 0x00
#define FOPS_LLSEEK_OFF 0x08
#define FOPS_READ_OFF 0x10
#define FOPS_WRITE_OFF 0x18
#define FOPS_READ_ITER_OFF 0x20
#define FOPS_WRITE_ITER_OFF 0x28
#define FOPS_IOCTL_OFF 0x48
#define FOPS_COMPAT_IOCTL_OFF 0x50
#define FOPS_MMAP_OFF 0x58
#define FOPS_OPEN_OFF 0x68
#define FOPS_RELEASE_OFF 0x78
#define FOPS_SPLICE_READ_OFF 0xb8
#define FOPS_SHOW_FDINFO_OFF 0xd8

/* configfs aliases (ghostlock util.c expects CONFIGFS_* names) */
#define CONFIGFS_READ_ITER_OFF CONFIGFS_READ_FILE_OFF
#define CONFIGFS_BIN_WRITE_ITER_OFF CONFIGFS_WRITE_FILE_OFF

/* Layout: Wtrwx uses 0x1350/0x2220 etc for fake page carve */
#define LOCK_OFF 0x1350
#define W0_OFF 0x2220
#define FOPS_OFF 0x1000
#define SCRATCH_OFF 0x3000
#define FAKE_TASK_OFF 0x3200

/* mm/page/pipe/cred */
#define MM_OWNER_OFF 0x328
#define MM_STRUCT_SZ 0x380
#define STRUCT_PAGE_SIZE 0x40
#define STRUCT_PAGE_COMPOUND_HEAD_OFF 0x08
#define PIPE_BUFFER_SIZE 0x28
#define CRED_UID_OFF 4
#define CRED_SECUREBITS_OFF 0x24
#define CRED_CAPS_OFF 0x30
#define CRED_SECURITY_OFF 0x78
#define CRED_SIZE 0xa8

#define SECCOMP_MODE_OFF 0x00
#define SECCOMP_FILTER_OFF 0x08
#define TIF_SECCOMP_BIT 11              /* verify: 4.19 arm64 TIF_SECCOMP */
#define PFA_NO_NEW_PRIVS_BIT 0

/* configfs_buffer — munch 4.19.157 HEAD:fs/configfs/file.c:45-63
 * mutex 32B per HEAD:include/linux/mutex.h:53-66 + qspinlock 4B (qspinlock_types.h:31)
 *   + osq 4B (osq_lock.h:15) + list_head 16 (types.h:189) with CONFIG_MUTEX_SPIN_ON_OWNER=y */
#define CFG_COUNT_OFF           0   // 0x0  configfs_buffer.count
#define CFG_POS_OFF             8   // 0x8  pos (loff_t)
#define CFG_PAGE_OFF            16  // 0x10 page
#define CFG_OPS_OFF             24  // 0x18 ops
#define CFG_MUTEX_OFF           32  // 0x20 mutex (size 32)
#define CFG_NEEDS_READ_FILL_OFF 64  // 0x40 needs_read_fill
#define CFG_READ_IN_PROGRESS_OFF 68 // 0x44 read_in_progress (bool)
#define CFG_WRITE_IN_PROGRESS_OFF 69 // 0x45 write_in_progress (bool)
#define CFG_BIN_BUFFER_OFF      72  // 0x48 bin_buffer (pad 2 after bools)
#define CFG_BIN_BUFFER_SIZE_OFF 80  // 0x50 bin_buffer_size
#define CFG_CB_MAX_SIZE_OFF     84  // 0x54 cb_max_size
#define CFG_ITEM_OFF            88  // 0x58 item
#define CFG_OWNER_OFF           96  // 0x60 owner
#define CFG_ATTR_OFF            104 // 0x68 union attr/bin_attr
#define CFG_BUFFER_SIZE         112 // 0x70 sizeof(configfs_buffer)

#endif
