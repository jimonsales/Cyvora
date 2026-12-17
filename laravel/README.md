# Cyvora Official Website and Super Admin

This Laravel 13 application serves Cyvora's public website and privileged,
server-rendered Super Admin panel. Supabase provides Admin authentication and
primary application data; public website submissions are stored in the
configured Laravel database. The wider Laravel/MySQL replatform is partial.

See the [Render deployment guide](DEPLOYMENT.md) before publishing.

## What is implemented

- Separate `/admin` sign-in, sign-out, Supabase password recovery, and MFA
  enrollment and AAL2 sign-in for every administrator. Accounts without a
  verified factor are limited to first-time enrollment; existing verified
  TOTP or phone factors must complete a challenge.
- Four server-assigned roles: `super_admin`, `admin`, `moderator`, and
  `support_admin`. The panel trusts only Supabase `app_metadata.role`; regular
  user-editable metadata and public registration cannot grant privileges.
- Supabase role and suspension revalidation on each authenticated panel
  request, encrypted access/refresh tokens in the Laravel session, CSRF
  protection, security headers, and named request throttles.
- Authorized dashboard metrics, paginated user/family/scan/report views,
  privacy-limited family security summaries, trusted-intelligence moderation,
  provider history, global/provider usage counters, security events, and
  append-only administrative audit records.
- User suspension/reactivation and a separately reviewed account-deletion
  workflow. Destructive operations require confirmation; deletion execution
  is restricted to an independent Super Admin reviewer.
- Super Admin family creation, settings, deletion, and emailed member invites;
  administrator role revocation with protection for the last Super Admin.
- Fresh MFA reauthentication before account, family, moderation, deletion,
  dataset-release, and administrator-role changes.
- Official Cyvora Android app website with verified feature and permission
  information, published Terms and Privacy pages, feedback form, and
  responsible security-report form. Feedback and reports are stored in the
  configured Laravel database with contact details retained only when feedback
  contact is permitted.
- The Super Admin dashboard includes recent public feedback and a new-feedback
  count; access is limited to the `super_admin` role and views are audited.

The panel intentionally does not display private message content, invitation
tokens, authentication tokens, AI secrets, per-user usage, or unredacted family
communications. Provider history and request counts are not live connectivity
checks, billing estimates, or configuration controls. Unsupported data is
shown as unavailable rather than fabricated.

## Local setup

Requirements: PHP 8.3+, Composer, and a configured Laravel database/session
store. From this directory:

```powershell
composer install
Copy-Item .env.example .env
php artisan key:generate
```

On Windows, start the local web server with the CA bundle enabled in the
actual PHP web worker:

```powershell
.\scripts\serve-local.cmd
```

Do not use `php artisan serve` for this setup: its child web process does not
inherit the CLI CA-bundle options required to verify Supabase TLS.

Set the following server-only values in `.env`:

```dotenv
APP_ENV=local
APP_DEBUG=true
APP_URL=http://localhost:8000
SUPABASE_URL=https://YOUR_PROJECT.supabase.co
SUPABASE_PUBLISHABLE_KEYS='{"default":"YOUR_PUBLISHABLE_KEY"}'
SUPABASE_SECRET_KEYS='{"default":"YOUR_SERVER_ONLY_SECRET_KEY"}'
SUPER_ADMIN_PASSWORD_RESET_REDIRECT_URL=https://admin.example.com/admin/password/reset
```

The key maps must contain a `default` entry or exactly one key. The panel also
accepts the deprecated `SUPABASE_ANON_KEY` and `SUPABASE_SERVICE_ROLE_KEY`
variables when the corresponding key map is unset. Keep secret keys in the
production host's secure secret store; never put them in Vite variables, Blade
output, client configuration, source control, or a browser request. Do not use
`SUPABASE_DB_URL` for the panel. Production requires HTTPS for `SUPABASE_URL`;
new `sb_secret_` keys are sent only as `apikey`; legacy JWT service-role keys
also require the Bearer header.
local development may use a local Supabase HTTP URL. Set `APP_DEBUG=false`, use
HTTPS, and set `SESSION_SECURE_COOKIE=true` in production. Configure a durable,
private Laravel session/cache store; sessions contain encrypted Supabase
tokens. Add the password-reset callback to Supabase Auth's allowed redirect
URLs. For local Super Admin invitations, add
`http://localhost:8000/admin/password/reset` to the Supabase Auth redirect
allowlist; in production, use the HTTPS Admin origin instead. Laravel's
`admin:invite` command sends invitations with `url('/admin/password/reset')` as
the Supabase `redirect_to` target. The password page accepts access and refresh
token fragments for recovery and invitations, then removes them from the browser
address bar. If Supabase rejects an expired access token, Laravel uses the
one-time refresh token to retry the password update; neither token is saved in
the panel session.
The Admin CSP allows same-origin scripts only. Laravel Boost's browser logger
injection is disabled in `config/boost.php` because it adds an inline script;
do not weaken the CSP to re-enable it.

