# Cyvora Project Structure

## Project classification

Cyvora is a multi-application full-stack repository. The active source consists
of a Next.js Admin application, a Laravel web/API application, and Supabase
PostgreSQL migrations plus Edge Functions. It is not a single deployable
application.

The repository does not contain tracked Android application sources
(`android/app/src` is absent) or the nested public website source described in
the migration plan. No worker source directory was found. Android build
artifacts and local configuration are not treated as application source.

## Modules and layers

| Module/layer | Evidence and observed responsibilities | File count |
|---|---|---:|
| `admin/src/app` | Next.js App Router pages and API route handlers | 12 |
| `admin/src/components` | React Admin forms, tables, panels and display components | 9 |
| `admin/src/lib` | Admin auth/session, Supabase REST, authorization, audit and mutation logic | 13 |
| `laravel/routes` | Laravel web and public API route declarations | 2 route files |
| `laravel/app/Http/Controllers` | Admin and public API request handlers | 5 |
| `laravel/app/Services` | Supabase clients/repositories and scan analysis services | 5 |
| `laravel/app/Admin` | Admin identity, role, permission and session support | 3 |
| `supabase/functions` | Edge Function endpoints and shared Deno/TypeScript modules | 17 |
| `supabase/migrations` | PostgreSQL schema, policies, functions, triggers and indexes | 39 |

Counts were computed from the listed source directories with PowerShell; they
include source/test/config files within those directories and exclude no
source file based on a line-count threshold. They are inventory counts, not
quality or complexity scores.

## Runtime entry points

- Next.js pages: `/login`, `/forgot-password`, `/password/reset`, the protected
  dashboard, dynamic Admin sections and `/families/{familyId}`.
- Next.js APIs: `POST /api/auth/{action}` and `POST /api/admin/{...path}`.
- Laravel Admin: `/admin/*`, including login, recovery, MFA, reauthentication,
  dashboards, management, audit and sensitive mutation routes.
- Laravel public API: `/api/public/health`, `/api/public/feedback` and
  `/api/public/security`, including submission status lookups.
- Laravel CLI: `php artisan admin:provision {email} {role}`.
- Supabase Edge Functions: `cyvora-api`, `family-invitations` and
  `scam-intelligence`.

Laravel wires its route files and middleware aliases in
`laravel/bootstrap/app.php`. Next.js uses the App Router under `admin/src/app`;
`admin/next.config.ts` adds browser security headers. Supabase function JWT
verification is enabled in `supabase/config.toml`.

## Functional areas

- Admin identity, role/permission, MFA, reauthentication and audit.
- User account administration, deletion review and recovery.
- Family memberships, invitations, consent and security events.
- Threat scans, scan jobs/results, reports and provider usage.
- Scam-intelligence reports, moderator review and trusted datasets.
- Privacy consent, export/deletion requests and notification/device state.
- Public feedback and security-report submissions.
- Laravel/MySQL schema and persistence, currently only partially connected to
  the Supabase-backed runtime.

## Migration boundary facts

Both `admin/` (Next.js) and `laravel/` (Blade) currently implement Admin
surfaces and each has a distinct server-side session. The Next.js session
contains Supabase tokens in an encrypted HttpOnly cookie; Laravel stores
Supabase token/MFA state in its own PHP session. No shared login/session/MFA
contract is present. The Laravel MySQL migrations have been tested on
disposable MariaDB, but schema success does not make the Admin or Edge Function
runtime MySQL-backed.

No evidence is available for Android or public website source behavior. Their
client units are deliberately omitted rather than inferred from generated
artifacts or old migration-plan descriptions.
