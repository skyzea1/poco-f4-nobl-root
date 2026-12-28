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
