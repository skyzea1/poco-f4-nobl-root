#!/usr/bin/env python3
"""4.19 compat patches for KernelSU mainline sources (applied by tools/ksu_build.sh).

KernelSU mainline targets 5.10+ kernels; these guards let it compile against the
munch-s-oss 4.19.157 tree. Idempotent: re-running does nothing when already patched.
"""
import sys
from pathlib import Path

KSU = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.home() / 'KernelSU' / 'kernel'


def patch(rel, old, new, label):
    p = KSU / rel
    t = p.read_text()
    if new in t:
        print('already patched:', label)
        return
    if old not in t:
        print('WARNING: pattern not found for', label, 'in', rel)
        return
    p.write_text(t.replace(old, new, 1))
    print('patched:', label)


FW = 'infra/file_wrapper.c'

# 1) iopoll (added in 5.1) - guard the wrapper function and its assignment
patch(FW,
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 1, 0)\nstatic int ksu_wrapper_iopoll(struct kiocb *kiocb, struct io_comp_batch *icb, unsigned int v)',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 1, 0) /* 4.19 compat: no f_op->iopoll */\n#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 1, 0)\nstatic int ksu_wrapper_iopoll(struct kiocb *kiocb, struct io_comp_batch *icb, unsigned int v)',
      'file_wrapper iopoll open guard')

patch(FW,
      '    return orig->f_op->iopoll(kiocb, spin);\n}\n#endif\n',
      '    return orig->f_op->iopoll(kiocb, spin);\n}\n#endif\n#endif /* >= 5.1 */\n',
      'file_wrapper iopoll close guard')

# 2) remap_file_range / REMAP_FILE_DEDUP (added in 4.20)
patch(FW,
      'static loff_t ksu_wrapper_remap_file_range(struct file *file_in, loff_t pos_in, struct file *file_out, loff_t pos_out,',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(4, 20, 0) /* 4.19 compat: no remap_file_range */\nstatic loff_t ksu_wrapper_remap_file_range(struct file *file_in, loff_t pos_in, struct file *file_out, loff_t pos_out,',
      'file_wrapper remap open guard')

patch(FW,
      '        return orig->f_op->remap_file_range(orig, pos_in, file_out, pos_out, len, remap_flags);\n    }\n}\n',
      '        return orig->f_op->remap_file_range(orig, pos_in, file_out, pos_out, len, remap_flags);\n    }\n}\n#endif /* >= 4.20 */\n',
      'file_wrapper remap close guard')

patch(FW,
      '    p->ops.iopoll = fp->f_op->iopoll ? ksu_wrapper_iopoll : NULL;',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 1, 0)\n    p->ops.iopoll = fp->f_op->iopoll ? ksu_wrapper_iopoll : NULL;\n#endif',
      'file_wrapper iopoll assignment')

patch(FW,
      '    p->ops.remap_file_range = fp->f_op->remap_file_range ? ksu_wrapper_remap_file_range : NULL;',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(4, 20, 0)\n    p->ops.remap_file_range = fp->f_op->remap_file_range ? ksu_wrapper_remap_file_range : NULL;\n#endif',
      'file_wrapper remap assignment')

# 3) security_inode_init_security_anon (added in 5.0)
patch(FW,
      '    error = security_inode_init_security_anon(inode, &qname, context_inode);\n    if (error) {\n        iput(inode);\n        return ERR_PTR(error);\n    }\n',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 0, 0)\n    error = security_inode_init_security_anon(inode, &qname, context_inode);\n    if (error) {\n        iput(inode);\n        return ERR_PTR(error);\n    }\n#else\n    (void)qname; (void)context_inode; (void)error; /* 4.19: no security_inode_init_security_anon */\n#endif\n',
      'file_wrapper security_inode_init_security_anon guard')

# 4) pkg_observer.c: 4.19 fsnotify_ops.handle_event variant (file_name is unsigned char*)
PO = 'manager/pkg_observer.c'

