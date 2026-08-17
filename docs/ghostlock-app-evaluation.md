# Evaluation: YuKongA/ghostlock-app for POCO F4 (2026-08-16)

Question: can this maintained one-tap GhostLock app (23 profiles, Xiaomi/OPPO/OnePlus,
GKI 6.6/6.12) be adapted for munch (`4.19.157-perf-g1f9b135a6fcc`)?

## Verdict: NO — three independent structural blockers (each fatal alone)

1. **Overlay window is tighter than classic GhostLock.** `pselect_waiter_shift`
   valid range is only {-2, -1, 0} → waiter base must land at `stack_fds` word
   0, 1, or 2 (`fops.c` `pselect_put_global_word` refuses words <0 or ≥15).
   All supported kernels land at words 0–2. Munch's waiter lands at **word 15**
   (measured from shipped disasm; see PORTING-F4.md arithmetic).

2. **Waiter data-structure mismatch.** The write primitive forges augmented
   **rb-tree** links (5.x+ rtmutex rework) so `__rb_erase_augmented` performs the
   arbitrary write during the PI chain walk. 4.19 uses the old **plist-based**
   rtmutex waiter — the mechanism has no 4.19 counterpart. The overlay `words[]`
   table is hardcoded for the 6.6/6.12 waiter layout, not parameterized.

3. **W1 payload assumes modern `struct selinux_state`** (adjacent
   `bool enforcing`/`initialized` — byte-encoded write). 4.19 uses separate
   globals; the same write would not disable enforcing.

Additional corroboration from the app-layer audit:
- `target.h` pins GKI-era `KIMAGE_TEXT_BASE` (0xffffffc080000000) compile-time;
  4.19 msm links text at 0xffffff8008080000 — alias math wrong without forking
  the core, and offsets JSON cannot override the base (only per-field offsets).
- `ksud late-load` fetches GKI prebuilts only; no android12-4.19 module exists
  (we built our own kernelsu.ko for that — see `kernelsu/`).

## What WOULD have been needed (recorded for completeness)

App layer (portable): minSdk 35→31, NDK API 31 for both native artifacts,
`src/kernels/4.19.157-perf-g1f9b135a6fcc/offsets.h` entry (all 15 task_* fields
non-zero — zero falls back to 6.12 values), KMI fallback `android12-4.19` in
`write_root_script()`, target.h rebased to 4.19 VA layout.

Core layer (not portable): waiter-model rewrite (plist overlay + a plist-based
write primitive), W1 payload for 4.19 selinux globals, and a waiter word ≤2
layout — which munch's shipped kernel does not have.

## Conclusion

The one-tap GhostLock path is closed on this firmware by kernel geometry, not
by tooling or effort. Practical root for munch remains the fastboot-injection
chain + custom `kernelsu.ko` (built, in this repo). A "RootFinisher" app
automating the post-fastboot steps is the closest achievable UX.

Sources: full agent analyses of `src/core/{main,fops,util}.c`, `target.h`,
`src/kernels/offsets.h`, and the app project (2026-08-16 session).
