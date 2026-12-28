/* SPDX-License-Identifier: GPL-2.0 */
/*
 * 4.19 late-load symbol compatibility layer for the POCO F4 (munch) stock
 * kernel 4.19.157-perf-g1f9b135a6fcc.
 *
 * KernelSU mainline links directly against ~30 symbols that this non-GKI 4.19
 * kernel does not export (or does not have at all).  The GhostLock payload
 * passes kallsyms_lookup_name as the module parameter kln=<addr>; this layer
 * resolves each symbol once at module init and the patched KernelSU call
 * sites go through the pointers declared below.
 */
#ifndef __KSU_419_COMPAT_H
#define __KSU_419_COMPAT_H

#include <linux/types.h>
#include <linux/uidgid.h>
#include <linux/rwlock_types.h>
#include <asm/pgtable.h>

struct task_struct;
struct callback_head;
struct user_struct;
struct cred;
struct pid;
struct inode;
struct fsnotify_mark;
struct fsnotify_group;
struct super_block;
struct path;
struct proc_ns_operations;
struct pt_regs;
struct selinux_state;
struct mm_struct;
struct common_audit_data;
struct tracepoint;

extern unsigned long ksu419_kln;
unsigned long ksu419_kln_lookup(const char *name);
void ksu419_compat_init(void);

/* data symbols (addresses resolved via kallsyms_lookup_name) */
extern struct selinux_state *ksu419_selinux_state;
extern struct mm_struct *ksu419_init_mm;
extern const struct proc_ns_operations *ksu419_mntns_operations;
extern rwlock_t *ksu419_tasklist_lock;
extern struct tracepoint *ksu419_tracepoint_sys_enter;

/* function symbols */
extern int (*ksu419_task_work_add)(struct task_struct *, struct callback_head *, bool);
extern struct user_struct *(*ksu419_alloc_uid)(kuid_t);
extern void (*ksu419_free_uid)(struct user_struct *);
extern void (*ksu419_change_pid)(struct task_struct *, int, struct pid *);
extern struct task_struct *(*ksu419_find_task_by_vpid)(pid_t);
extern const struct cred *(*ksu419_get_task_cred)(struct task_struct *);
extern int (*ksu419_avc_has_perm)(struct selinux_state *, u32, u32, u16, u32, struct common_audit_data *);
extern int (*ksu419_kallsyms_lookup_size_offset)(unsigned long, unsigned long *, unsigned long *);
extern const char *(*ksu419_kallsyms_lookup)(unsigned long, unsigned long *, unsigned long *, char **, char *);
extern void (*ksu419_ext4_unregister_sysfs)(struct super_block *);
extern struct fsnotify_group *(*ksu419_fsnotify_alloc_group)(const void *);
extern void (*ksu419_fsnotify_destroy_group)(struct fsnotify_group *);
extern void (*ksu419_fsnotify_init_mark)(struct fsnotify_mark *, struct fsnotify_group *);
extern void (*ksu419_fsnotify_put_mark)(struct fsnotify_mark *);
extern void (*ksu419_fsnotify_destroy_mark)(struct fsnotify_mark *, struct fsnotify_group *);
extern int (*ksu419_fsnotify_add_mark)(struct fsnotify_mark *, void *, unsigned int, int);
extern void (*ksu419_set_fixmap)(int, phys_addr_t, pgprot_t);
extern void (*ksu419_seccomp_filter_release)(struct task_struct *);

/* helpers / wrappers */
long ksu419_call_syscall(const char *name, struct pt_regs *regs);
long ksu419_ns_get_path(struct path *path, struct task_struct *task, const struct proc_ns_operations *ns_ops);
long ksu419_strncpy_from_unsafe(char *dst, const void *unsafe_addr, long count);
void *ksu419_set_fixmap_offset(int idx, phys_addr_t phys);
int ksu419_path_mount(const char *dev_name, struct path *path, const char *type_page, unsigned long flags, void *data_page);
int ksu419_path_umount(struct path *path, int flags);

#endif /* __KSU_419_COMPAT_H */