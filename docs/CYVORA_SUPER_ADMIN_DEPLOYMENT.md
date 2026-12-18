# Cyvora Super Admin deployment guide

This is a staging-first runbook, not evidence that a deployment has occurred.
No production migration, Edge Function deployment, or Laravel release was
performed for this audit.

## 1. Prepare a staging environment

1. Create or identify a disposable Supabase project and a separate Laravel
   application/database/session store.
2. Confirm project ownership, Auth settings, recovery redirect allowlist,
   expected admin domain, and the approved Android release identity.
3. Store the Supabase service-role key only in the Laravel host's secret
   manager. Do not copy it to Vite, Blade, Flutter, CI logs, or a browser.
4. Use HTTPS, `APP_ENV=production`, `APP_DEBUG=false`, secure session cookies,
   a durable private session store, and a Laravel encryption key. Configure
   the password-reset callback as an HTTPS URL allowed by Supabase Auth.

Required Laravel environment values are listed in
[`laravel/.env.example`](../laravel/.env.example). Keep the anon/publishable
key and service-role key distinct.

## 2. Apply and verify Supabase schema in staging

1. Review every migration required by the target branch and the target
   project's migration ledger. Apply only missing migrations, in timestamp
   order, using the Supabase CLI against the isolated staging project.
2. Confirm the admin views return only the intended metadata, audit tables
   reject ordinary mutation/deletion, and service-role access remains
   server-only.
3. Run `supabase/tests/security_boundaries.test.sql` against the disposable
   local/staging database after the migrations. Confirm regular-user RLS,
   privileged MFA, family isolation, invite lifecycle, RPC grants, and
   immutable audit assertions.
4. Run `supabase/tests/notification_scan_idempotency.test.sql` and verify the
   `delete-expired-notification-scan-idempotency` `pg_cron` job was installed
   by `202611170005_notification_scan_idempotency.sql`.
5. Deploy the matching `scam-intelligence` and `family-invitations` Edge
   Function source to staging. Verify request authentication, role checks,
   MFA/AAL2 behavior, notification scan replay, moderation separation, and
   dataset release gates.
6. Record the migration ledger and deployed function revisions. A successful
   source build or local test does not prove deployment.

Do not run migration or deploy commands while the active Supabase project
could point to production. No such commands were run during this task.

## 3. Deploy Laravel to staging

From `laravel/`:

```powershell
composer install --no-dev --prefer-dist --optimize-autoloader
php artisan migrate --force
php artisan config:cache
php artisan route:list --path=admin
```

`php artisan migrate` targets the configured **Laravel** database, not the
Supabase database. Provision the Laravel encryption key once and store it in
the deployment secret manager; never replace an existing key during a routine
release because that would invalidate encrypted sessions.

Verify that production routes include the intended `/admin` surface and omit
development-only tooling. Confirm HTTPS, cookie flags, session storage,
CSRF, rate limits, no-store headers, reset callback, and service-role
configuration without printing secrets.

## 3a. Host Laravel on Alwaysdata

This configures the repository for an Alwaysdata-hosted Laravel release; it
does not create an Alwaysdata account or deploy the application. An operator
must provision the account, site address, database, and secrets in the
Alwaysdata administration panel.

1. In **Environment > PHP**, select PHP 8.3 or newer (8.4 is a suitable
   starting point) and confirm `pdo_mysql` is enabled. Laravel 13 requires PHP
   8.3+. Alwaysdata installs Composer and supports PHP sites using Apache.
2. In **Databases > MySQL**, create a MariaDB database and a dedicated
   database user with access to it. Copy the exact database name, user, and
   password from the panel. The database host uses
   `mysql-[account].alwaysdata.net` on port `3306`; use the MariaDB version
   shown for the account.
3. Add a **PHP** site in **Web > Sites** and register every address that
   should serve the app. Set its document root to the absolute path ending in
   `/home/[account]/apps/cyvora/laravel/public`—never the repository root or
   `laravel/`.
   Alwaysdata's default `*.alwaysdata.net` certificate covers its own
   subdomain; custom-domain certificates depend on DNS pointing to Alwaysdata.
4. Add an SSH key under **Remote access > SSH/SFTP** and deploy a reviewed,
   pushed release branch or tag to a directory outside the current public
   `www/` tree. Do not deploy uncommitted workspace files:

   ```sh
   ssh [account]@ssh-[account].alwaysdata.net
   mkdir -p ~/apps
   cd ~/apps
   git clone --branch [release-tag] https://github.com/XueShadow/Cyvora.git cyvora
   cd ~/apps/cyvora/laravel
   composer install --no-dev --prefer-dist --optimize-autoloader
   ```

   Use an approved deploy key if repository access requires authentication.
   Do not place a GitHub token in a clone URL or shell history.
5. Create `laravel/.env` on the host (it is ignored by Git and outside the
   configured public document root). Preserve an existing production key
   during later releases. Configure at least:

   ```dotenv
   APP_ENV=production
   APP_DEBUG=false
   APP_URL=https://your-domain.example
   DB_CONNECTION=mysql
   DB_HOST=mysql-[account].alwaysdata.net
   DB_PORT=3306
   DB_DATABASE=[database-from-panel]
   DB_USERNAME=[database-user-from-panel]
   DB_PASSWORD=[database-password-from-panel]
   SESSION_SECURE_COOKIE=true
   SESSION_ENCRYPT=true
   ```

   Generate `APP_KEY` once on the host with `php artisan key:generate`.
   Keep the existing Laravel-required Supabase settings in the host-only
   `.env`: `SUPABASE_URL`, `SUPABASE_ANON_KEY`,
   `SUPABASE_SERVICE_ROLE_KEY`, and
   `SUPER_ADMIN_PASSWORD_RESET_REDIRECT_URL`. The service-role key must never
   be sent to a browser or committed. Configure the reset redirect as the
   HTTPS URL allowed in Supabase Auth.
