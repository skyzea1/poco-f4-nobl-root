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

`app/src/main/assets/munch-stamp` is the reliability-hardened `auto` orchestrator
build `df32dfb`, SHA-256
`93bf43322b27510205df5ade13f3205ed4593bf9a580654677fd12d0367efe73`.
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
- Phone installation: **not yet completed**. MIUI returned
  `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` for both `adb install`
  and device-local `pm install`. This usually requires approving installation or
  enabling the relevant USB-install security setting on the phone.
- Shizuku manager package is present, but its service was not running during the
  check. End-to-end app execution on the phone is therefore not yet verified.

## Next validation steps

1. Approve USB installation / enable the required Xiaomi developer setting, then
   install the debug APK.
2. Start Shizuku through wireless debugging or ADB and grant RootMyPoco permission.
3. Reboot the phone to a clean Enforcing boot.
4. Launch RootMyPoco, confirm the compatibility card is green, and press
   **Run one-tap root test**.
5. Confirm the app reports `Root session verified` and inspect the shown trace.
6. Reboot after testing.