OLD_FN = ('static int ksu_handle_inode_event(struct fsnotify_mark *mark, u32 mask, struct inode *inode, struct inode *dir,\n'
          '                                  const struct qstr *file_name, u32 cookie)\n'
          '{\n'
          '    if (!file_name)\n'
          '        return 0;\n'
          '    if (mask & FS_ISDIR)\n'
          '        return 0;\n'
          '    if (file_name->len == 13 && !memcmp(file_name->name, "packages.list", 13)) {\n'
          '        pr_info("packages.list detected: %d\\n", mask);\n'
          '        ksu_defer_track_throne();\n'
          '    }\n'
          '    return 0;\n'
          '}\n')

NEW_FN = ('#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 9, 0)\n'
          + OLD_FN +
          '#else\n'
          '/* 4.19 fsnotify_ops.handle_event: file_name is unsigned char*, no dir arg */\n'
          'static int ksu_handle_inode_event(struct fsnotify_group *group, struct inode *inode, u32 mask, const void *data,\n'
          '                                  int data_type, const unsigned char *file_name, u32 cookie,\n'
          '                                  struct fsnotify_iter_info *iter_info)\n'
          '{\n'
          '    if (!file_name)\n'
          '        return 0;\n'
          '    if (mask & FS_ISDIR)\n'
          '        return 0;\n'
          '    if (strlen((const char *)file_name) == 13 && !memcmp(file_name, "packages.list", 13)) {\n'
          '        pr_info("packages.list detected: %d", mask);\n'
          '        ksu_defer_track_throne();\n'
          '    }\n'
          '    return 0;\n'
          '}\n'
          '#endif\n')

patch(PO, OLD_FN, NEW_FN, 'pkg_observer handle_event variant')

patch(PO,
      '    .handle_inode_event = ksu_handle_inode_event,',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 9, 0)\n    .handle_inode_event = ksu_handle_inode_event,\n#else\n    .handle_event = ksu_handle_inode_event,\n#endif',
      'pkg_observer ops assignment')

# 5) app_profile.c: seccomp.filter_count (added in 5.9)
AP = 'policy/app_profile.c'

patch(AP,
      '    current->seccomp.filter = NULL;\n    atomic_set(&current->seccomp.filter_count, 0);',
      '    current->seccomp.filter = NULL;\n#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 9, 0)\n    atomic_set(&current->seccomp.filter_count, 0);\n#endif',
      'app_profile filter_count guard')
# 6) selinux/inode.c: 4.19 objsec.h has no selinux_inode() inline
patch('selinux/inode.c',
      '    return selinux_inode(inode);',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 0, 0)\n    return selinux_inode(inode);\n#else\n    return inode->i_security; /* 4.19: no selinux_inode() inline */\n#endif',
      'selinux_inode inline')


# ============================================================================
# 7) 4.19 late-load symbol compat (munch stock kernel does not export ~30
#    symbols KernelSU mainline links against).  Resolve them at runtime via
#    kln= and route the call sites through tools/ksu_419_stubs/ksu_419_compat.c
# ============================================================================

def patch_all(rel, old, new, label):
    p = KSU / rel
    t = p.read_text()
    if new in t:
        print('already patched:', label)
        return
    if old not in t:
        print('WARNING: pattern not found for', label, 'in', rel)
        return
    p.write_text(t.replace(old, new))
    print('patched:', label)


def patch_line(rel, needle, replacement, label):
    """Replace the whole line containing needle; keep indent and trailing backslash."""
    p = KSU / rel
    lines = p.read_text().split('\n')
    hit = None
    for i, l in enumerate(lines):
        if needle in l:
            hit = i
            break
    if hit is None:
        print('WARNING: line not found for', label, 'in', rel)
        return
    if replacement is None:
        del lines[hit]
    else:
        line = lines[hit]
        indent = line[:len(line) - len(line.lstrip())]
        cont = line.rstrip().endswith('\\')
        lines[hit] = indent + replacement + (' \\' if cont else '')
    p.write_text('\n'.join(lines))
    print('patched:', label)


