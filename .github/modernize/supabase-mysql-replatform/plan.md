# Modernization Plan: Cyvora Supabase-to-MySQL Replatform

**Project**: Cyvora

## Technical Framework

- **Primary language**: PHP 8.3 (Laravel 13 Admin/API); Kotlin Android client;
  TypeScript/Next.js public website.
- **Database and backend**: Existing Supabase Auth, PostgreSQL, Row-Level
  Security, Edge Functions, and a Node.js worker; target backend is Laravel and
  MySQL.
- **Target**: MySQL as the canonical application database, with Laravel-owned
  authentication, API, and background processing.
- **Repository layout**: Active Laravel application at root `laravel/`;
  `admin/` is a Next.js Admin application and API caller; Android is at
  `android/`. The nested public website repository is absent.
- **Backend selection**: The user explicitly selected root `laravel/` with
  MySQL as the authoritative backend. This supersedes earlier path assumptions.

## Overview

This replatform moves the application's supported data and service flows from
Supabase to Laravel and MySQL across Admin, Android, and the public website.
The work is staged so that the complete schema and its focused validation are
the first deliverable, followed by authentication, API/worker, and client
integrations. Existing application behavior and security boundaries must be
preserved where source and tests provide evidence.

The migration does not copy live data, passwords, or MFA secrets. Existing
accounts require a password reset or invitation and MFA re-enrollment path.
Private files use Laravel's local/private filesystem with MySQL references
where needed. Durable production file storage is out of scope pending later
approval.

## Migration Impact Summary

| Application | Original Service | Target | Authentication | Comments |
|---|---|---|---|---|
| Admin | Supabase Auth/PostgreSQL | Root Laravel/MySQL | Laravel auth | `admin/` is Next.js |
| Android | Supabase Auth/API/Storage | Laravel API/private files | Laravel auth | Update direct callsites |
| Public website | Supabase PostgreSQL | Laravel API/MySQL | Existing public flows | Website source is absent |
| Backend jobs | Supabase Functions/worker | Laravel API/queue | Server-side auth | Preserve tested contracts |

## Scope and Constraints

- Create new Laravel/MySQL migration files in `laravel/database/migrations/`;
  leave all existing PostgreSQL/Supabase SQL migrations unchanged.
- Establish the entity inventory from actual Admin, Android, website, function,
  worker, migration, and test references. Include required Laravel users,
  password-reset, session, queue, and MFA/invitation support. Do not copy every
  legacy PostgreSQL table by default. Record each included table's evidence
  and owning migration, and each excluded candidate with its reason.
- Translate PostgreSQL RLS, triggers, RPCs, and Supabase Auth foreign keys only
  where current code/tests establish the equivalent Laravel/MySQL behavior.
  Enforce authorization in application code; do not emulate RLS by assumption.
- File bytes must not be stored in MySQL. Use Laravel private local storage;
  persist only necessary metadata/path references. Do not use Supabase Storage.
- Do not read `.env` variants or credentials. Do not connect to any database,
  Supabase, hosted provider, or other service. Do not execute SQL, Artisan
  migrations, seeds, or provisioning; do not change deployment/provider
  settings, commit, or push.
- Preserve existing worktree state. Make backend changes in root `laravel/`;
  do not treat `admin/` as a Laravel project or overwrite unrelated changes.
  The nested `website/` repository is absent. Avoid full Laravel boot if it can
  read environment or connect.
- Use focused tests and static validation only. The first safe batch may stop
  after a complete schema migration and report remaining integrations; never
  claim Supabase has been removed until every in-scope integration is replaced
  and separately verified.
- No live data copy, production cutover, or deployment is included.

## Execution Readiness

**Status**: Blocked before auth/API/client integration

**Blocking decisions and source gaps**:
- The Next.js Admin and Laravel Admin each maintain separate Supabase-backed
  sessions. Approve a single identity/session/MFA, password-reset, invitation,
  token-delivery and role-transition contract before implementing account
  migration or connecting the Admin surfaces to MySQL.
- Decide which Admin surface remains the supported interface and define its
  Laravel API contract; the repository contains both a Next.js Admin and a
  Laravel Blade Admin.
