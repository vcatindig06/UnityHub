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
| Flinger Compose fling physics 2.1.1 | MIT | Copyright and permission notice reproduced below |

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


## Flinger 2.1.1

Upstream: https://github.com/iamjosephmj/flinger
Selected from: https://github.com/wasabeef/awesome-android-ui (Jetpack Compose section)

MIT License

Copyright (c) 2021 Joseph James

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
