# Awesome Android UI adoption in UnityHub

**Status:** Selected Compose library integrated on a feature branch; CI and device validation required  
**Catalogue:** https://github.com/wasabeef/awesome-android-ui  
**UnityHub UI:** Kotlin, Jetpack Compose, Material 3

## What the source repository is

`wasabeef/awesome-android-ui` is a curated catalogue of separate Android UI/UX projects. It is not an Android Gradle library and does not provide one artifact that can be added to UnityHub. Each listed project has its own API, release cadence, compatibility requirements, and licence.

UnityHub therefore adopts individual entries only after reviewing their actual upstream repositories. The catalogue's own licence does not replace the licence of any selected entry.

## Selected integration: Flinger 2.1.1

- **Upstream:** https://github.com/iamjosephmj/flinger
- **Catalogue entry:** Jetpack Compose section of awesome-android-ui
- **Artifact:** `com.github.iamjosephmj:flinger:2.1.1`
- **License:** MIT; attribution and full permission notice are recorded in [OPEN_SOURCE_NOTICES.md](OPEN_SOURCE_NOTICES.md)
- **Purpose:** configurable fling physics for Jetpack Compose lazy lists.
- **Integration:** pinned in the Gradle version catalog; JitPack is restricted to the Flinger group; a single shared `unityHubSmoothFlingBehavior()` wrapper uses the upstream `AccessibilityFlingPresets.systemAware()` API.

### Screens using the shared behavior

The new behavior is applied to primary, vertically scrolling browse lists in:

- Home dashboard
- Community overview
- My Church
- My Availability
- Events
- Service assignment overview
- Service planning
- Rehearsals
- Notifications
- Shared files
- Song library
- Setlist library

The wrapper keeps the app's scroll physics consistent and uses the library's system-aware preset rather than playful/bouncy presets.

### Deliberate exclusions

The following are intentionally left on their existing platform-default behavior:

- Chat message lists, where reverse layout, auto-scroll, and reply gestures need separate validation.
- Song charts and Live Stage, where lyric auto-scroll and manual chart navigation must remain predictable.
- Setlist editing/reordering and song editors, where precision gestures matter.
- Short settings/profile-detail lists and modal picker lists, where custom fling physics adds little value.

## Why other catalogue entries were not added

- **Landscapist:** a maintained Compose image-loading option, but UnityHub already uses Coil Compose. Adding a second image-loading layer would duplicate functionality and create a migration/maintenance cost without a demonstrated benefit.
- **ComposeCookBook / SSComposeCookBook:** sample and showcase repositories rather than drop-in runtime dependencies. They remain useful design references, not dependencies.
- **Legacy View-based widgets:** many entries target the Android View system. UnityHub is Compose-first; mixing View widgets in would require interop and would not improve the current app automatically.
- **Older or overlapping navigation/animation libraries:** not added where Jetpack Navigation Compose and Material 3 already provide the required platform behavior.

No branding, colors, typography, navigation structure, or Material 3 components are replaced by Flinger.

## Compatibility and verification

UnityHub currently uses Kotlin 2.4.21, Compose BOM 2026.09.00, compileSdk 37, and minSdk 26. Flinger's upstream README documents Kotlin 2.0+ and Compose BOM 2025-era support, and its library module targets minSdk 21. This is a reasonable compatibility match, but the exact artifact resolution and binary compatibility must be proven by UnityHub's Android CI.

Before treating the integration as complete, verify:

- [ ] Gradle resolves the pinned Flinger 2.1.1 artifact from the scoped JitPack repository.
- [ ] Android unit tests and the debug APK build pass.
- [ ] Emulator tests confirm primary list rendering and pull-to-refresh still work.
- [ ] Physical-device checks compare scroll distance, stopping, edge behavior, and nested-scroll interactions on low-end and 60/90/120 Hz devices.
- [ ] TalkBack, large font scale, and Android animation-scale settings are tested.
- [ ] Chat, lyric auto-scroll, Live Stage, and reorder gestures remain unchanged.

If the dependency cannot resolve reliably or device testing shows worse behavior than native scrolling, remove Flinger and keep the native Compose default. No stable release is authorized by this integration.