- Android application source (`android/app/src`) and the nested public website
  source are absent. Their Supabase callsites and behavior cannot be migrated
  from this checkout.
- No worker source directory is available. Scan-job, retry/lease, provider and
  notification parity cannot be claimed from schema alone.
- Production database backup, migration approval, durable storage and live
  cutover remain separate release gates.

The local schema work and disposable MariaDB evidence remain valid; they do
not make the current Admin/API runtime fully MySQL-backed. Do not deploy the
partial slice or perform hosted migrations while the user-selected full
replatform remains incomplete.

## Open Questions & Questionnaire

- [x] Q: What should replace Supabase Storage for files used by the app? →
  A: Laravel private filesystem; local/private app storage only, with MySQL
  metadata/references as needed. Do not use MySQL binary columns or Supabase
  Storage. Durable production storage remains unresolved and out of scope
  pending later approval.

## Deferred Release Gates

The source integrations remain incomplete until their planned tasks are
implemented and focused checks pass. Schema creation alone is not Supabase
removal. Before any production cutover, separately approve identity transition,
durable file storage, data handling, provider settings, and deployment steps.

## Execution Update — Task 001

**Status**: Schema implemented for the currently available, source-evidenced
Laravel/Admin/Edge Function flows; static validation and disposable MariaDB
11.8 runtime migration passed. This is not a production release sign-off.

- New migrations: `laravel/database/migrations/2026_12_11_210000_extend_users_for_cyvora_identity.php`
  and `laravel/database/migrations/2026_12_11_210100_create_cyvora_replatform_schema.php`;
  a separate public-submission migration adds feedback and security-report
  persistence. The schema now includes 43 domain tables across those two
  migrations. Laravel's existing `users`,
  `password_reset_tokens`, `sessions`, `cache`, `cache_locks`, `jobs`,
  `job_batches`, and `failed_jobs` migrations remain authoritative for those
  framework tables.
- User foreign keys target Laravel's unsigned bigint `users.id`; source-domain
  UUID keys remain UUIDs and must be generated by application services. No
  Supabase identities or rows were imported. Existing accounts still require
  the planned reset/invitation and MFA re-enrollment workflow.
- Additive uniqueness guards preserve one pending family invite per normalized
  family/email, one pending user export/deletion request, and one open admin
  deletion request per target. The family invite column stores only the token
  hash. File bytes are not represented in MySQL.
- Source discovery confirmed `android/app/src` and the nested `website/`
  repository are absent (zero tracked Android files). Tables for their
  uninspectable client-only flows were not guessed into the schema.
- The main schema has static PHPUnit coverage; public submission routes also
  have Laravel feature tests that ran migrations against disposable in-memory
  SQLite. The complete six-migration set also ran successfully against a
  disposable MariaDB 11.8 instance, creating 52 base tables. This is not a
  hosted database migration or production release sign-off. No data copy,
  provider access, or hosted service startup was performed.
- RLS policies, PostgreSQL triggers/RPCs, auth transition, endpoint rewrites,
  rate-limit behavior, private-file endpoints, and runtime parity remain
  application work in later tasks. This schema does not claim their migration
  or Supabase removal.

## Execution Update — Task 003 (Partial; Blocked)

**Status**: Partial implementation only. Added a stateless Laravel
`ScamPatternAnalyzer` port of the deterministic message/URL scoring rules, with
isolated unit tests. The assigned API, family invitation, scam-intelligence
persistence/RPC, and worker behavior is **not complete**.

- Task 002 remains blocked on the architect-approved Laravel/Next.js session,
  MFA, invitation, and token-delivery contract. Since the Supabase API and
  invitation functions require authenticated user/MFA validation, no protected
  Laravel routes or guessed auth bridge were introduced.
- The completed schema does not support the async scan RPC contract: `scan_jobs`
  has a required `scan_id` and lacks the RPC's `user_id`, request payload and
  fingerprint, idempotency, lease/retry/result fields. `background_jobs` and
  `background_job_attempts` are also absent. The DBA was notified; no queue
  semantics were invented around the framework `jobs` table.
