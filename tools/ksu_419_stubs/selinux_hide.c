// SPDX-License-Identifier: GPL-2.0
/*
 * 4.19 stub for KernelSU feature/selinux_hide.c
 *
 * The real selinux_hide.c queries a backed-up policy snapshot via the
 * 5.x-only security_*_with_policy() API family and installs a setprocattr
 * LSM hook through KSU's hook framework. 4.19 lacks both APIs (policy is a
 * live singleton under selinux_state.ss), so SELinux-hide is disabled:
 * root still works; KSU may be detectable by policy-inspection tooling.
 * The exported lifecycle symbols are kept so the rest of KSU links.
 */
#include <linux/kernel.h>
#include "klog.h" // IWYU pragma: keep
#include "feature/selinux_hide.h"

void ksu_selinux_hide_init(void)
{
    pr_info("ksu: selinux_hide disabled on 4.19\n");
}

void ksu_selinux_hide_exit(void)
{
}

void ksu_selinux_hide_drop_backup_if_unused(void)
{
}

void ksu_selinux_hide_handle_second_stage(void)
{
}

void ksu_selinux_hide_handle_post_fs_data(void)
{
}
