# StrobeShot Privacy Policy

**Effective date:** December 11, 2026  
**Developer:** F7 Developer  
**Application:** StrobeShot: Motion Camera (`com.f7developer.strobeshot`)

## Summary

StrobeShot is designed as an on-device camera application. It does not require an account, does not operate a developer-controlled cloud backend, and does not upload camera frames or finished creations to F7 Developer servers.

## Camera and media processing

StrobeShot requests camera access because its core function is capturing motion sequences. Camera frames are analyzed in memory on the device to create stroboscopic composites. Raw burst frames are temporary working data and are discarded when the capture session is reset or the application lifecycle releases them.

Finished images and exports are stored in application-private storage. When supported by the device, completed PNG, GIF, or MP4 files may also be mirrored to the Android MediaStore in a StrobeShot media folder so the user can access them from gallery applications. Files are shared externally only when the user explicitly uses the Android share sheet.

## Local application data

The application stores the following information locally on the device:

- Camera preferences such as timer, frame count, shutter, ISO, flash, grid, focus, and white-balance state
- Interface preferences such as theme, haptics, tactile sounds, and onboarding completion
- Progression data such as credits, achievements, streaks, capture/export/share counts, offline-reward timestamps, and Remove Ads ownership state
- A local index of saved creations and exported file names

This data does not include names, contacts, precise location, account identifiers, or cloud-synced user profiles. Clearing app data or uninstalling the application may delete locally stored creations and progression.

## Google Play Billing

Remove Ads is an optional non-consumable purchase processed by Google Play Billing. Google provides the application with purchase ownership state so the feature can be enabled and restored. Payment card details and Google account credentials are handled by Google and are never exposed to the application.

## Advertising

Debug builds use Google AdMob test units. Production advertising is enabled only after production AdMob units are configured. If advertising is enabled in a production build, Google AdMob may process device identifiers, advertising identifiers, approximate location derived from IP address, and ad interaction data according to Google's own privacy policy. Buying Remove Ads disables banner and interstitial advertising. Rewarded advertising remains explicitly opt-in because it is user-initiated for a reward.

Users can review Google's privacy information at: <https://policies.google.com/privacy>

## In-app review and sharing

The application may launch Google's in-app review flow or the Android system share sheet. Content is transmitted only after the user chooses a destination application or submits a review through Google's interface.

## Network use

Core capture and compositing work offline. Network access is used only for optional Google services such as ads, billing validation, review flows, and opening external links chosen by the user.

## Data retention and deletion

Because progression and creations are stored locally, the user controls retention through Android application storage management. Uninstalling the application generally removes app-private files. Files copied into shared media storage or shared with other applications may remain under the user's control in those locations.

## Children's privacy

StrobeShot is a general-audience camera utility and is not directed at collecting personal information from children. It does not operate child account systems or social features.

## Changes

Material privacy changes will be documented in this file and in application release notes before or when the corresponding version is published.

## Contact

Privacy questions can be raised through the public issue tracker:

<https://github.com/fareza777/strobeshot-motion-camera/issues>
