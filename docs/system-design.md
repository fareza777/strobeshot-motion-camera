# StrobeShot System Design

## Capture sequence

```mermaid
sequenceDiagram
    participant UI as Compose Camera HUD
    participant VM as StrobeShotViewModel
    participant FA as FrameAnalyzer
    participant EN as MotionEngine
    participant APP as AppViewModel
    participant DB as PersistentSaveRepository

    UI->>VM: onCaptureToggle()
    VM->>FA: reset clock / enable streaming
    FA-->>VM: rotated Bitmap frames through bounded channel
    VM->>VM: enforce timer and exact frame count
    VM->>EN: process(frames, EngineConfig)
    EN-->>VM: composite Bitmap
    VM-->>UI: CapturePhase.Done + raw flipbook
    VM->>APP: onSequenceCompleted(manualControls)
    APP->>DB: recordCapture()
    DB-->>APP: updated progression / achievements
```

## Export sequence

```mermaid
sequenceDiagram
    participant UI as Result Screen
    participant APP as AppViewModel
    participant CR as CreationRepository
    participant EX as GIF/MP4 Encoder
    participant AD as AdsController

    UI->>APP: saveComposite(bitmap)
    APP->>CR: write PNG + atomic index
    CR-->>UI: creation available in library
    UI->>APP: exportGif/exportMp4(frames)
    APP->>EX: encode sequence
    APP->>CR: publish export + register file
    APP->>AD: maybeShowInterstitial at natural completion interval
```

## Offline reward model

Offline rewards are deterministic. `PersistentSaveRepository` records a wall-clock timestamp when the process moves to the background and calculates elapsed minutes on the next foreground transition. Accrual is capped at 180 minutes, with a small minimum threshold to avoid noisy rewards. An optional rewarded ad can double the pending amount only after Google reports the reward as earned.

## Reliability choices

- Bounded frame channels prevent unbounded memory growth.
- Conversion permits limit concurrent YUV worker tasks.
- Save files are written atomically through temporary-file replacement.
- UI actions that export or save disable competing completion actions while busy.
- Release ads are disabled when live unit IDs are absent, preventing accidental use of test units in production.