def add_include(rel, label):
    """Insert #include "ksu_419_compat.h" after the first #include line."""
    p = KSU / rel
    t = p.read_text()
    if 'ksu_419_compat.h' in t:
        print('already patched:', label)
        return
    lines = t.split('\n')
    for i, l in enumerate(lines):
        if l.startswith('#include'):
            lines.insert(i + 1, '#include "ksu_419_compat.h"')
            break
    p.write_text('\n'.join(lines))
    print('patched:', label)


# --- include/util.h: avc_has_perm + ksyscall (__arm64_sys_* not exported) ---
add_include('include/util.h', 'util.h compat include')
patch('include/util.h',
      '#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 6, 0)\n#define ksu_avc_has_perm_compat(...) avc_has_perm(__VA_ARGS__)\n#else\n#define ksu_avc_has_perm_compat(...) avc_has_perm(&selinux_state, __VA_ARGS__)\n#endif\n',
      '#define ksu_avc_has_perm_compat(...) ksu419_avc_has_perm(ksu419_selinux_state, __VA_ARGS__)\n',
      'util.h avc compat')
patch_line('include/util.h', 'extern long KSU_SYS_PREFIX(name)(const struct pt_regs *);', None,
           'util.h ksyscall extern drop')
patch_line('include/util.h', '(long)KSU_SYS_PREFIX(name)(&__ksu_regs);',
           'ksu419_call_syscall("__arm64_sys_" #name, &__ksu_regs);', 'util.h ksyscall call')

# --- core/init.c: resolve compat symbols before ksu_init_symbol_resolver ---
add_include('core/init.c', 'core/init.c compat include')
patch('core/init.c',
      'int __init kernelsu_init(void)\n{\n    int ret;\n\n    pr_info("welcome to KernelSU version "',
      'int __init kernelsu_init(void)\n{\n    int ret;\n\n    ksu419_compat_init();\n\n    pr_info("welcome to KernelSU version "',
      'core/init.c compat init call')

# --- infra/symbol_resolver.c: kallsyms_lookup_name / kallsyms_lookup ---
add_include('infra/symbol_resolver.c', 'symbol_resolver compat include')
patch('infra/symbol_resolver.c',
      '    addr = kallsyms_lookup_name(symbol_name);\n    // check if it is kernel symbol\n    kallsyms_lookup(addr, NULL, NULL, &module_name, buf);',
      '    addr = ksu419_kln_lookup(symbol_name);\n    // check if it is kernel symbol\n    if (addr && ksu419_kallsyms_lookup)\n        ksu419_kallsyms_lookup(addr, NULL, NULL, &module_name, buf);',
      'symbol_resolver kln')

# --- hook/syscall_hook_manager.c: __tracepoint_sys_enter ---
add_include('hook/syscall_hook_manager.c', 'syscall_hook_manager compat include')
patch('hook/syscall_hook_manager.c',
      '    ret = register_trace_prio_sys_enter(ksu_sys_enter_handler, NULL, INT_MIN);',
      '    ret = tracepoint_probe_register_prio(ksu419_tracepoint_sys_enter, (void *)ksu_sys_enter_handler, NULL, INT_MIN);',
      'syscall_hook_manager register tracepoint')
patch('hook/syscall_hook_manager.c',
      '        unregister_trace_sys_enter(ksu_sys_enter_handler, NULL);',
      '        tracepoint_probe_unregister(ksu419_tracepoint_sys_enter, (void *)ksu_sys_enter_handler, NULL);',
      'syscall_hook_manager unregister tracepoint')

# --- hook/tp_marker.c: tasklist_lock, get_task_cred, find_task_by_vpid ---
add_include('hook/tp_marker.c', 'tp_marker compat include')
patch_all('hook/tp_marker.c', 'read_lock(&tasklist_lock);', 'read_lock(ksu419_tasklist_lock);', 'tp_marker read_lock')
patch_all('hook/tp_marker.c', 'read_unlock(&tasklist_lock);', 'read_unlock(ksu419_tasklist_lock);', 'tp_marker read_unlock')
patch('hook/tp_marker.c', 'const struct cred *cred = get_task_cred(t);', 'const struct cred *cred = ksu419_get_task_cred(t);', 'tp_marker get_task_cred')
patch_all('hook/tp_marker.c', 'task = find_task_by_vpid(pid);', 'task = ksu419_find_task_by_vpid(pid);', 'tp_marker find_task_by_vpid')

