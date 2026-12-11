# StrobeShot Architecture

StrobeShot uses a pragmatic MVVM architecture with explicit boundaries between capture, processing, persistence, monetization, and presentation. The design keeps the camera path deterministic and offline-capable while allowing the product layer to evolve independently.

## Module structure

```text
capture
  FrameAnalyzer              CameraX analyzer with throttling and asynchronous YUV conversion
  RawFrameSnapshot           Immutable plane snapshot for safe worker-thread conversion

engine
  MotionEngine               Processing contract
  FastDifferenceMotionEngine Current classical computer-vision implementation
  EngineConfig               Sensitivity, fade, edge, and brightness parameters

processing
  CanvasCompositor           Frame sequencing and Porter-Duff composite assembly
  FrameDifferencer           Chromaticity-aware motion mask generation
  ImageStabilizer            Translation alignment for handheld jitter
  MorphologyOps              Binary-mask noise cleanup

export
  GifSequenceEncoder         Animated GIF flipbook writer
  Mp4SequenceEncoder         MediaCodec/MediaMuxer MP4 writer

data
  PreferencesRepository      Small user and camera preferences
  PersistentSaveRepository   Versioned atomic progression save
  CreationRepository         Local library index, files, MediaStore mirroring, deletion

monetization
  MonetizationConfig         Central test/production ad and product configuration
  AdsController              Banner/interstitial/rewarded lifecycle
  BillingManager             Remove Ads purchase, acknowledgement, restore
  SystemActions              Review, share, privacy, and external actions

ui / viewmodel
  StrobeShotViewModel        Capture loop, bitmap ownership, reprocessing
  AppViewModel               Progression, library, settings, monetization orchestration
  Compose screens            Camera, result, library, rewards, settings, about, onboarding, splash
```

## State ownership

`StrobeShotViewModel` owns temporary capture bitmaps and is responsible for recycling them. `AppViewModel` owns durable product state and exposes immutable flows to the UI. File writes use write-then-replace behavior so an interruption does not corrupt the primary save or creation index.

## Processing pipeline

1. CameraX delivers YUV analysis frames.
2. `FrameAnalyzer` snapshots planes and converts them asynchronously without applying color gain; output gain is applied once during compositing.
3. The capture loop accepts frames at a calculated interval until the exact target count is reached.
4. `ImageStabilizer` estimates small translation drift against a base frame.
5. `FrameDifferencer` separates moving pixels from background using normalized chromaticity and luminance distance.
6. `MorphologyOps` removes isolated noise and closes small mask gaps.
7. `CanvasCompositor` layers motion regions according to the selected fade mode.
8. The user may tune sensitivity/effect and reprocess the retained burst without recapturing.

## Monetization boundaries

Ads and billing never participate in the capture pipeline. Debug builds use Google test ad units automatically. Release builds only activate ads when production IDs are filled; otherwise advertising is disabled safely. Remove Ads state is persisted locally after Google Play ownership validation.
