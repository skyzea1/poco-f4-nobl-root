// SPDX-License-Identifier: GPL-2.0
/*
 * 4.19 late-load symbol compatibility layer for the POCO F4 (munch) stock
 * kernel 4.19.157-perf-g1f9b135a6fcc.
 *
 * Resolves (via the kallsyms_lookup_name address passed as kln=<addr> by the
 * GhostLock payload) every symbol that KernelSU mainline links against but the
 * stock non-GKI 4.19 kernel does not export, plus a few 4.19 equivalents.
 */
#include <linux/module.h>
#include <linux/moduleparam.h>
#include <linux/kernel.h>
#include <linux/version.h>
#include <linux/types.h>
#include <linux/err.h>
#include <linux/mm.h>
#include <linux/sched.h>
#include <linux/cred.h>
#include <linux/pid.h>
#include <linux/user_namespace.h>
#include <linux/fs.h>
#include <linux/namei.h>
#include <linux/nsproxy.h>
#include <linux/proc_ns.h>
#include <linux/uaccess.h>
#include <linux/task_work.h>
#include <linux/seccomp.h>
#include <linux/tracepoint.h>
#include <linux/fsnotify_backend.h>
#include <asm/pgtable.h>
#include <asm/fixmap.h>
#include <asm-generic/fixmap.h>

#include "ksu_419_compat.h"

unsigned long ksu419_kln;
module_param_named(kln, ksu419_kln, ulong, 0);

typedef unsigned long (*ksu419_kln_t)(const char *);
static ksu419_kln_t ksu419_kln_fn;

unsigned long ksu419_kln_lookup(const char *name)
{
    if (!ksu419_kln_fn)
        return 0;
    return ksu419_kln_fn(name);
}

/* ---- data symbols ---- */
struct selinux_state *ksu419_selinux_state;
struct mm_struct *ksu419_init_mm;
const struct proc_ns_operations *ksu419_mntns_operations;
void *ksu419_tasklist_lock; /* rwlock_t * */
struct tracepoint *ksu419_tracepoint_sys_enter;

/* ---- function symbols ---- */
int (*ksu419_task_work_add)(struct task_struct *, struct callback_head *, bool);
struct user_struct *(*ksu419_alloc_uid)(kuid_t);
void (*ksu419_free_uid)(struct user_struct *);
void (*ksu419_change_pid)(struct task_struct *, int, struct pid *);
struct task_struct *(*ksu419_find_task_by_vpid)(pid_t);
const struct cred *(*ksu419_get_task_cred)(struct task_struct *);
int (*ksu419_avc_has_perm)(struct selinux_state *, u32, u32, u16, u32, struct common_audit_data *);
int (*ksu419_kallsyms_lookup_size_offset)(unsigned long, unsigned long *, unsigned long *);
const char *(*ksu419_kallsyms_lookup)(unsigned long, unsigned long *, unsigned long *, char **, char *);
void (*ksu419_ext4_unregister_sysfs)(struct super_block *);
struct fsnotify_group *(*ksu419_fsnotify_alloc_group)(const void *);
void (*ksu419_fsnotify_destroy_group)(struct fsnotify_group *);
void (*ksu419_fsnotify_init_mark)(struct fsnotify_mark *, struct fsnotify_group *);
void (*ksu419_fsnotify_put_mark)(struct fsnotify_mark *);
void (*ksu419_fsnotify_destroy_mark)(struct fsnotify_mark *, struct fsnotify_group *);
int (*ksu419_fsnotify_add_mark)(struct fsnotify_mark *, void *, unsigned int, int);
static void (*ksu419_set_fixmap)(int, phys_addr_t, pgprot_t);
void (*ksu419_seccomp_filter_release)(struct task_struct *);
static long (*ksu419_strncpy_from_unsafe_fn)(char *, const void *, long);
static long (*ksu419_ns_get_path_fn)(struct path *, struct task_struct *, const struct proc_ns_operations *);
static int (*ksu419_path_mount_fn)(const char *, struct path *, const char *, unsigned long, void *);
static int (*ksu419_path_umount_fn)(struct path *, int);

static void ksu419_stub_noop_task(struct task_struct *t)
{
    (void)t;
}

long ksu419_strncpy_from_unsafe(char *dst, const void *unsafe_addr, long count)
{
    if (ksu419_strncpy_from_unsafe_fn)
        return ksu419_strncpy_from_unsafe_fn(dst, unsafe_addr, count);
    return -ENOSYS;
}

long ksu419_call_syscall(const char *name, struct pt_regs *regs)
{
    unsigned long addr = ksu419_kln_lookup(name);
    long (*fn)(const struct pt_regs *);

    if (!addr && !strncmp(name, "__arm64_sys_", 12)) {
        char alt[64];
        snprintf(alt, sizeof(alt), "sys_%s", name + 12);
        addr = ksu419_kln_lookup(alt);
    }
    if (!addr) {
        pr_warn("ksu419: syscall %s not found\n", name);
        return -ENOSYS;
    }
    fn = (void *)addr;
    return fn(regs);
}

long ksu419_ns_get_path(struct path *path, struct task_struct *task, const struct proc_ns_operations *ns_ops)
{
    void *ret;

    if (!ksu419_ns_get_path_fn)
        return -ENOSYS;
    ret = ksu419_ns_get_path_fn(path, task, ns_ops);
    if (IS_ERR_OR_NULL(ret))
        return ret ? PTR_ERR(ret) : -ENOENT;
    return 0;
}