# --- supercall/dispatch.c: tasklist_lock, change_pid ---
add_include('supercall/dispatch.c', 'dispatch compat include')
patch('supercall/dispatch.c', 'write_lock_irq(&tasklist_lock);', 'write_lock_irq(ksu419_tasklist_lock);', 'dispatch write_lock tasklist')
patch('supercall/dispatch.c', 'write_unlock_irq(&tasklist_lock);', 'write_unlock_irq(ksu419_tasklist_lock);', 'dispatch write_unlock tasklist')
patch('supercall/dispatch.c', '        change_pid(p, PIDTYPE_PGID, init_group);', '        ksu419_change_pid(p, PIDTYPE_PGID, init_group);', 'dispatch change_pid')

# --- manager/pkg_observer.c: fsnotify_*, task_work_add ---
add_include('manager/pkg_observer.c', 'pkg_observer compat include')
patch('manager/pkg_observer.c', '    fsnotify_init_mark(m, g);', '    ksu419_fsnotify_init_mark(m, g);', 'pkg_observer init_mark')
patch('manager/pkg_observer.c', '    if (fsnotify_add_inode_mark(m, inode, 0)) {',
      '    if (ksu419_fsnotify_add_mark(m, &inode->i_fsnotify_marks, FSNOTIFY_OBJ_TYPE_INODE, 0)) {',
      'pkg_observer add_inode_mark')
patch('manager/pkg_observer.c', '        fsnotify_put_mark(m);', '        ksu419_fsnotify_put_mark(m);', 'pkg_observer put_mark m')
patch('manager/pkg_observer.c', '        fsnotify_destroy_mark(wd->mark, g);', '        ksu419_fsnotify_destroy_mark(wd->mark, g);', 'pkg_observer destroy_mark')
patch('manager/pkg_observer.c', '        fsnotify_put_mark(wd->mark);', '        ksu419_fsnotify_put_mark(wd->mark);', 'pkg_observer put_mark wd')
patch('manager/pkg_observer.c', '    g = fsnotify_alloc_group(&ksu_ops);', '    g = ksu419_fsnotify_alloc_group(&ksu_ops);', 'pkg_observer alloc_group')
patch('manager/pkg_observer.c', '    fsnotify_destroy_group(g);', '    ksu419_fsnotify_destroy_group(g);', 'pkg_observer destroy_group')
patch('manager/pkg_observer.c', 'if (!task_work_add(current, cb, TWA_RESUME))', 'if (!ksu419_task_work_add(current, cb, TWA_RESUME))', 'pkg_observer task_work_add')

# --- policy/allowlist.c, supercall/supercall.c: task_work_add ---
add_include('policy/allowlist.c', 'allowlist compat include')
patch('policy/allowlist.c', '    if (task_work_add(tsk, cb, TWA_RESUME)) {', '    if (ksu419_task_work_add(tsk, cb, TWA_RESUME)) {', 'allowlist task_work_add')
add_include('supercall/supercall.c', 'supercall compat include')
patch('supercall/supercall.c', '        if (task_work_add(current, &tw->cb, TWA_RESUME)) {', '        if (ksu419_task_work_add(current, &tw->cb, TWA_RESUME)) {', 'supercall task_work_add')

# --- policy/app_profile.c: alloc_uid, free_uid, seccomp_filter_release ---
add_include('policy/app_profile.c', 'app_profile compat include')
patch('policy/app_profile.c', '    new_user = alloc_uid(cred->uid);', '    new_user = ksu419_alloc_uid(cred->uid);', 'app_profile alloc_uid')
patch('policy/app_profile.c', '    free_uid(cred->user);', '    ksu419_free_uid(cred->user);', 'app_profile free_uid')
patch('policy/app_profile.c', '    seccomp_filter_release(fake);', '    ksu419_seccomp_filter_release(fake);', 'app_profile seccomp_filter_release')
patch('policy/app_profile.c', '    ret = kallsyms_lookup_size_offset(seccomp_filter_release_sym, &size, NULL);',
      '    ret = ksu419_kallsyms_lookup_size_offset(seccomp_filter_release_sym, &size, NULL);', 'app_profile lookup_size_offset')

