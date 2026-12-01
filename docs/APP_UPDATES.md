# UnityHub in-app updates

UnityHub checks a version manifest hosted in the public `unityhub-updates` Supabase Storage bucket. The Android app constructs download URLs only from the configured Supabase project URL and a validated relative release path. It does not send users to GitHub or open an external browser for the APK.

## What the update center does

- Checks the installed `versionCode` against the latest published release and prompts when a newer build exists.
- Shows installed and latest version numbers, an automatic-download preference, and the complete available release-note history in Account settings.
- Displays a What's New dialog after an update, covering every release newer than the last version whose notes were viewed.
- Can automatically download a new APK in the background when enabled. Android still displays its own install confirmation; ordinary Android apps cannot silently replace themselves.
- Verifies the release path, file size, SHA-256 digest, package name, version code/name, and signing certificate before opening Android's installer.
- Uses a FileProvider URI. The downloaded APK is stored in the app's private files directory and is not exposed through a public filesystem path.

The update bucket is public for downloads because it contains only published app binaries and their release manifest. Upload access is restricted to the GitHub Actions publisher using a Supabase secret API key kept exclusively as a CI secret.

The publisher leaves the bucket-level file-size limit unset so the bucket inherits the Supabase project's global Storage upload limit. Supabase does not allow a bucket limit to exceed the project-wide limit; for Free projects, the global maximum is 50 MB. Keep the UnityHub APK below the configured project limit. This avoids provisioning failures caused by hard-coding a 100 MB bucket limit. The modern `sb_secret_...` key maps to the `service_role` database role. Send it through the `apikey` header only; it is not a JWT and must not be sent as `Authorization: Bearer`. Never put it in the Android app, repository, or a public config file.

## One-time distribution setup

The in-app updater requires a persistent signing key. Android rejects an update if the new APK is signed by a different certificate than the installed app.

1. Generate and securely back up a UnityHub signing keystore on a trusted computer. Example:

   ```bash
   keytool -genkeypair -v -keystore unityhub-release.jks -alias unityhub -keyalg RSA -keysize 2048 -validity 10000
   ```

   Keep the keystore and passwords in a secure password manager or encrypted backup. If the key is lost, existing installations cannot receive signed in-place updates from a replacement key.

2. Convert the keystore to a single-line Base64 value on a trusted computer:

   ```bash
   base64 -w 0 unityhub-release.jks
   ```

   On macOS, use `base64 < unityhub-release.jks | tr -d '\\n'`.

3. Add these repository secrets under **GitHub → UnityHub → Settings → Secrets and variables → Actions**:

   | Secret name | Value |
   |---|---|
   | `UNITYHUB_KEYSTORE_BASE64` | The Base64 output from step 2. `ANDROID_KEYSTORE_BASE64` is also accepted as an alias. |
   | `UNITYHUB_KEYSTORE_PASSWORD` | Keystore password. `ANDROID_KEYSTORE_PASSWORD` is also accepted as an alias. |
   | `UNITYHUB_KEY_ALIAS` | `unityhub` (or the alias you created). `ANDROID_KEY_ALIAS` is also accepted as an alias. |
   | `UNITYHUB_KEY_PASSWORD` | Password for that key. `ANDROID_KEY_PASSWORD` is also accepted as an alias. |
   | `SUPABASE_SECRET_KEY` | A Supabase secret API key (`sb_secret_...`) for the UnityHub project. `SUPABASE_SECRET_API_KEY` is also accepted; legacy `SUPABASE_SERVICE_ROLE_KEY` JWTs are accepted only when their role is `service_role`. Never use a publishable/anon key for publishing. |

   The public `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` may be configured as Actions secrets or variables; when those are absent, the build reads the public values from `supabase-config.properties`. The publisher uses the same URL sources. The privileged publishing key is injected only into the publisher step and is never compiled into the APK. Supabase recommends secret API keys for backend use; the legacy `service_role` JWT is being deprecated by the end of 2026.

4. After all five update secrets are saved, open **GitHub → Actions → Android build → Run workflow**, select the `main` branch, and start the workflow. A manual run from `main` publishes the checked-in app version (currently 0.69.0 / version code 69), so the initial publication does not require an artificial version bump. A normal push to `main` also publishes. The Android workflow runs unit tests and builds the APK first; only after a successful build does it create or update the public `unityhub-updates` bucket, upload the signed APK, then publish `manifest.json` last. Pull-request builds and manual runs from other branches never publish updates.

For future releases, increase both `versionCode` and `versionName` and add the matching release-notes entry before merging to `main`.

If the signing or Supabase secret API key is absent, CI still runs the normal test/build and uploads its debug artifact, but it deliberately skips in-app publication. The app will not invent a GitHub fallback.

## First persistent-signing transition

Any previously distributed APK that was signed with a temporary CI debug certificate may have a different signing identity from the persistent update key. UnityHub checks the downloaded APK's package identity, version, checksum, and signer before offering installation.

If the signer differs, UnityHub will not attempt an in-place install. It offers to save the verified APK to Downloads for a one-time reinstall. Before uninstalling the older app, sync team data and any pending offline responses. Uninstalling clears local offline caches and unsynchronized device-only data. Install the saved APK; subsequent releases signed with the same persistent key can be installed in place.

UnityHub can only check for new releases after CI has successfully published the initial manifest and APK to the `unityhub-updates` bucket. If publishing is skipped, inspect the Android build's **In-app update publication** step summary and configure the missing signing or Supabase publisher secrets.

Android may require the user to allow **Install unknown apps** for UnityHub. This is an OS-level approval, followed by Android's normal confirmation screen. The auto-download option does not bypass either step.

## Testing a pull-request build

Pull-request builds are intentionally **not** published to the public in-app update bucket. This prevents an unfinished review branch from replacing the update offered to every installed app.

1. Open the PR's **Checks** tab or its linked Android build workflow run.
2. Wait for unit tests, debug APK assembly, emulator UI tests, and artifact upload to finish successfully.
3. Download the `unityhub-debug-apk` workflow artifact and extract the ZIP.
4. Install the APK on a test device. If Android reports a signing-certificate mismatch, do not uninstall the current app until team data and pending offline responses are synced; the APK may have been signed with the temporary debug key.
5. In UnityHub, open **Account → About** and check the **TEST BUILD** section. It shows the source branch, source commit, and CI run number so feedback can be tied to the exact build.

A PR artifact can exercise the Android code, but Community features that depend on the new database tables remain limited until the migration is tested and applied to an approved non-production environment. A green Android build does not deploy SQL migrations or publish the in-app update manifest.

## Publishing a release

1. Increase both `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add the new release entry to `app-updates/release-notes.json`, using the same `versionCode` and `versionName`. Write concise user-facing notes in the `changes` array.
3. Raise `minimumSupportedVersionCode` only when older installations must be blocked. It is 1 by default, so updates are optional.
4. Merge to `main`. The CI workflow computes the SHA-256 and size from the exact APK it built, uploads that APK to Supabase Storage, then uploads the generated manifest.

Do not manually edit Supabase's `storage.objects` metadata table. File operations must go through the Storage API.
