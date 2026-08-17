# GhostLock (munch) — exploit sources & safety

> ⚠️ **Safety — RAM-only, no brick; leak-only gates; temp-root.**
> This directory contains the **future** GhostLock kernel exploit prototype for POCO F4 (munch, `4.19.157-perf-g1f9b135a6fcc`, VA39). **Do not run any binary from this directory until `docs/STAGED-ADB-TEST-KIT.md` S0-S2 have passed on your exact `ro.build.fingerprint`.**
>
> - **RAM-only — panic = reboot, not brick.** The locked bootloader rejects unsigned partition writes. A bad kernel write **cannot brick** the device; the worst case is a kernel panic → reboot to the Samsung/POCO boot logo. 4.19 munch has **no KDP/DEFEX/RKP** (arrived on 5.10+), so a false-positive oracle base can corrupt memory and **panic minutes later** — even during an innocent download before the exploit starts (`references/on-device-exploit-failure-run6.md` run #4). **Back up data**, expect panics while iterating, **reboot cleanly between runs**, stop and reassess rather than pushing through repeated panics.
> - **Temp-root (when integrated with KernelSU):** root is lost on **cold boot** (full `reboot`), survives **soft reboot** (`setprop ctl.restart zygote` / KernelSU soft-reboot); modules persist in `/data/adb/modules` and reactivate after re-rooting + soft reboot.
> - **Leak-only pattern (mandatory, every port).** Ship a `KS_LEAK_ONLY=1` diagnostic mode that stops **after the KernelSnitch `mm_struct` leak** and **before any oracle/page prep or kernel write**.
>   - Child `prepare_pipe_buffer_page_child()` must `write(pipe_result_write_fd, &base, sizeof(base))` **before** `_exit()` — otherwise the parent reads EOF and `pr_error` exits 255 (harness bug that misreported 24/24 successful leaks as failure; `references/on-device-exploit-failure-run6.md` Lesson A, fix `9f6cd76`).
>   - `run_exploit` (src/main.c) must after `prepare_pipe_buffer_page()` check `is_direct_ptr(base) && APP_IS_PLAUSIBLE_MM_BASE(base)`, print `leak-only validated base=…`, `kill`/`wait` the pipe child, and `return 0` **before** `prepare_good_kernel_page` (success marker is `exploit completed` + `leak-only validated`, NOT `done=1 root=1`).
>   - App must **skip the KernelSU stage** in leak-only and end in a dedicated terminal phase (`InstallPhase.LeakOnlyPassed` — update every exhaustive `when` over the phase: card icon/title/subtitle + `installPhaseDetail`/`installProgress`/`stepState`).
> - **RAM-bound the leak (mandatory).** `is_direct_ptr()` is `value < 0xffffffffffffffff`, so a 38–39 GiB false positive (hash collision, 3/24 on x1s) **passes**. Define per-target `#define APP_MAX_DIRECT_RAM_OFFSET 0x200000000ULL /* 8 GiB LPDDR5 bank */` and `#define APP_IS_PLAUSIBLE_MM_BASE(base) ((base) >= DIRECT_MAP_BASE && (base)-DIRECT_MAP_BASE < APP_MAX_DIRECT_RAM_OFFSET)` (common.h keeps guarded fallback `#define APP_IS_PLAUSIBLE_MM_BASE(v) is_direct_ptr(v)` so other targets still compile; target.h override wins via `offset.h → TARGET_HEADER` include order). Reject implausible bases in **BOTH** `prepare_pipe_buffer_page_child()` (pipe.c) and `prepare_kernel_page()` (util.c, after `base = leaked & ~(ORDER3_SIZE-1)`), print `plausible=yes/no`, write no base on implausible (supervisor retries 24 attempts). See `references/on-device-exploit-failure-run6.md` Lesson B.
> - **Stale-tag trap (CI).** `release.yml` creates tag `v<versionName>` **before** building, only if missing. A failed run leaves a stale tag (`v0.2.7`) that poisons every re-run (same error even after code fix). Diagnose: `gh api repos/<owner>/<repo>/git/ref/tags/vX.Y.Z --jq .object.sha` vs `git rev-parse HEAD`; fix: `gh api -X DELETE repos/<owner>/<repo>/git/refs/tags/vX.Y.Z` (404 on re-read = gone). Delete locally too.
> - **Future APK signing (avoid "package conflicts with an existing package").** Each ephemeral runner generates a fresh debug keystore → every APK has a different signature → Android refuses updates. For stable releases: create **one** PKCS12 keystore (Python `cryptography` `pkcs12.serialize_key_and_certificates` — **store password == key password**, otherwise `Given final block not properly padded` at `packageRelease`), store as `RELEASE_KEYSTORE_B64`/`RELEASE_KEYSTORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD` secrets, add `signingConfigs.create("release")` + `buildTypes.release { signingConfig; isMinifyEnabled=false }`, build `assembleRelease` (`app/build/outputs/apk/release/*.apk`, NOT debug). `assembleRelease` runs `lintVitalRelease` — `ExtraTranslation` in any `values-*/strings.xml` fails release while debug passes (`rg -n 'name="X"' values-*/strings.xml`). Verify shipped APK cert via `scripts/apk_v2_cert.py` (v2 Signing Block pair `0x7109871a`, magic `APK Sig Block 42` — padding reuses magic so scan LE bytes `1a 87 09 71`). First hop after switching keys needs **one uninstall**, then updates are direct. Back up the keystore externally.
> - **SLIDE placeholders.** `ghostlock/src/targets/munch/target.h:133-138` `SLIDE_NFULNL_LOGGER_OFF 0x31a3e70` etc are **T878U placeholders** — not munch values. Do not use for a real run; derive real anchors via `firmware/kernel.Image` kallsyms + `llvm-objdump` in Codespace per `docs/SLIDE-DERIVATION-PLAN.md` (≤10 workers, cloud-only). `tools/munch_port/offset.h:159-163` has `#warning "SLIDE_* anchors TODO"` for this reason. `docs/STAGED-ADB-TEST-KIT.md:S1` is leak-only and validates the derived slide on-device.
> - **No phone test in this patch — docs only.** All binaries must be built in Codespace (`PROJECT=munch API=31 NDK r29`), not locally, and tested via `docs/STAGED-ADB-TEST-KIT.md` staged order (`dry → slide → ks-probe → full`).

## Build (Codespace, no phone needed)

```sh
# from repo root, in Codespace
make -C ghostlock PROJECT=munch API=31 clean
make -C ghostlock PROJECT=munch API=31 preload   # ghostlock/build/munch/bin/preload.so
# staged PIEs (future): munch-dry / munch-slide / munch-ks-probe / munch-full
# see docs/STAGED-ADB-TEST-KIT.md §1 for baked BUILD_FINGERPRINT build
```

## Source map

- `src/targets/munch/target.h` — munch offsets (derived from `firmware/kernel.Image` 135k kallsyms + `tools/offsets_probe` probe). SLIDE anchors are **placeholders** until `target_extract.py` lands.
- `tools/munch_port/offset.h` — canonical offset header (shipped config), includes `BUILD_FINGERPRINT` default `"unknown"` (must be injected at compile time via `-DBUILD_FINGERPRINT="..."`).
- `ghostlock/src/common.h` — `APP_IS_PLAUSIBLE_MM_BASE` fallback + `KMALLOC_*`/`PIPE_*` defs.
- `ghostlock/src/pipe.c:prepare_pipe_buffer_page_child()` / `ghostlock/src/util.c:prepare_kernel_page()` — leak-only + RAM-bound gates live here.
- `ghostlock/src/main.c:run_exploit` — leak-only early `return 0` before oracle prep.
- `scripts/apk_v2_cert.py` — verify release APK v2 cert vs keystore.

## References

- `docs/PORTING-F4.md` — feasibility arithmetic (`waiter_word=15`, `res_out` vehicle, `#warning` SLIDE TODO) and staged results log.
- `docs/STAGED-ADB-TEST-KIT.md` — staged `adb` kit spec (S0 dry no-write, S1 slide leak-only, S2 ks-probe read-only, S3 full last).
- `docs/SLIDE-DERIVATION-PLAN.md` — cloud-only KASLR anchor derivation (≤10 workers).
- Skill `android-locked-bootloader-root` → `references/on-device-exploit-failure-run6.md` — leak-only run 6 lessons (harness bug + RAM-bound).