# --- hook/lsm_hook.c: kallsyms_lookup_size_offset ---
add_include('hook/lsm_hook.c', 'lsm_hook compat include')
patch('hook/lsm_hook.c', 'if (!kallsyms_lookup_size_offset(scalls_addr, &sym_size, NULL)) {',
      'if (!ksu419_kallsyms_lookup_size_offset(scalls_addr, &sym_size, NULL)) {', 'lsm_hook lookup_size scalls')
patch('hook/lsm_hook.c', 'if (!kallsyms_lookup_size_offset(heads_addr, &heads_size, NULL)) {',
      'if (!ksu419_kallsyms_lookup_size_offset(heads_addr, &heads_size, NULL)) {', 'lsm_hook lookup_size heads')

# --- runtime/boot_event.c: ext4_unregister_sysfs ---
add_include('runtime/boot_event.c', 'boot_event compat include')
patch('runtime/boot_event.c', '    ext4_unregister_sysfs(path.dentry->d_inode->i_sb);',
      '    ksu419_ext4_unregister_sysfs(path.dentry->d_inode->i_sb);', 'boot_event ext4_unregister_sysfs')

# --- infra/su_mount_ns.c: ns_get_path, mntns_operations, path_mount ---
add_include('infra/su_mount_ns.c', 'su_mount_ns compat include')
patch('infra/su_mount_ns.c', '    long ret = ns_get_path(&ns_path, pid1_task, &mntns_operations);',
      '    long ret = ksu419_ns_get_path(&ns_path, pid1_task, ksu419_mntns_operations);', 'su_mount_ns ns_get_path')
patch('infra/su_mount_ns.c', '    int pm_ret = path_mount(NULL, &root_path, NULL, MS_PRIVATE | MS_REC, NULL);',
      '    int pm_ret = ksu419_path_mount(NULL, &root_path, NULL, MS_PRIVATE | MS_REC, NULL);', 'su_mount_ns path_mount')

# --- feature/kernel_umount.c: path_umount ---
add_include('feature/kernel_umount.c', 'kernel_umount compat include')
patch('feature/kernel_umount.c', '    int err = path_umount(path, flags);', '    int err = ksu419_path_umount(path, flags);', 'kernel_umount path_umount')

# --- hook/arm64/patch_memory.c: 4.19 has no pmd_leaf()/pud_leaf(); pmd_bad()/pud_bad() mean block mapping (leaf) ---
patch('hook/arm64/patch_memory.c',
      '    pud = pud_offset(p4d, addr);\n    if (pud_none(*pud) || pud_bad(*pud))\n        goto fail;\n#if defined(pud_leaf)\n    if (pud_leaf(*pud)) {\n        return __pud_to_phys(*pud) + ((addr & ~PUD_MASK));\n    }\n#endif\n\n    pmd = pmd_offset(pud, addr);\n#if defined(pmd_leaf)\n    if (pmd_leaf(*pmd)) {\n        return __pmd_to_phys(*pmd) + ((addr & ~PMD_MASK));\n    }\n#endif\n\n    if (pmd_none(*pmd) || pmd_bad(*pmd))\n        goto fail;\n\n    pte = pte_offset_kernel(pmd, addr);',
      '    pud = pud_offset(p4d, addr);\n#if defined(pud_leaf)\n    if (pud_none(*pud) || pud_bad(*pud))\n        goto fail;\n    if (pud_leaf(*pud)) {\n        return __pud_to_phys(*pud) + ((addr & ~PUD_MASK));\n    }\n#else\n    /* 4.19 arm64: no pud_leaf(); pud_bad() is true for a block mapping */\n    if (pud_none(*pud))\n        goto fail;\n    if (pud_bad(*pud)) {\n        return __pud_to_phys(*pud) + ((addr & ~PUD_MASK));\n    }\n#endif\n\n    pmd = pmd_offset(pud, addr);\n#if defined(pmd_leaf)\n    if (pmd_leaf(*pmd)) {\n        return __pmd_to_phys(*pmd) + ((addr & ~PMD_MASK));\n    }\n    if (pmd_none(*pmd) || pmd_bad(*pmd))\n        goto fail;\n#else\n    /* 4.19 arm64: no pmd_leaf(); pmd_bad() is true for a block mapping */\n    if (pmd_none(*pmd))\n        goto fail;\n    if (pmd_bad(*pmd)) {\n        return __pmd_to_phys(*pmd) + ((addr & ~PMD_MASK));\n    }\n#endif\n\n    pte = pte_offset_kernel(pmd, addr);',
      'patch_memory phys_from_virt 4.19 block mappings')

