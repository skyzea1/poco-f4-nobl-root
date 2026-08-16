// SPDX-License-Identifier: GPL-2.0
/*
 * 4.19 stub for KernelSU selinux/rules.c
 *
 * The real rules.c implements live sepolicy command application and backup/
 * restore on top of `struct selinux_policy` (5.18+ policy abstraction). 4.19
 * exposes the policydb/sidtab directly under selinux_state.ss and has no
 * runtime policy duplication API, so those features are stubbed here:
 *   - handle_sepolicy()          -> -EOPNOTSUPP (module `sepolicy.rule`
 *                                    commands won't apply on 4.19)
 *   - apply_kernelsu_rules()     -> no-op (KSU's own allow rules for the
 *                                    su domain are instead provided by the
 *                                    sucompat path + permissive boot)
 *   - backup_sepolicy            -> stays NULL (see selinux_hide stub)
 * Su grants, module mounting, manager detection and sucompat all work.
 */
#include <linux/kernel.h>
#include <linux/errno.h>
#include <linux/uaccess.h>
#include <linux/version.h>
#include "klog.h" // IWYU pragma: keep

struct selinux_policy *backup_sepolicy;

int handle_sepolicy(void __user *user_data, u64 data_len)
{
    pr_info("ksu: sepolicy commands unsupported on 4.19\n");
    return -EOPNOTSUPP;
}

void apply_kernelsu_rules(void)
{
    pr_debug("ksu: apply_kernelsu_rules: no-op on 4.19\n");
}
