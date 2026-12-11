# Technical Decisions

## Classical on-device motion extraction

The current engine uses deterministic chromatic frame differencing rather than a neural segmentation model. This keeps the core pipeline offline, explainable, fast on mid-range hardware, and free of model-download or cloud-privacy requirements. The `MotionEngine` contract leaves room for future OpenCV or ML Kit implementations.

## CameraX plus Camera2 interop

CameraX provides stable lifecycle-aware preview and analysis integration. Camera2 interop is used only where product control requires it: exposure time, sensitivity, AE mode, FPS range hints, focus behavior, AWB lock, flash, and stabilization requests.

## JPEG/PNG stills and sequence video

The primary artifact is a high-quality PNG composite. GIF is optimized for compatibility and flipbook sharing; MP4 is encoded through platform `MediaCodec` for modern messaging and social destinations. Export remains user-initiated and local.

## SharedPreferences plus versioned JSON

Small scalar preferences use SharedPreferences. Progression uses a versioned JSON document because it contains structured sets, counters, timestamps, and forward-migration requirements. This separation keeps simple settings cheap while giving rewards and achievements a durable migration path.

## Release-safe monetization default

Google test ads must never ship in a production artifact. Because production AdMob IDs are account-specific and cannot be invented, release builds disable ads while production constants are blank. This is safer than embedding test IDs or guessing real IDs. Filling the centralized config activates the complete ad flow without code-path changes.

## Abstract optical identity

The launcher icon and interface use aperture blades, layered frames, and cyan/amber light trajectories. The design intentionally avoids faces, eyes, and character imagery while remaining specific to stroboscopic photography rather than a generic camera glyph.