6. Confirm ownership and writable runtime directories, then build Laravel's
   production config and views:

   ```sh
   chmod -R u+rwX storage bootstrap/cache
   php artisan config:clear
   php artisan config:cache
   php artisan view:cache
   php artisan migrate:status
   ```

   The complete Laravel migration set passed against a disposable MariaDB
   11.8 instance: all six migrations ran and created 52 base tables. This
   matches the MariaDB major/minor version reported for this Alwaysdata
   account, but does not verify its exact server build or hosted configuration.
   No hosted database has been migrated. Before applying migrations to the
   existing host, take and verify a backup and obtain owner approval. Do not
   use `migrate:fresh` or rollback commands on a populated host.
7. After database compatibility and required migrations are verified, probe
   `https://your-domain.example/api/public/health`; this endpoint checks the
   configured database. Verify the Admin sign-in, MFA, reset redirect, and
   required Supabase operations independently. Enable HTTPS redirection only
   after the provider certificate is active.

Alwaysdata references: [PHP sites and versions](https://help.alwaysdata.com/en/docs/web-hosting/languages/php/),
[adding a site and registering addresses](https://help.alwaysdata.com/en/docs/web-hosting/sites/add-a-site/),
[MariaDB/MySQL connection details](https://help.alwaysdata.com/en/docs/web-hosting/databases/mariadb/),
[SSH access](https://help.alwaysdata.com/en/docs/web-hosting/remote-access/ssh/),
and [automatic SSL certificates](https://help.alwaysdata.com/en/docs/web-hosting/sites/ssl-tls/lets-encrypt/).

**MySQL cutover limitation:** the Laravel Admin authentication and most Admin
data/actions still use Supabase. The new MySQL schema and public-submission
API are partial; this hosting recipe does not complete the application
replatform or make MySQL the source of truth.

## 3b. Host Laravel on Render with Supabase

The root [`render.yaml`](../render.yaml) Blueprint and
[`laravel/Dockerfile`](../laravel/Dockerfile) provide a single-instance
Laravel web service. The Blueprint uses Render's Singapore region, a paid
Starter plan, and the Render-provided `onrender.com` address unless a custom
domain is configured. Review Render's current pricing and choose a region
close to the Supabase database before creating the service. No Render service
or Supabase migration has been created by this repository configuration.

1. Connect the repository to Render and create a Blueprint from `render.yaml`.
   Automatic deploys are disabled until explicitly enabled. Set the required
   `sync: false` variables in Render, never in the repository:
   - `DB_URL`: Supabase PostgreSQL connection string, with SSL enabled. Use the
     appropriate Supabase connection option for Render's network.
   - `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEYS`, and `SUPABASE_SECRET_KEYS`:
     the project URL and server-side key maps. Keep the secret key map private.
   - `SUPER_ADMIN_PASSWORD_RESET_REDIRECT_URL`: the exact HTTPS Render service
     URL plus `/admin/password/reset`.
2. Render generates and stores `APP_KEY`; do not replace it on later deploys.
   `APP_URL` falls back to Render's `RENDER_EXTERNAL_URL`. If a custom domain
   is added, set `APP_URL` to that HTTPS origin.
3. Add the exact password-reset redirect URL to the Supabase Auth redirect
   allow list. Verify Admin sign-in, MFA, and password recovery after deploy.
4. On service start, the container runs only the public-submission table
   migrations. The PostgreSQL migration enables RLS and revokes browser/API
   role access to those tables; Laravel accesses them through the server-only
   database connection. The health check at `/api/public/health` verifies
   database connectivity. Do not replace the scoped migration command with
   an unrestricted migration until every migration has been reviewed for the
   target Supabase database.
5. The initial Blueprint uses file-backed sessions and cache on one instance.
   Deploys/restarts invalidate admin sessions and reset rate-limit counters.
   Configure shared durable session/cache storage before scaling horizontally.

The Android download is intentionally not linked until an owner-approved,
production-signed APK is available. The repository currently has no verified
release signing identity or current signed release artifact.

## 4. Provision and verify the first administrator

1. Create or identify an existing email-confirmed Supabase Auth account.
2. Through the trusted Laravel host, run:

   ```powershell
   php artisan admin:provision admin@example.com super_admin
   ```

3. Sign in through the admin domain. The first sign-in must require TOTP
   enrollment and verification; confirm that no dashboard/admin API access is
   available before AAL2.
4. Exercise each role in a staging-only test account. Verify denials as well
   as allowed routes, not only navigation visibility.
5. Confirm critical changes redirect to the fresh-MFA reauthentication flow,
   then verify the audit record has a request ID/outcome and no secrets.

## 5. Recovery, rollback, and release gates

There is no panel MFA bypass. For lost-factor recovery, an authorized project
owner must independently verify the administrator, revoke the compromised
session/factor through the trusted Supabase control plane, remove/reissue the
administrator role through the approved provisioning procedure, and require
new-factor enrollment. Record the break-glass event in an independently
protected operations log. Never issue a temporary AAL1 panel session.

Before any production release, obtain owner approval, capture a backup/restore
plan, verify staging evidence, and review the exact migration/function diff.
Do not roll back by deleting audit history or silently removing RLS/MFA
policies. Keep administrator access disabled if the database/function/app
versions are inconsistent.

Current blockers are recorded in
[production readiness](CYVORA_PRODUCTION_READINESS.md) and
[test results](CYVORA_TEST_RESULTS.md): hosted Supabase behavior is
unverified, the authorized Android signing identity must be confirmed, and
iOS/device validation requires supported hardware/tooling.