# --- hook/arm64/patch_memory.c: init_mm, __set_fixmap ---
add_include('hook/arm64/patch_memory.c', 'patch_memory compat include')
patch('hook/arm64/patch_memory.c', '    struct mm_struct *mm = &init_mm;', '    struct mm_struct *mm = ksu419_init_mm;', 'patch_memory init_mm')
patch('hook/arm64/patch_memory.c', '    void *map = set_fixmap_offset(FIX_TEXT_POKE0, phy);',
      '    void *map = ksu419_set_fixmap_offset(FIX_TEXT_POKE0, phy);', 'patch_memory set_fixmap_offset')
patch('hook/arm64/patch_memory.c', '    clear_fixmap(FIX_TEXT_POKE0);',
      '    ksu419_clear_fixmap(FIX_TEXT_POKE0);', 'patch_memory clear_fixmap')

# --- strncpy_from_user_nofault callers (Kbuild maps it to ksu419_strncpy_from_unsafe) ---
add_include('feature/sucompat.c', 'sucompat compat include')
add_include('runtime/ksud_integration.c', 'ksud_integration compat include')
add_include('sulog/event.c', 'sulog event compat include')

# --- core/init.c: keep SELinux permissive in late-load (4.19 has no ksu sepolicy) ---
patch('core/init.c',
      '        if (!getenforce()) {\n            pr_info("Permissive SELinux, enforcing\\n");\n            setenforce(true);\n        }',
      '        if (!getenforce()) {\n            pr_info("ksu419: SELinux is permissive; keeping it (no ksu sepolicy on 4.19)\\n");\n        }',
      'core/init.c keep permissive on 4.19')
# --- selinux/selinux.c: selinux_state ---
add_include('selinux/selinux.c', 'selinux compat include')
patch('selinux/selinux.c', '    selinux_state.enforcing = enforce;', '    ksu419_selinux_state->enforcing = enforce;', 'selinux setenforce')
patch('selinux/selinux.c', '    if (selinux_state.disabled) {', '    if (ksu419_selinux_state->disabled) {', 'selinux disabled')
patch('selinux/selinux.c', '    return selinux_state.enforcing;', '    return ksu419_selinux_state->enforcing;', 'selinux getenforce')

# --- 4.19 has no CONFIG_KPROBES: supercall fd install via dispatcher __NR_reboot hook ---
# ksud installs its [ksu_driver] fd with reboot(KSU_INSTALL_MAGIC1, KSU_INSTALL_MAGIC2, 0, &fd).
# KernelSU mainline catches that with a kprobe on __arm64_sys_reboot; the munch 4.19 kernel is
# built without CONFIG_KPROBES (register_kprobe() returns -ENOSYS), so route __NR_reboot through
# the existing syscall-hook dispatcher instead.  The sys_enter tracepoint handler must redirect
# reboot for unmarked tasks as well: ksud runs as uid 0 in u:r:kernel:s0 because 4.19 has no
# u:r:ksu:s0 domain, so ksu_task_marked() is false for it.
patch('hook/syscall_hook_manager.c',
      '    if (!ksu_task_marked(current))\n        return;',
      '    /* 4.19: __NR_reboot is redirected for unmarked tasks too (ksud supercall fd install) */\n'
      '    if (!ksu_task_marked(current) && id != __NR_reboot)\n        return;',
      'hook_manager reboot redirect for unmarked tasks')