Family invitation emails use Laravel's configured mail transport. Configure a
real delivery transport (`MAIL_MAILER=smtp` or another supported provider) and
its server-only credentials before sending family invites. Log/array transports
are rejected because they do not deliver messages.

Most Cyvora application data remains in Supabase; public feedback and
security-report forms use Laravel's database. The published Terms and Privacy
pages are available at `/terms` and `/privacy`. Customer account signup and
login are not provided by this Laravel application. For local development,
migrate only the configured disposable database. Do not point local migrations
at a hosted database.

```powershell
php artisan migrate
```

## Local Android demo API

For local-only phone testing, set `CYVORA_LOCAL_MOBILE_DEMO_AUTH=true` in the
Laravel environment, keep `APP_ENV=local` and `APP_DEBUG=true`, run the
migrations, and seed the local demo account. Point Android's `LARAVEL_API_URL`
at this server; use the machine's LAN address for a physical phone. The
`/api/mobile/app` endpoint requires a valid mobile bearer token and supports
the app's profile, settings, family, alerts, scan-history, and local
message/link-analysis flows. Demo auth is hidden outside local/testing mode;
do not enable this gate in production. Authenticated mobile API actions are
limited to 60 requests per minute per account.

The local analyzer is deterministic and does not fetch links or use AI.
AI-backed analysis and queued full scans require the configured Supabase
services. Local scan history stores analysis metadata, not submitted message or
URL content.

## Supabase deployment and first administrator

Review the pending SQL against the target environment, apply every required
migration in order (including `202611170005_notification_scan_idempotency.sql`,
`202611230002_super_admin_panel.sql`, and
`202611230003_require_mfa_for_admins.sql`), and deploy the current
`scam-intelligence` and `family-invitations` Edge Function revisions. Complete
this in a staging project first. Neither a successful Laravel test run nor a
local route list proves that a Supabase migration or Edge Function has been
applied to a remote project.

Invite the first administrator from Laravel, then verify the account before
assigning its server-trusted role:

```powershell
php artisan admin:invite admin@example.com
php artisan admin:provision admin@example.com super_admin
```

The invited user must accept the email and confirm the account before
`admin:provision` can succeed. Only a trusted operator with access to the
server-side service-role key should run these commands. On first sign-in, the
administrator must enroll and verify a TOTP factor before the panel creates an
authenticated session. Subsequent role assignment is available to Super Admins
in the panel. Do not assign roles through `user_metadata` or client-side
settings.

## Role boundaries

| Role | Scope |
|---|---|
| `super_admin` | Full panel access, administrator role management, and reviewed deletion execution |
| `admin` | Operational management, moderation, analytics, audit/security review, and deletion requests |
| `moderator` | Scam-intelligence review only |
| `support_admin` | Read-only user directory |

The exact permissions are enforced server-side in
[`AdminRole`](app/Admin/AdminRole.php). Hiding a navigation item is not the
authorization boundary; each protected route checks the permission again.
Trusted-intelligence decisions still go through the existing Supabase Edge
Function and its reviewer/evaluation/release gates. Dataset reads use the
administrator's user JWT and Supabase RLS rather than the service role.

## Data and deployment limits

- A password-only session cannot access administrator routes, Edge Function
  administration, or protected RLS data. Privileged roles require a verified
  factor and AAL2; sensitive panel mutations require another MFA challenge
  within five minutes.
- MFA recovery is a trusted, out-of-band operator process, not a bypass route.
  A recovered account must be re-provisioned and enroll a new factor before
  privileged access resumes.
- Supabase SQL, RLS behavior, Auth administrative calls, and Edge Function
  operations require staging/live integration verification. They have not been
  verified against a deployed project by the repository's Laravel test suite.
- Provider status is historical only. Provider configuration/secrets must be
  managed through the backend deployment secret process; Laravel does not
  retrieve or expose them.
- No system-wide settings writer or live notification feed is exposed because
  the inspected application has no supported admin settings/event contract.
  Secret and configuration changes remain deployment-managed.
- Usage screens read the existing global and provider daily counters. They do
  not claim billing, subscriptions, per-user quotas, or user-level usage.
- Scan and family screens expose metadata and aggregates only, not private
  message bodies or alert text.
- Supabase access JWTs already issued to a user are governed by the project's
  JWT lifetime. A role change immediately blocks subsequent Laravel panel
  requests through server-side role revalidation, but deployments should use
  an appropriately short Auth JWT lifetime and revoke relevant sessions when
  demoting a compromised administrator.

## Verification

```powershell
vendor/bin/pint --test
php artisan test --compact
php artisan route:list --path=admin
```

Automated Laravel tests use HTTP fakes. They do not replace staging
verification for SQL privileges, RLS role separation, live Auth/MFA, Edge
Function behavior, or administrative audit events. See the [deployment
guide](DEPLOYMENT.md) before publishing.
