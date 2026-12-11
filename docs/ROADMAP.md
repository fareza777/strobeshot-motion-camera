# StrobeShot Roadmap

## Near-term product hardening

- Device-matrix validation for Camera2 exposure and high-FPS capability fallbacks
- Instrumented Compose smoke tests for onboarding, settings, and result actions
- Additional encoder fallback for devices without flexible byte-buffer H.264 input
- Optional capture-resolution selector balanced against memory pressure
- Play Console production AdMob IDs and live billing verification

## Creative features

- Background replacement and exposure-fusion compositing presets
- Sequence export framing templates for vertical social video
- Per-frame inclusion and exclusion editing before final composite
- Highlight reel generator from multiple saved sequences
- Optional poster export templates

## Architecture exploration

- OpenCV background subtractor behind `MotionEngine`
- ML-assisted subject segmentation behind the same engine contract
- Native acceleration where supported
- Migration helper for future progression-save versions
