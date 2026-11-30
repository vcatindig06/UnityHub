# 8. Build, release, and updates

## Local build

Run from the repository root:

```bash
./gradlew clean testDebugUnitTest assembleDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat clean testDebugUnitTest assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions

The Android workflow is `.github/workflows/android-build.yml`. It builds and tests the app and publishes the debug APK as a workflow artifact. Inspect the workflow itself for exact triggers, job names, signing conditions, and artifact retention.

Required repository Actions secrets for backend configuration:
- `SUPABASE_URL`
- `SUPABASE_PUBLISHABLE_KEY`

The publishable key is intended for the Android client but still relies on RLS for data protection.

## Release publishing

The workflow can publish a signed APK and update manifest to the `unityhub-updates` Supabase Storage bucket when the required release-signing and update-publisher configuration is present.

Signing material and publisher credentials must be stored in GitHub Actions secrets, not in the repository. Never print their values in logs or commit them.

## In-app update validation

The app checks the version manifest and validates downloaded APK metadata and integrity, including SHA-256, file size, package identity, version, and signing certificate. Android requires user approval for installation.

The update feature is documented in [In-app Updates](../APP_UPDATES.md). Follow that document for the authoritative manifest schema, signing setup, and publishing procedure.

## Safe release sequence

1. Confirm the intended branch and commit.
2. Review the complete diff, including migrations and workflow changes.
3. Run unit tests and assemble the debug APK.
4. Verify the artifact exists and can be downloaded.
5. Test critical flows on a physical device.
6. Confirm database migrations are deployed to the intended project when needed.
7. Validate the release manifest and signed APK identity.
8. Publish only through the approved workflow.
9. Record release notes and verify the published manifest after upload.

A successful CI build does not prove Supabase deployment, device compatibility, realtime behavior, or production signing configuration.
