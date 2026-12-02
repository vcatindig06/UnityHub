# UnityHub Open-source Notices

<small>Initial direct-dependency inventory · 1 December 2026</small>

UnityHub includes and/or links against open-source libraries. Each component remains governed by its own license. The first-party UnityHub source license in the repository root does not replace third-party licenses.

## First-party project code

- UnityHub application source and documentation: Apache-2.0; see the root LICENSE and NOTICE.
- UnityHub name, logo, wordmark, icon, and brand materials: reserved by the project maintainers; no trademark license is granted by Apache-2.0.

## Direct runtime dependency inventory

This list reflects the libraries declared by the Android module's Gradle version catalog. It is an initial direct-dependency register, not a complete resolved/transitive dependency report.

| Component | License identifier | Notice |
|---|---|---|
| AndroidX Core / Core SplashScreen | Apache-2.0 | AndroidX components |
| AndroidX Activity Compose | Apache-2.0 | AndroidX components |
| AndroidX Lifecycle | Apache-2.0 | AndroidX components |
| AndroidX Navigation Compose | Apache-2.0 | AndroidX components |
| AndroidX Room | Apache-2.0 | AndroidX components |
| AndroidX WorkManager | Apache-2.0 | AndroidX components |
| Jetpack Compose UI and Material 3 | Apache-2.0 | AndroidX components |
| Kotlin and Kotlin serialization | Apache-2.0 | Kotlin project |
| Ktor client | Apache-2.0 | Ktor project |
| Coil Compose | Apache-2.0 | Coil project |
| Firebase Android SDK / Cloud Messaging | Apache-2.0 | Firebase Android SDK |
| Supabase Kotlin client (supabase-kt) | MIT | Copyright notice and MIT permission terms must be retained |
| JUnit (test dependency) | EPL-1.0 / GPL-2.0 with Classpath Exception | Consult the license files shipped with the exact resolved version |

## Important verification requirement

The Android dependency graph can include transitive modules that are not visible in the version catalog. Before each public release, generate a license report from the resolved Gradle runtime and test configurations, compare it with this file, and include every required attribution and license text in the distributed notices. Do not treat this hand-maintained direct-dependency list as a substitute for that release report.

The authoritative license for each dependency is the license file included in the exact version resolved by Gradle. If a dependency changes license, the resolved dependency's license takes precedence over this summary. Where a dependency bundles additional third-party notices, those notices must also be retained.

## Upstream project locations

- AndroidX: https://github.com/androidx/androidx
- Kotlin: https://github.com/JetBrains/kotlin
- Ktor: https://github.com/ktorio/ktor
- Coil: https://github.com/coil-kt/coil
- Firebase Android SDK: https://github.com/firebase/firebase-android-sdk
- Supabase Kotlin: https://github.com/supabase/supabase-kt
- JUnit: https://github.com/junit-team/junit4
