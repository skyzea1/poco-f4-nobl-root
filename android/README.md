# RootMyPoco Android controller (MVP)

This directory contains the first Compose + Shizuku controller for the verified
munch native orchestrator. It is a research/debug app, not a public root release.

## What it does

- Displays model, Android version, and kernel release.
- Enables the run button only for `munch` with kernel
  `4.19.157-perf-g1f9b135a6fcc`.
- Checks whether Shizuku is running and requests its permission.
- Verifies the SHA-256 of the bundled native payload before staging it.
- Streams the payload to `/data/local/tmp/rootmypoco-munch-0.1` through Shizuku
  and checks the on-device SHA-256.
- Runs one command: `rootmypoco-munch-0.1 auto`, feeding a fixed diagnostic command
  list and reading the native trace/root output.
- Reports root only when output contains `NATIVE_RC=0`, `ROOT_APP_OK`, and
  `Uid:\t0\t0\t0\t0`.
- Shows prominent warnings: possible panic/reboot, temporary root, corrupted gid,
  and reboot after use.

## Bundled payload

`app/src/main/assets/munch-stamp` is the clean-gid hardened `auto` orchestrator
build `2a934e5`, SHA-256
`6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377`.
Do not replace it with another device's payload.

## Remote build

The workflow `.github/workflows/build-munch-app.yml` builds on GitHub Actions with
JDK 17, Android SDK 35, and Gradle 8.9. It uploads `munch-controller-debug` as a
workflow artifact. No local Gradle/Android build is required or used.

## Current validation status

- Source and APK build: **verified** in Actions run `51418404124` (success).
- Previous MVP APK SHA-256: `7414b97cf679b444f670024c36d2942464eab204e1a34c65c4dc1ee5599d7585`.
  The APK is rebuilt automatically after bundling the hardened payload.
- Hardened-payload APK rebuilt in Actions run `51420869153` (success), SHA-256:
  `e67374c406560be3fcc94ba18b2b6d741da4e1b438069c9be92aa8e0d9d14a02`.
- Immediate-release hardened payload APK rebuilt in Actions run `51437351499`
  (success), SHA-256:
  `aed3b872c3eba1cb95fbfb09582ec578faa59d5ac5fb0a8dcd436a083050b38e`.
- Attempt to install this rebuilt APK over the earlier one while the phone was on
  the lock screen returned `INSTALL_FAILED_USER_RESTRICTED: Install canceled by
  user`. The installed app therefore remains the previous hardened-payload build
  until the update is approved/unlocked and installed.
- After unlocking, update installation returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE`
  because separate GitHub-hosted debug builds used different debug signing keys.
  The old app was uninstalled, the new APK installed cleanly, and Shizuku permission
  was granted again.
- First app-driven run of the immediate-release `28d31d7` payload on boot
  `45fe0c23-…`: stage 1 reached `post-trigger uid=2000`, recorded `after-write`, then
  the phone rebooted before `auto-stage1-ok`. End-to-end app success remains
  unverified. Shizuku was automatically restarted after reboot.
- Phone installation: **verified**. After the user approved installation, the
  hardened-payload APK installed successfully (`versionName=0.1.0`, arm64-v8a).
- UI on phone: **verified by screenshot and UI hierarchy**. It displayed
  `Supported exact build`, the exact kernel, Shizuku running, and after tapping
  **Grant Shizuku** changed to `Running — permission granted`; the run button enabled.
- First app-driven run: tapped **Run one-tap root test** on clean boot
  `35a65619-…`. Native trace reached `auto-preflight-ok`, stage 1
  `w-stack-votes=2784/2802 n=2802`, `stamp-ret=-99`, `pre-trigger`, then the kernel
  panicked and rebooted. The app's result UI could not be observed because the phone
  rebooted. End-to-end app success is **not yet verified**.
- After that reboot, `shizuku_server` was no longer running. Shizuku must be
  restarted/paird again before another app-driven trial.
- Shizuku was restarted successfully over USB ADB using the command shown by its
  manager:
  `PKG=$(pm path moe.shizuku.privileged.api | sed "s/package://"); LIB=${PKG%/base.apk}/lib/arm64/libshizuku.so; "$LIB"`.
  The server reported `shizuku_starter exit with 0`, and the app was granted
  "Allow all the time" permission.
- Second app-driven run on clean boot `aec697b0-…` reached `auto-stage1-ok`
  (SELinux became Permissive), then stage 2 sampled `n=3964`, stamped with
  `stamp-ret=-99`, and panicked before stage 2 `post-trigger`. Phone rebooted to
  `8f5e839a-…`. End-to-end app success remains unverified; trigger reliability is
  still the blocker.

## Next validation steps

1. Approve USB installation / enable the required Xiaomi developer setting, then
   install the debug APK.
2. Start Shizuku through wireless debugging or ADB and grant RootMyPoco permission.
3. Reboot the phone to a clean Enforcing boot.
4. Launch RootMyPoco, confirm the compatibility card is green, and press
   **Run one-tap root test**.
5. Confirm the app reports `Root session verified` and inspect the shown trace.
6. Reboot after testing.

## GitHub releases

First published prerelease:
[`app-v0.1.0-alpha.1`](https://github.com/skyzea1/poco-f4-nobl-root/releases/tag/app-v0.1.0-alpha.1).
The attached versioned package is
`RootMyPoco-controller-app-v0.1.0-alpha.1.apk` (SHA-256
`f7d8d2970f5f7f027c115b6155b9217699825d8d37db3c03c477e3395a4868e2`).
It is an experimental debug-signed prerelease; native end-to-end reliability is
still under investigation.

Clean-gid prerelease:
[`app-v0.2.0-alpha.1`](https://github.com/skyzea1/poco-f4-nobl-root/releases/tag/app-v0.2.0-alpha.1),
versionCode 2, attached package
`RootMyPoco-controller-app-v0.2.0-alpha.1.apk` (SHA-256
`3b7829624b490ac914e336f0aafb4c6d346c418e967056372467655694d0806b`).
It bundles verified clean-gid payload `2a934e5`; it is still marked prerelease
because repeated app-driven end-to-end trials and persistent release signing remain open.

Pushing a tag matching `app-v*` runs the app workflow and publishes the built APK
as a GitHub prerelease using the versioned filename
`RootMyPoco-controller-<tag>.apk`. Example:

```powershell
git tag -a app-v0.1.0-alpha.1 -m "RootMyPoco controller alpha 1"
git push origin app-v0.1.0-alpha.1
```

Before tagging, update `versionCode` and `versionName` in `app/build.gradle.kts` and
the changelog. Current debug CI builds use runner-generated debug keys, so
same-signature upgrades are not yet guaranteed; clean uninstall/reinstall may be
required. A persistent release-signing key stored in Actions secrets is still a
roadmap item.
