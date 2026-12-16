# Cyvora Android

Native Kotlin and Jetpack Compose client for Cyvora. It uses the hosted Supabase
backend when configured, with an authenticated Laravel local-demo API fallback
for dashboard, profile, family, alerts, scan history, preferences, and
rule-based message/link analysis.

## Configure

Copy `local.properties.example` to `android/local.properties`. For hosted
accounts, configure the Supabase URL and public anon/publishable key; these are
client credentials, not service-role secrets. For local demo mode, configure
`LARAVEL_API_URL` and enable `CYVORA_LOCAL_MOBILE_DEMO_AUTH` only in the local
Laravel environment. Use the host's LAN IP when testing on a physical phone;
`10.0.2.2` is for the Android emulator.

Signup and password recovery require Supabase. Set the authoritative Terms and
Privacy URLs and policy versions before enabling signup. Working policy drafts
are in `../legal-site/`; leave those values blank until approved and published
at public HTTPS URLs. If they are blank, debug builds expose a clearly labeled
test-only signup path that skips policy consent and does not record policy
consent. Accounts still go to the configured Supabase project; do not use that
path with production accounts or data. Release builds continue to block signup
until approved policy URLs and versions are configured.

In Supabase Auth URL Configuration, allow `cyvora://auth-callback` for PKCE
password recovery links. Set the Confirm signup email template to display
`{{ .Token }}` so users receive the six-digit signup code entered in the app.
The app verifies signup codes with the `SIGNUP` OTP type. The branded template
is `../supabase/templates/signup-confirmation.html`; hosted Supabase projects
must have its subject and HTML copied into Auth → Email Templates → Confirm
signup. The `supabase/config.toml` entry only configures local Supabase.

To receive public Admin-managed product settings, set
`CONTROL_PLANE_API_URL` to the HTTPS website origin (for example
`https://www.example.com`) as a Gradle property, environment variable, or
local `local.properties` value. This is a public API origin, not a credential.
The app reads only published Android-targeted announcements/content, enabled
flags, and explicitly public settings from `/api/control-plane?platform=android`.
If it is unset, the existing app behavior is preserved. The APK never receives
a PostgreSQL connection string or database password.

## Build

The project requires JDK 17 or newer and Android SDK platform 37. Configure
`android/local.properties` before building an APK that can reach a backend.

Open this directory in Android Studio and run the `app` configuration, or run:

```powershell
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Integration boundaries

- Cloud mode uses Supabase Auth, authenticated Edge Functions, and owner-RLS
  PostgREST/Storage operations. Never put service-role or AI-provider keys in
  this project.
- Local demo mode uses Laravel-issued short-lived bearer tokens. Its endpoints
  are available only when the Laravel local-demo gate is explicitly enabled.
  Avatar storage, signup, password recovery, AI analysis, and queued full scans
  require the cloud backend.
- Local message and URL analysis uses the deterministic Laravel pattern
  analyzer. It does not fetch links, call AI providers, or produce a calibrated
  0–100 risk score.
- Full scans are queued through `cyvora-api`; the worker and hosted Edge
  deployment must be available for completion.
- Android Full Scan reviews permission declarations for user-installed apps
  locally. It is a risk-signal review, not an antivirus scan; it cannot inspect
  another app's code or prove an app is adware. App names and package IDs are
  not included in saved reports. `QUERY_ALL_PACKAGES` is required for this
  inventory and may require a separate declaration and approval for Google Play
  distribution.
- Notification monitoring checks new notification text only after the user
  enables notification access; it does not read inbox or message history.
  Incoming-call screening requires the user to select Cyvora and grant Contacts
  access, and checks caller metadata only. Neither feature reads call audio or
  VoIP calls. Browser/email text is scanned only when the user explicitly
  shares or pastes it into Cyvora.
- Full Scan presents one in-app access summary and an "Allow all" action.
  Android still requires its own separate runtime permission prompts, role
  approval, or Settings changes for protected access; the app cannot grant
  those permissions on the user's behalf.
- Full Scan's AI explanation sends only aggregate check statuses and counts to
  the configured AI service. User-shared content is sent separately to the
  configured scam-analysis service with AI analysis disabled for that content.
- Scan results are read through the legacy owner-scoped `scan_records` and
  `threat_scan_results` tables. The backend's `get_scan` action reads a separate
  normalized `scans` schema, so it is not used to resolve queued-job results.
- Intelligence feeds, FCM delivery, and account-status reporting are not
  assumed available unless the backend exposes them.
- Feature flags from the public control-plane API can hide the dashboard
  actions `quick_scan`, `full_scan`, and `intelligence_analysis`; if a flag is
  absent, the existing action remains visible. Android applies percentage
  rollout deterministically per authenticated account. This does not replace
  backend authorization or server-side enforcement.
- Notification-listener and call-screening access are opt-in and remain
  disabled until the user enables them in Android.
