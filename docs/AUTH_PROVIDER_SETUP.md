# UnityHub social sign-in provider setup

This guide configures the Google and Facebook OAuth providers used by the Android app. OAuth secrets belong in the provider dashboards and Supabase project settings only; do not commit them or send them in chat.

## Android callback and Supabase redirect

The app already has the `unityhub://auth` Android callback, PKCE session handling, and deep-link exchange. Keep these values consistent:

- **Android redirect URL:** `unityhub://auth`
- **Supabase OAuth callback URL:** `https://jbcxqeuvzdwkaetaipln.supabase.co/auth/v1/callback`

In the Supabase Dashboard, open **Authentication → URL Configuration** and add `unityhub://auth` to the allowed Redirect URLs. Keep the existing production Site URL.

## Google

1. Open [Google Auth Platform](https://console.cloud.google.com/auth/clients) for the Google Cloud project that owns the UnityHub sign-in credentials.
2. Create an OAuth client ID for a **Web application**. The current Android flow delegates OAuth to Supabase in the system browser, so use the web client for this Supabase-hosted flow.
3. Add the Supabase OAuth callback URL above under **Authorized redirect URIs**. Use the exact URL, with no trailing slash.
4. Save the generated client ID and client secret.
5. In the Supabase Dashboard, open **Authentication → Providers → Google**, enable Google, enter the Web client ID and secret, and save.
6. Verify that `unityhub://auth` is allow-listed under Supabase **Authentication → URL Configuration**.

Google's current documentation: [Supabase Google provider setup](https://supabase.com/docs/guides/auth/social-sign-in/auth-google) · [Google sign-in button branding](https://developers.google.com/identity/branding-guidelines).

## Facebook

1. Open [Meta for Developers](https://developers.facebook.com/apps/) and create or select the UnityHub app.
2. Add the **Facebook Login** product and configure its platform settings.
3. In the Facebook Login settings, add the exact Supabase callback URL above to **Valid OAuth Redirect URIs**.
4. In **Use Cases → Authentication and Account Creation**, make sure both `email` and `public_profile` permissions are ready for testing. UnityHub requests these scopes.
5. From **Settings → Basic**, copy the App ID and App Secret.
6. In Supabase, open **Authentication → Providers → Facebook**, enable Facebook, enter the App ID and App Secret, and save.
7. For public sign-in, complete Meta's required app review/live-mode steps that apply to the app's permissions and audience.

Current instructions: [Supabase Facebook provider setup](https://supabase.com/docs/guides/auth/social-sign-in/auth-facebook) · [Meta Facebook logo guidelines](https://www.meta.com/brand/resources/facebook/logo/).

## Security and verification

- Store Google and Facebook client secrets only in the corresponding provider console and Supabase Auth provider configuration.
- Never place OAuth client secrets in `AuthScreen.kt`, `BuildConfig`, Gradle files, Android resources, or GitHub source.
- After enabling each provider, test sign-in from a clean install and verify the return through `unityhub://auth`.
- The app maps a disabled provider to a provider-specific setup message. The app also distinguishes Supabase service restrictions (HTTP 402/storage quota) from invalid credentials, so an outage does not incorrectly mark the email and password fields red.

**Current external setup status:** The app code is prepared for Google and Facebook, but the live provider enablement still requires the project owner to enter the provider credentials in Supabase. The Supabase project has also returned HTTP 402 due to its storage quota restriction; restore project service before expecting any sign-in flow to complete.