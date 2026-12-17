# NEXUS 3X

NEXUS 3X is a planned Android emulator frontend focused on Nintendo 3DS, with Nintendo DS support as a secondary goal.

## Project goals

- Android application with a clear, accessible game library and settings.
- Nintendo 3DS is the primary platform; Nintendo DS is secondary.
- Separate 32-bit and 64-bit compatibility targets only where the selected emulation cores and their native dependencies support them.
- Cloud builds through GitHub Actions so contributors can build APKs without Android Studio installed locally.
- Honest device compatibility reporting: a successful APK build does not guarantee that a device can run demanding 3DS games.

## Important hardware limitation

The itel A06 (2 GB RAM, 32-bit Android, as reported for the target device) is an extremely constrained target. Full-speed Nintendo 3DS emulation on this device cannot be promised. The project must detect ABI and hardware capabilities and explain limitations instead of claiming universal compatibility.

## Planned architecture

1. Android app shell: library, settings, permissions, file picker, and diagnostics.
2. Core integration layer: isolated adapters for legally compatible open-source emulation cores.
3. Native build layer: ABI-specific native libraries, with unsupported ABIs excluded rather than silently bundled.
4. Test and release layer: automated Android builds and device/game compatibility tests.

## Current implementation

The Android app shell currently includes:

- Device diagnostics for Android version, supported ABIs, and memory.
- Multi-file selection through Android's document picker.
- A local game list that is saved between app launches when persistent file access is granted.
- Extension-based labels for common 3DS formats (`.3ds`, `.cia`, `.cxi`, `.3dsx`) and DS (`.nds`).
- Filters for all entries, 3DS, DS, and unknown formats.
- A confirmed clear-library action that removes saved entries and app-held read permissions without deleting original game files.

**Important:** file types are inferred from filenames only. The app does not validate game contents, decrypt files, or launch games.

## Development status

The Android foundation and GitHub Actions workflow are present. The workflow is configured to run unit tests, build a debug APK, and upload it as an artifact. A successful build or test run must be confirmed in the Actions tab; repository code alone does not prove that CI passed.

No working Nintendo 3DS or Nintendo DS emulation core is integrated yet, so this is not a playable emulator APK.

## Build

Open the repository's **Actions** tab, select **Android build**, and run **Run workflow** on the `main` branch. After a successful run, open that run and download the `nexus-3x-debug-apk` artifact. If the workflow fails, inspect its logs before treating the APK as buildable.

## Legal and licensing

Before integrating any third-party emulation core, review its current license, notices, source obligations, and compatibility with this project's distribution model. Do not include copyrighted game ROMs, firmware, keys, or proprietary assets.

## Build

The Android project and CI workflow will be added in subsequent commits. A successful CI build will be reported only after the workflow has actually run successfully.
