# 2. Development setup

## Required tools

Use Android Studio stable with the Android SDK and Java 17. The repository includes a Gradle Wrapper; use it instead of relying on a globally installed Gradle version.

The project pins its Android Gradle Plugin, Kotlin, Gradle, Compose BOM, Supabase Kotlin SDK, and Ktor versions. The exact values in `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties`, and the Gradle build files are authoritative.

## Clone and open

```bash
git clone https://github.com/vcatindig06/UnityHub.git
cd UnityHub
git checkout <working-branch>
```

Open the repository root in Android Studio and allow Gradle sync to complete. Do not create a second nested project or move the Gradle root.

## Local configuration

Copy the example file as a starting point where applicable, then create or update the root `local.properties`. Preserve the `sdk.dir` line written by Android Studio and provide:

```properties
SUPABASE_URL=https://jbcxqeuvzdwkaetaipln.supabase.co
SUPABASE_PUBLISHABLE_KEY=YOUR_UNITYHUB_PUBLISHABLE_KEY
```

Use the project's **publishable** key only. Never use a service-role key, secret API key, signing key, or keystore in the Android app or repository.

The local properties file is machine-specific and must remain untracked. See `.gitignore` and `local.properties.example`.

## Supabase redirect URLs

In Supabase Dashboard → Authentication → URL Configuration → Redirect URLs, configure:

- `unityhub://auth` for authentication callbacks.
- `unityhub://auth?mode=recovery` for password recovery callbacks.

These values must match the app's intent/deep-link handling.

## Run on a device

1. Enable Developer options and USB debugging on a test Android device, or create an emulator.
2. Connect the device and accept the debugging authorization prompt.
3. Select the UnityHub app run configuration in Android Studio.
4. Run and inspect Logcat for startup or authentication errors.

Minimum supported Android version: API 26 (Android 8.0). Test navigation, keyboard behavior, and permission prompts on an actual device before release.

## First validation

Linux/macOS:

```bash
./gradlew clean testDebugUnitTest assembleDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat clean testDebugUnitTest assembleDebug
```

Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Common local setup mistakes

- Do not commit `local.properties`.
- Do not put secrets in source constants or screenshots.
- Do not update only one version declaration when a version is controlled by the version catalog.
- If Gradle sync fails, confirm JDK 17 is selected for Gradle in Android Studio.
- If authentication redirects to a browser or fails to return, verify the exact Supabase redirect URI and Android intent filter.