int ksu419_path_mount(const char *dev_name, struct path *path, const char *type_page, unsigned long flags, void *data_page)
{
    if (ksu419_path_mount_fn)
        return ksu419_path_mount_fn(dev_name, path, type_page, flags, data_page);
    return -ENOSYS;
}

int ksu419_path_umount(struct path *path, int flags)
{
    if (ksu419_path_umount_fn)
        return ksu419_path_umount_fn(path, flags);
    return -ENOSYS;
}

void *ksu419_set_fixmap_offset(int idx, unsigned long phys)
{
    unsigned long addr;

    if (ksu419_set_fixmap)
        ksu419_set_fixmap(idx, phys & PAGE_MASK, FIXMAP_PAGE_NORMAL);
    addr = __fix_to_virt((unsigned long)idx);
    return (void *)(addr + (phys & ~PAGE_MASK));
}

void ksu419_clear_fixmap(int idx)
{
    if (ksu419_set_fixmap)
        ksu419_set_fixmap(idx, 0, FIXMAP_PAGE_CLEAR);
}

#define KSU419_FN(fn, type, name) do { \
        unsigned long __a = ksu419_kln_lookup(name); \
        fn = (type)(void *)__a; \
        if (!__a) pr_warn("ksu419: missing symbol %s\n", name); \
    } while (0)

static void *ksu419_data(const char *name)
{
    unsigned long a = ksu419_kln_lookup(name);
    if (!a)
        pr_warn("ksu419: missing data symbol %s\n", name);
    return (void *)a;
}

void ksu419_compat_init(void)
{
    if (!ksu419_kln) {
        pr_err("ksu419: no kln= module parameter; cannot resolve 4.19 symbols\n");
        return;
    }
    ksu419_kln_fn = (ksu419_kln_t)(void *)ksu419_kln;
    pr_info("ksu419: kln=%px\n", (void *)ksu419_kln);

    ksu419_selinux_state = ksu419_data("selinux_state");
    ksu419_init_mm = ksu419_data("init_mm");
    ksu419_mntns_operations = ksu419_data("mntns_operations");
    ksu419_tasklist_lock = ksu419_data("tasklist_lock");
    ksu419_tracepoint_sys_enter = ksu419_data("__tracepoint_sys_enter");

    KSU419_FN(ksu419_task_work_add, int (*)(struct task_struct *, struct callback_head *, bool), "task_work_add");
    KSU419_FN(ksu419_alloc_uid, struct user_struct *(*)(kuid_t), "alloc_uid");
    KSU419_FN(ksu419_free_uid, void (*)(struct user_struct *), "free_uid");
    KSU419_FN(ksu419_change_pid, void (*)(struct task_struct *, int, struct pid *), "change_pid");
    KSU419_FN(ksu419_find_task_by_vpid, struct task_struct *(*)(pid_t), "find_task_by_vpid");
    KSU419_FN(ksu419_get_task_cred, const struct cred *(*)(struct task_struct *), "get_task_cred");
    KSU419_FN(ksu419_avc_has_perm, int (*)(struct selinux_state *, u32, u32, u16, u32, struct common_audit_data *), "avc_has_perm");
    KSU419_FN(ksu419_kallsyms_lookup_size_offset, int (*)(unsigned long, unsigned long *, unsigned long *), "kallsyms_lookup_size_offset");
    KSU419_FN(ksu419_kallsyms_lookup, const char *(*)(unsigned long, unsigned long *, unsigned long *, char **, char *), "kallsyms_lookup");
    KSU419_FN(ksu419_ext4_unregister_sysfs, void (*)(struct super_block *), "ext4_unregister_sysfs");
    KSU419_FN(ksu419_fsnotify_alloc_group, struct fsnotify_group *(*)(const void *), "fsnotify_alloc_group");
    KSU419_FN(ksu419_fsnotify_destroy_group, void (*)(struct fsnotify_group *), "fsnotify_destroy_group");
    KSU419_FN(ksu419_fsnotify_init_mark, void (*)(struct fsnotify_mark *, struct fsnotify_group *), "fsnotify_init_mark");
    KSU419_FN(ksu419_fsnotify_put_mark, void (*)(struct fsnotify_mark *), "fsnotify_put_mark");
    KSU419_FN(ksu419_fsnotify_destroy_mark, void (*)(struct fsnotify_mark *, struct fsnotify_group *), "fsnotify_destroy_mark");
    KSU419_FN(ksu419_fsnotify_add_mark, int (*)(struct fsnotify_mark *, void *, unsigned int, int), "fsnotify_add_mark");
    KSU419_FN(ksu419_set_fixmap, void (*)(int, phys_addr_t, pgprot_t), "__set_fixmap");
    KSU419_FN(ksu419_seccomp_filter_release, void (*)(struct task_struct *), "seccomp_filter_release");
    KSU419_FN(ksu419_strncpy_from_unsafe_fn, long (*)(char *, const void *, long), "strncpy_from_unsafe");
    KSU419_FN(ksu419_ns_get_path_fn, long (*)(struct path *, struct task_struct *, const struct proc_ns_operations *), "ns_get_path");
    KSU419_FN(ksu419_path_mount_fn, int (*)(const char *, struct path *, const char *, unsigned long, void *), "path_mount");
    KSU419_FN(ksu419_path_umount_fn, int (*)(struct path *, int), "path_umount");

    if (!ksu419_seccomp_filter_release)
        ksu419_seccomp_filter_release = ksu419_stub_noop_task;

    pr_info("ksu419: compat symbols resolved\n");
}