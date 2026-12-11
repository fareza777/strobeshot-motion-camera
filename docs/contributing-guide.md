# Contributing Guide

## Setup

1. Install JDK 21 and Android SDK platform 36.
2. Clone the repository.
3. Run `./gradlew testDebugUnitTest assembleDebug`.

## Rules for contributions

- Keep the interface in English; localization can be added through resources later.
- Preserve light theme as the default product experience.
- Do not add faces, eyes, or character imagery to brand visuals.
- Keep camera capture and compositing on-device unless a privacy review explicitly approves a new network feature.
- Never commit production ad unit IDs belonging to another account, keystore files, passwords, or license-test credentials.
- Add or update unit tests for processing logic.
- Run `./gradlew testDebugUnitTest assembleDebug` before opening a pull request.

## Code style

Follow the existing Kotlin and Compose structure. Prefer small composables, immutable state flows, explicit bitmap ownership, and deterministic background behavior. Avoid random reward mechanics.
