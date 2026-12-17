# NEXUS 3X architecture

## Current milestone: Android shell

The first milestone is a small Android application that can be built in GitHub Actions. It is deliberately not described as an emulator: no DS or 3DS core is linked yet.

## Planned modules

- **app**: Android screens, game library, document picker, settings, and device diagnostics.
- **core-api**: stable Kotlin interfaces for emulator lifecycle, game loading, input, audio, and rendering.
- **core-3ds**: adapter for a 3DS core, subject to license and ABI review.
- **core-ds**: adapter for a DS core, subject to license and ABI review.
- **native**: ABI-specific native binaries and JNI bridge code.

## ABI policy

The Android app currently declares two target native ABIs:

- `armeabi-v7a`: 32-bit ARM.
- `arm64-v8a`: 64-bit ARM.

This is a packaging/build target policy, not proof that an emulator core exists for either ABI. Every native dependency must provide a compatible binary for the ABI being shipped. A core available only as `arm64-v8a` must never be presented as supporting 32-bit devices.

Do not assume that an Android device supports a particular ABI from its Android version alone. At runtime, inspect supported ABIs. Package native libraries only for ABIs that the selected upstream core actually supports and that can be built and tested.

The 3DS core is the critical dependency. A 32-bit ARM build must not be advertised unless a compatible, legally distributable upstream implementation and successful device tests exist.

## Device constraints

The reported itel A06 target has 2 GB RAM and 32-bit Android. It is a very constrained target for 3DS emulation. Initial development should focus on a reliable app shell, diagnostics, and a tested DS path where feasible. 3DS performance must be measured on real hardware.

## Next engineering steps

1. Run the first GitHub Actions build and fix build errors.
2. Add device ABI and capability diagnostics.
3. Select candidate DS and 3DS cores after reviewing current licenses and native build requirements.
4. Integrate one core at a time behind the core API.
5. Add homebrew/test-content validation and performance profiling. Do not distribute commercial game files, firmware, or keys.
