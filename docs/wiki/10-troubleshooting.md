# 10. Troubleshooting

## Gradle sync or build fails

1. Confirm Android Studio uses Java 17 for Gradle.
2. Use the checked-in Gradle Wrapper.
3. Confirm Android SDK platforms/build tools required by the current Gradle configuration are installed.
4. Check that the Gradle version catalog and plugin declarations are consistent.
5. Run `./gradlew --version` and `./gradlew clean testDebugUnitTest assembleDebug --stacktrace`.
6. Read the first meaningful compiler/configuration error; later errors may be cascading failures.

Do not fix a toolchain issue by randomly upgrading Kotlin, AGP, Gradle, and Compose together.

## Missing Supabase configuration

- Confirm root `local.properties` contains the URL and publishable key.
- Confirm CI has the matching Actions secrets.
- Preserve `sdk.dir` in local.properties.
- Never use a service-role key to bypass a configuration problem.

## Authentication callback does not return to the app

- Confirm `unityhub://auth` and `unityhub://auth?mode=recovery` are registered in Supabase.
- Confirm Android intent filters and URI parsing match those values.
- Test email confirmation and password recovery separately.

## Data appears empty or access is denied

- Confirm the user is signed in and belongs to the active organization.
- Check whether the required migration was deployed to the correct Supabase project.
- Inspect RLS policies, explicit grants, and repository filters.
- Verify the current user/workspace IDs used by the request.
- Do not broaden RLS policies as a quick fix.

## Realtime or push notifications do not arrive

- Confirm the relevant table is in the Realtime publication where required.
- Confirm the subscription is scoped to the correct recipient/conversation.
- Verify notification permission and Android notification channel settings.
- Check Firebase configuration and the server-side push function.
- Remember that in-app Realtime and Android push are separate delivery paths.

## Offline response remains pending

- Confirm the response was eligible and the source record was previously synchronized.
- Confirm network connectivity and WorkManager constraints.
- Check the worker logs and account/workspace scope.
- Inspect whether the server rejected the response as no longer eligible.
- Do not manually delete queue records until the reason is understood.

## APK update is unavailable or rejected

- Confirm the manifest is reachable and valid.
- Verify version code/name, APK file size, SHA-256, package identity, and signing certificate.
- Confirm the APK is signed with the expected stable release key.
- Confirm Android allows installation from the app's source and that the user approves the installer.
- Review [In-app Updates](../APP_UPDATES.md) before changing publisher configuration.

## Report a reproducible bug

Include:
- App version and Android version/device.
- Branch and commit SHA.
- Exact screen and steps to reproduce.
- Expected versus actual behavior.
- Relevant sanitized Logcat/CI output.
- Whether the issue occurs online, offline, or both.

Remove tokens, email addresses, private message contents, and other personal data before sharing logs.