REBOOT_HOOK = '''#include "hook/syscall_hook.h" /* 4.19: dispatcher hook fallback (no kprobes) */

/* 4.19 (CONFIG_KPROBES=n): dispatcher-based replacement for the reboot kprobe.
 * ksu_sys_enter_handler() redirects __NR_reboot to the dispatcher for every
 * task; only the KSU_INSTALL_MAGIC1/2 pair schedules the task_work that
 * installs the [ksu_driver] anon-inode fd and writes it to arg4. */
static long __nocfi ksu_hook_reboot(int orig_nr, const struct pt_regs *regs)
{
    int magic1 = (int)PT_REGS_SYSCALL_PARM1(regs);
    int magic2 = (int)PT_REGS_PARM2(regs);

    if (magic1 == KSU_INSTALL_MAGIC1 && magic2 == KSU_INSTALL_MAGIC2) {
        struct ksu_install_fd_tw *tw;
        unsigned long arg4 = (unsigned long)PT_REGS_SYSCALL_PARM4(regs);

        tw = kzalloc(sizeof(*tw), GFP_ATOMIC);
        if (!tw)
            return -ENOMEM;

        tw->outp = (int __user *)arg4;
        tw->cb.func = ksu_install_fd_tw_func;

        if (ksu419_task_work_add(current, &tw->cb, TWA_RESUME)) {
            kfree(tw);
            pr_warn("install fd add task_work failed\\n");
        }
        return -EINVAL;
    }

    return ksu_syscall_table[orig_nr](regs);
}

void __init ksu_supercalls_init(void)
{
    int rc;

    ksu_supercall_dump_commands();

    rc = register_kprobe(&reboot_kp);
    if (rc) {
        pr_err("reboot kprobe failed: %d\\n", rc);
        rc = ksu_register_syscall_hook(__NR_reboot, ksu_hook_reboot);
        if (rc)
            pr_err("reboot syscall hook fallback failed: %d\\n", rc);
        else
            pr_info("reboot syscall hook registered (no kprobes fallback)\\n");
    } else {
        pr_info("reboot kprobe registered successfully\\n");
    }
}'''

patch('supercall/supercall.c',
      'void __init ksu_supercalls_init(void)\n{\n    int rc;\n\n    ksu_supercall_dump_commands();\n\n    rc = register_kprobe(&reboot_kp);\n    if (rc) {\n        pr_err("reboot kprobe failed: %d\\n", rc);\n    } else {\n        pr_info("reboot kprobe registered successfully\\n");\n    }\n}',
      REBOOT_HOOK,
      'supercall reboot dispatcher hook fallback')

patch('supercall/supercall.c',
      '    unregister_kprobe(&reboot_kp);\n    ksu_supercall_cleanup_state();',
      '    unregister_kprobe(&reboot_kp);\n    ksu_unregister_syscall_hook(__NR_reboot);\n    ksu_supercall_cleanup_state();',
      'supercall reboot dispatcher hook unregister')