- Worker and scam-intelligence parity also depends on provider-backed analysis,
  FCM delivery, atomic quota/idempotency and cleanup operations. Provider or
  hosted-worker activity is out of scope; those actions remain deferred.
- Validation: PHP lint passed for the new service/test; `php vendor/bin/phpunit
  tests/Unit` passed 12 tests (125 assertions); Laravel Pint check passed. No app
  boot, endpoint startup, SQL/Artisan, database/provider access,
  environment/credential read, email, or hosted job was used. Endpoint/runtime
  parity and MySQL compatibility are not claimed.
- Detailed scope, source mapping, and blockers: `.github/modernize/rearchitecture/artifacts/003-transform-supabase-api-functions-and-worker-backend.md`.

This partial service does not constitute API, invitation, RPC, worker, client,
or Supabase-removal parity.

## Execution Update — Public Submissions (Partial)

Added Laravel health, feedback, and security submission/status endpoints backed
by the new `website_feedback_submissions` and `website_security_reports`
tables. The endpoints validate strict input shapes, store only hashed source
IP values, and expose status fields without returning submitted content or
contact information. Eight focused Laravel feature tests pass using the
disposable SQLite test database.

This restores the backend contract only. The nested public website source and
its callers remain unavailable; no public-site integration is claimed. The
Laravel migrations passed against disposable MariaDB 11.8, but no hosted
database has been migrated. Admin authentication, Admin data access, and the
remaining API/worker behavior are still Supabase-backed or incomplete.

## Execution Update — Task 005 (Backend Partial; Caller Blocked)

**Status**: Added a Laravel public API slice for health, feedback, and security
submission/status backed by `website_feedback_submissions` and
`website_security_reports`. Contact details are stored only under the consent
rules implemented by the endpoint, source IPs are hashed, and status responses
omit submission content and contact details. The nested public website
repository remains absent, so its client callers cannot be migrated.

- Task 004 remains blocked: the Admin Laravel/Next.js session/MFA bridge and
  JSON API contract are not approved, and required protected routes/services
  are incomplete. Task 002 remains blocked on the auth/session/MFA/invitation
  contract. Task 003 is partial and provides no protected API, RPC, or worker
  implementation.
- `website_submission_notifications` remains excluded because no available
  source callsite establishes its behavior. Stale generated `admin/.next`
  references to public routes are not treated as source or contract evidence.
- Focused Laravel feature tests passed (8 tests, 30 assertions); the full
  Laravel suite passed (49 tests, 289 assertions), using disposable
  in-memory SQLite. All six migrations also passed on disposable MariaDB 11.8,
  creating 52 base tables; hosted-database migration remains unperformed.
- Earlier `npm.cmd test` passed 2 files/5 tests, while `npm.cmd run typecheck`
  failed on stale generated route references and a missing
  `@supabase/supabase-js` module. These checks do not validate or invalidate the
  new Laravel backend slice.
- No environment file or credential was read; no hosted database, external
  provider, deployment, email, or hosted service was contacted.

## Execution Update — Task 006 (Blocked)

**Status**: No Android application source is available to transform. Static
verification found zero tracked files under `android/` and no
`android/app/src` directory. No Android Auth, PostgREST, Functions, Storage,
repository, or encrypted-session callsite was inspected or changed.

- Task 006 also depends on task 005, which remains blocked. Task 002's
  architect-approved authentication/session/MFA/API contract is not available;
  task 003 remains partial and supplies no protected API or private-file
  endpoints. No API paths or session behavior were guessed.
- No environment/credential read, hosted provider, database, SQL/Artisan,
  deployment, or application startup occurred.
- **Validation**: PowerShell static source-availability checks passed (2/2:
  no tracked Android files; `android/app/src` absent). No Android build or test
  suite was available. No endpoint/runtime verification was applicable.
- Detailed evidence and blockers:
  `.github/modernize/rearchitecture/artifacts/006-transform-android-supabase-call-sites-backend.md`.

Task 006 is **blocked before implementation** and does not establish Android
callsite migration, encrypted-session compatibility, or Supabase removal.
