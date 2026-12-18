# Render deployment

The root `render.yaml` defines the `cyvora-administrator` single-instance
Docker web service in Singapore on Render's paid Starter plan. Review the
current pricing and co-locate the service with the Supabase database where
possible. Render's generated `onrender.com` address is used unless a custom
domain is configured. Automatic deploys remain disabled; deploy manually
after configuring and verifying the service environment.

## Required Render secrets

Set these `sync: false` variables in Render. Never commit their values or send
them in chat.

- `DB_URL`: connection string for the restricted `cyvora_web` PostgreSQL
  application role.
- `MIGRATION_DB_URL`: separate Supabase database-owner connection string, used
  only by the pre-deploy migration command.
- `SUPABASE_URL`: the Supabase project URL.
- `SUPABASE_PUBLISHABLE_KEYS`: JSON key map containing the project's
  publishable key.
- `SUPABASE_SECRET_KEYS`: JSON key map containing the server-only secret key.
- `SUPER_ADMIN_PASSWORD_RESET_REDIRECT_URL`: the exact Render HTTPS URL plus
  `/admin/password/reset`.

Create the `cyvora_web` database role in Supabase before the first deploy and
store its unique password only in `DB_URL`. The migration grants this role
access only to the feedback and security-report tables, enables RLS, and
revokes browser/API roles. Do not use the migration-owner URL for application
requests.

Render generates a Base64-encoded 256-bit `APP_KEY`. The container entrypoint
adds Laravel's required `base64:` prefix when that value decodes to a 32-byte
key, and retains the same key across deploys; do not replace it during routine
releases. Laravel's `APP_URL` falls back to `RENDER_EXTERNAL_URL`; set `APP_URL`
explicitly if using a custom domain. Add the password-reset redirect to the
Supabase Auth URL allow list.

## Deploy and verify

1. Connect `jimonsales/cyvora_administrator` to Render and create a Blueprint
   from the repository-root `render.yaml`. Review the paid plan and region
   before applying it.
2. Set all required `sync: false` secrets in the Render dashboard. Use the
   restricted `cyvora_web` role for `DB_URL` and the separate owner role for
   `MIGRATION_DB_URL`. The pre-deploy command runs only the two Laravel
   migrations for public submissions and their PostgreSQL permissions.
3. Keep automatic deploys disabled until the initial environment is verified.
   Trigger the first deploy manually; do not run migrations from a local
   checkout against the hosted database.
4. After deployment, verify `/api/public/health`, `/`, `/feedback`,
   `/security-report`, `/terms`, and `/privacy`.
5. Verify Admin sign-in, MFA, and password recovery in staging before enabling
   Admin access in production. Configure a real Laravel mail transport before
   using family invitation email.

Sessions and rate-limit cache use local files on one instance. Restarts
invalidate Admin sessions and reset rate-limit counters; configure shared
durable storage before scaling horizontally.

## Android download

No APK download link is included until the owner confirms the release signing
identity and provides a current production-signed APK. Do not publish the
debug or unsigned APK as an official release.