# --- 4.19: seccomp runs before the sys_enter tracepoint and has no action_cache ---
# Android's app seccomp filter blocks reboot(2).  On 4.19 arm64 secure_computing() runs
# BEFORE trace_sys_enter() (arch/arm64/kernel/ptrace.c syscall_trace_enter), so a filtered
# task calling reboot(KSU_INSTALL_MAGIC1, KSU_INSTALL_MAGIC2, 0, &fd) is killed with SIGSYS
# before the dispatcher can redirect it.  KernelSU's workaround on newer kernels is
# ksu_seccomp_allow_cache(), which sets bits in filter->cache.allow_native - a field that
# only exists in newer struct seccomp_filter layouts; on 4.19 that write would land in the
# prev/prog pointers.  Make it a no-op and instead install the manager's driver fd without
# O_CLOEXEC so its libksud children inherit [ksu_driver].
patch('infra/seccomp_cache.c',
      'void ksu_seccomp_allow_cache(struct seccomp_filter *filter, int nr)\n{\n    if (!filter) {\n        return;\n    }\n\n    if (nr >= 0 && nr < SECCOMP_ARCH_NATIVE_NR) {\n        set_bit(nr, filter->cache.allow_native);\n    }\n\n#ifdef SECCOMP_ARCH_COMPAT\n    if (nr >= 0 && nr < SECCOMP_ARCH_COMPAT_NR) {\n        set_bit(nr, filter->cache.allow_compat);\n    }\n#endif\n}',
      'void ksu_seccomp_allow_cache(struct seccomp_filter *filter, int nr)\n{\n    /* 4.19: no action_cache in struct seccomp_filter; do not touch the filter. */\n    (void)filter;\n    (void)nr;\n}',
      'seccomp allow_cache no-op on 4.19')

patch('supercall/supercall.c',
      'int ksu_install_fd(void)\n{\n    return ksu_install_fd_with_permissions(O_CLOEXEC, 0);\n}',
      'int ksu_install_fd(void)\n{\n    return ksu_install_fd_with_permissions(O_CLOEXEC, 0);\n}\n\n/* 4.19: manager fd that survives exec, for libksud children that cannot use reboot magic */\nint ksu_install_fd_inherit(void)\n{\n    return ksu_install_fd_with_permissions(0, 0);\n}',
      'supercall ksu_install_fd_inherit')

patch('supercall/supercall.h',
      'int ksu_install_fd(void);',
      'int ksu_install_fd(void);\nint ksu_install_fd_inherit(void); /* 4.19: manager fd inherited by children */',
      'supercall.h declare ksu_install_fd_inherit')

patch('hook/setuid_hook.c',
      '        ksu_mark_task(current, true);\n        ksu_install_fd();\n        return 0;',
      '        ksu_mark_task(current, true);\n        /* 4.19: inherited by libksud children (seccomp blocks their reboot magic) */\n        ksu_install_fd_inherit();\n        return 0;',
      'setuid_hook manager fd inherited')
# --- 4.19: manager helper processes (libksud/sh) need the driver fd at exec ---
# Android's process spawn does not pass inherited fds to children, and the children's
# reboot(KSU_INSTALL_MAGIC*) fallback is blocked by seccomp before the sys_enter
# tracepoint on 4.19.  The manager task (and its fork children) are marked, so their
# execve goes through the dispatcher execve hook: install a non-CLOEXEC [ksu_driver]
# fd there, after the child's fd cleanup and before the new image starts.
patch('hook/syscall_event_bridge.c',
      '#include "hook/syscall_event_bridge.h"',
      '#include "hook/syscall_event_bridge.h"\n#include "manager/manager_identity.h" /* 4.19: is_manager() */\n#include "supercall/supercall.h" /* 4.19: ksu_install_fd_inherit() */',
      'syscall_event_bridge includes for manager fd')

patch('hook/syscall_event_bridge.c',
      '    struct ksu_sulog_pending_event *pending_root_execve = NULL;\n    long ret;\n\n    if (static_branch_unlikely(&ksud_execve_key)) {',
      '    struct ksu_sulog_pending_event *pending_root_execve = NULL;\n    long ret;\n\n'
      "    /* 4.19: manager helpers (libksud/sh) cannot inherit the driver fd (Android's\n"
      "     * process spawn closes fds) and cannot re-install it via reboot(KSU_INSTALL_MAGIC*)\n"
      "     * (seccomp runs before the sys_enter tracepoint on 4.19).  Install a non-CLOEXEC\n"
      "     * [ksu_driver] fd into the execing manager task so the new image has it. */\n"
      '    if (is_manager())\n        ksu_install_fd_inherit();\n\n'
      '    if (static_branch_unlikely(&ksud_execve_key)) {',
      'syscall_event_bridge manager exec fd install')




