<p align="center">
  <img src=".github/assets/App_Banner.png" alt="StrobeShot feature graphic" width="100%" />
</p>

<h1 align="center">StrobeShot: Motion Camera</h1>

<p align="center">
  <strong>A production-grade stroboscopic camera for Android, built with Kotlin, CameraX, Camera2 interop, and Jetpack Compose.</strong>
</p>

<p align="center">
  <img alt="Build" src="https://img.shields.io/badge/build-Gradle%20KTS-02303A?style=for-the-badge&logo=gradle&logoColor=white" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img alt="Platform" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img alt="License" src="https://img.shields.io/badge/license-MIT-2EA44F?style=for-the-badge" />
</p>

## Overview

StrobeShot transforms rapid movement into a single layered chronophotographic image. It captures a controlled burst, aligns frames to reduce handheld jitter, isolates motion-only pixels, and composites the trajectory into a sharp stroboscopic sequence. Users can inspect the burst as a flipbook, tune the composite, save a PNG, or export animated GIF and MP4 sequences.

The product layer follows the F7 Developer standard: English interface, light-first theme with dark/system options, dual startup identity, onboarding, settings, achievements, deterministic daily/offline rewards, native sharing, in-app review, privacy policy access, ads with a non-consumable Remove Ads purchase, and a versioned local save format.

## Key features

- Timed burst capture with configurable duration and exact frame count
- Manual shutter speed, ISO, brightness gain, focus lock, AWB lock, flash, zoom, front/back camera, and composition grid
- CameraX live preview with Camera2 hardware controls and high-FPS sensor mode where supported
- Motion-only compositing with chromaticity-aware frame differencing, morphology cleanup, and image stabilization
- Composite tuning with motion sensitivity and uniform/fade-in/fade-out blending styles
- Raw-frame flipbook inspection
- Local creation library with atomic JSON indexing and MediaStore mirroring
- PNG save/share plus GIF and MP4 flipbook export
- Daily rewards, offline rewards, achievements, and lifetime progression stored locally
- Light, dark, and system themes; light is the default F7 experience
- Google AdMob integration isolated behind one centralized configuration object
- Non-consumable Remove Ads purchase (`$4.99`) with restore support
- In-app review, native share sheet, privacy policy, onboarding replay, haptics, and restrained interface sounds

## Privacy posture

StrobeShot has no account system and no cloud backend. Camera frames are processed in memory on the device. Finished creations remain in application storage unless the user explicitly saves, shares, or exports them. Optional Google advertising, billing, and review components are documented in [PRIVACY_POLICY.md](PRIVACY_POLICY.md).

## Architecture

```text
com.f7developer.strobeshot
├── capture          CameraX analyzer, YUV conversion, high-speed frame acquisition
├── engine           MotionEngine contract and fast difference implementation
├── processing       Stabilization, frame differencing, morphology, compositing
├── export           GIF and MP4 sequence encoders
├── data             Preferences, versioned progression save, creation library
├── monetization     Ads, billing, review/share/system actions, central config
├── ui               Compose screens, camera HUD, theme, brand components
└── viewmodel        Capture orchestration and application-level product state
```

The processing engine is intentionally replaceable through `MotionEngine`. The current implementation favors deterministic on-device classical computer vision over opaque cloud inference, making behavior predictable, private, and offline-capable.

## Build

Requirements:

- Android Studio or command-line Android SDK
- JDK 21
- Android SDK platform 36 and build tools

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease bundleRelease
```

Debug output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release outputs:

```text
app/build/outputs/apk/release/app-release.apk
app/build/outputs/bundle/release/app-release.aab
```

## Release signing

Release signing is configured through a local `keystore.properties` file that is never committed. Copy `keystore.properties.example` to `keystore.properties`, fill in your upload-key values, and use an absolute or project-relative keystore path.

## Monetization setup

AdMob test IDs are used automatically in debug builds. Release builds read live IDs from Gradle properties or environment variables; if those values are blank, ads are safely disabled instead of shipping Google test ads to production. Before Play submission:

1. Configure `STROBESHOT_ADMOB_APP_ID`, `STROBESHOT_ADMOB_BANNER_ID`, `STROBESHOT_ADMOB_INTERSTITIAL_ID`, and `STROBESHOT_ADMOB_REWARDED_ID` in your local Gradle properties or CI secrets.
2. Rebuild `bundleRelease`; the build fails fast if ad units are configured without the AdMob application ID.
3. Create the non-consumable product `remove_ads` in Play Console at the intended regional price.
4. Verify restore behavior with a license tester account.

## Google Play metadata

ASO-ready store copy, release notes, the 512 px app icon, and the 1024×500 feature graphic are in [`assets/playstore/`](assets/playstore/). The Blender source and rendered icon masters are preserved in [`assets/rendered/`](assets/rendered/).

## Attribution

StrobeShot is a substantial product evolution of the MIT-licensed [MotionShot](https://github.com/AhmadHassan-BTed/MotionShot) project by Ahmad Hassan and contributors. The original license notice is retained in [LICENSE](LICENSE). StrobeShot adds a distinct visual identity and a complete product layer including onboarding, library management, creative exports, progression, settings, monetization, privacy controls, and Play Store preparation.

## License

MIT — see [LICENSE](LICENSE).
