# QA validation

## Maestro flows

Run on a booted Android emulator or device:

```bash
maestro test qa/maestro/smoke-navigation.yaml
maestro test qa/maestro/capture-save.yaml
```

`smoke-navigation.yaml` covers first-run onboarding, camera readiness, library, rewards, settings, and About navigation. `capture-save.yaml` covers the core end-to-end product path: onboarding skip, camera readiness, burst capture, composite completion, PNG save, and saved-state presentation.

`device-artifacts/emulator-composite.png` is a small emulator-produced composite retained as a lightweight regression reference. Emulator camera output is synthetic, so final exposure and device-specific Camera2 behavior still need physical-device validation before Play submission.
