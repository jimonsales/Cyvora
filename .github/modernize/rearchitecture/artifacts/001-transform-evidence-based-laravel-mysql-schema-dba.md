# 001 — Evidence-Based Laravel/MySQL Schema

## Summary

Added two schema migrations for 41 source-backed application tables and Laravel user metadata, plus a migration for two public-submission tables. Laravel's existing framework migrations remain responsible for `users`, password resets, sessions, cache, and queue tables. Static checks and SQLite-backed Laravel tests pass; no MySQL database was accessed and no migration was run against MySQL.

## Upstream Artifacts Consumed

- `.github/modernize/supabase-mysql-replatform/plan.md` — canonical root Laravel/MySQL target, allowed scope, and no-live-data/no-provider constraints.
- `.github/modernize/supabase-mysql-replatform/.metadata/tasks.json#001` — source-discovery requirements, candidate entities, and required exclusions.

## Evidence Mapping

- `plan.md#Scope and Constraints` → two additive migrations and static test; MySQL remains canonical, and no hosted data or file bytes are copied into schema.
- `tasks.json#001.requirements` → each selected table is listed with its owning migration and source evidence below; candidates without current code evidence or unavailable source are excluded with reasons.

## Source Anchors

- `supabase/functions/cyvora-api/index.ts`: dashboard/profile/device/scan/alert/incident/privacy/family/consent actions.
- `supabase/functions/family-invitations/index.ts`: role-based send/revoke invitation actions and hashed-token flow.
- `supabase/functions/scam-intelligence/index.ts`: scan persistence, community indicators, example review, dataset activation, intelligence audit, and idempotency.
- `admin/src/components/dashboard-page.tsx`, `admin/src/components/section-page.tsx`, `admin/src/lib/admin/rest.ts`: Admin's dashboard/user/family/scan/report/provider/security data views.
- `laravel/app/Services/SupabaseAdminRepository.php`, `laravel/app/Http/Controllers/Admin/ManagementController.php`, and Laravel feature tests: current control-plane audit and account-deletion behavior.
- `laravel/app/Http/Controllers/Api/PublicSubmissionController.php` and `laravel/tests/Feature/PublicSubmissionApiTest.php`: health, feedback, and security submission/status behavior.
- PostgreSQL source DDL: `supabase/migrations/202606120001_dashboard_mvp.sql`, `202611120001_user_privacy_settings.sql`, `202611120005_threat_intelligence.sql`, `202611130001_unified_analysis.sql`, `202611130002_verdict_confidence_evidence.sql`, `202611130003_independent_analysis.sql`, `202611150003_trusted_scam_intelligence.sql`, `202611170002_ai_provider_guardrails.sql`, `202611170003_ai_request_dedup_cooldowns.sql`, `202611170005_notification_scan_idempotency.sql`, `202611230002_super_admin_panel.sql`, `202611230004_backend_hardening.sql`, `202612020001_mvp_database_architecture.sql`, `202612020006_family_roles_guardian_management.sql`, and `202612020008_write_action_limits.sql`.

## Table Inventory

| Tables | Owning migration | Evidence |
|---|---|---|
| `profiles`, `families`, `family_members`, `family_invites`, `scan_records`, `scam_reports` | `laravel/database/migrations/2026_12_11_210100_create_cyvora_replatform_schema.php` | `202606120001_dashboard_mvp.sql`; Edge Function family and scan/report callsites; Admin family/scan/report queries |
| `user_settings` | same | `202611120001_user_privacy_settings.sql`; `cyvora-api/index.ts#get_dashboard` |
| `user_security_settings`, `user_devices`, `scans`, `scan_modules`, `scan_recommendations`, `scan_jobs`, `scan_job_attempts`, `family_consents`, `security_alerts`, `notification_devices`, `incidents`, `privacy_consents`, `data_export_requests`, `data_deletion_requests` | same | `202612020001_mvp_database_architecture.sql`; `cyvora-api/index.ts` actions; full-scan job RPC references |
| `threat_scan_results`, `analysis_audit_logs`, `scam_patterns` | same | `202611120005_threat_intelligence.sql`; `202611130001_unified_analysis.sql`; `202611130003_independent_analysis.sql`; scam-intelligence scan RPCs and table reads |
| `analysis_module_results`, `local_threat_indicators`, `community_threat_reports` | same | `202611130003_independent_analysis.sql`; operational metrics view source; scam-intelligence indicator lookups/reports |
| `example_submissions`, `example_verifications`, `dataset_versions`, `trusted_training_examples`, `intelligence_audit_logs` | same | `202611150003_trusted_scam_intelligence.sql`; scam-intelligence review/dataset calls; Admin dataset/audit readers |
| `admin_audit_logs`, `admin_account_deletion_requests` | same | `202611230002_super_admin_panel.sql`; Admin/Laravel control-plane callers and tests |
| `ai_global_daily_usage`, `ai_user_daily_usage`, `ai_provider_daily_usage`, `ai_provider_runtime_state` | same | `202611170002_ai_provider_guardrails.sql`; scam-intelligence guardrail RPCs; Admin usage/provider views |
| `ai_request_deduplication`, `ai_provider_attempt_leases` | same | `202611170003_ai_request_dedup_cooldowns.sql`; scam-intelligence request/provider reservation behavior |
| `notification_scan_idempotency` | same | `202611170005_notification_scan_idempotency.sql`; scam-intelligence reservation/release RPCs |
| `admin_role`, `is_suspended`, `banned_until`, `last_sign_in_at` columns on `users` | `laravel/database/migrations/2026_12_11_210000_extend_users_for_cyvora_identity.php` | Existing Laravel User model plus Admin directory fields/filters |
| `website_feedback_submissions`, `website_security_reports` | `laravel/database/migrations/2026_12_11_194339_create_website_public_submissions_tables.php` | Laravel public-submission controller and feature tests; public-site caller source remains absent |
| `users`, `password_reset_tokens`, `sessions` | existing `laravel/database/migrations/0001_01_01_000000_create_users_table.php` | Laravel framework auth/session contract; not duplicated |
| `cache`, `cache_locks` | existing `laravel/database/migrations/0001_01_01_000001_create_cache_table.php` | Laravel cache/lock support; not duplicated |
| `jobs`, `job_batches`, `failed_jobs` | existing `laravel/database/migrations/0001_01_01_000002_create_jobs_table.php` | Laravel queue support; not duplicated |

`profiles.user_id` and all user references use Laravel's unsigned bigint `users.id`. Domain UUID primary keys remain UUIDs. Application services must generate those UUIDs. No password, MFA factor secret, or existing Supabase identity was imported.

## Excluded Candidates

- `user_preferences`: defined by the broad Supabase architecture SQL but no callsite was found in the available Admin/Laravel/Edge Function sources; Android source is absent.
- Legacy `alerts` and `alert_reads`: only historical migration/trigger use was found; current API/Admin evidence uses `security_alerts`. PostgreSQL trigger behavior was not guessed into Laravel.
- `detection_feedback`: not consumed by an available active caller; its legacy reporting view is not part of current Admin API reads.
- Broad architecture tables for education, parental controls, family devices/policies, session metadata, unrelated scan enrichment, provider caches/results, and control-plane RBAC catalogs: no current supported caller in available sources; not copied wholesale.
- `website_submission_notifications`: no corresponding current source/callsite found; nested `website/` is absent.
- Separate MFA-secret and Laravel invitation tables: no implemented target auth flow defines their contracts yet. Family invitations are included as source-backed; factor secrets are never copied.

## Design and Compatibility Notes

- Existing Laravel framework tables remain authoritative; the extension migration only adds admin/account directory metadata.
- Generated nullable columns plus unique indexes translate source partial-unique constraints for pending family invitations, pending export/deletion requests, and open admin deletion requests.
- Admin audit/deletion identity references intentionally do not cascade through deletion; the historical IDs remain for audit/request history.
- Private file bytes are not stored. No schema table is invented for absent website or Android-only behavior.
- Public feedback/security endpoints persist consent-aware contact fields and hashed source IPs; status responses omit submitted content and contact information.
- Profile names, account email, invitation email, report/incident descriptions, and deletion reasons are sensitive user data. These migrations do not add masking or field-level encryption; application authorization and approved storage protections remain required.
- MySQL identities use bigint while legacy Supabase auth IDs are UUID. This is an explicit mapping, not a data migration; account reset/invitation and client identity updates remain later tasks.
- RLS, PostgreSQL trigger/RPC behavior, authorization, write-rate limits, profile initialization, family-owner creation, and append-only audit policy are application concerns not implemented by a schema alone.
- `down()` drops the new domain tables and is destructive. It must not be used where those tables contain data.
- The project plan does not pin a MySQL version; generated columns and MySQL-specific index behavior require validation against the approved target version.

## Test Results

- Command: `php -l database/migrations/2026_12_11_210000_extend_users_for_cyvora_identity.php; php -l database/migrations/2026_12_11_210100_create_cyvora_replatform_schema.php; php -l tests/Unit/SchemaMigrationStaticTest.php; php vendor/bin/phpunit tests/Unit/SchemaMigrationStaticTest.php`
- Passed: 5 static PHPUnit tests (105 assertions); 3 PHP syntax checks
- Passed: 8 public API feature tests (30 assertions) and the Laravel suite (49 tests, 289 assertions) against disposable in-memory SQLite.
- Failed: 0
- Skipped: 0
- Failure details: none
- Feature tests booted Laravel and executed migrations against disposable in-memory SQLite. No MySQL database connection or migration, data copy, provider connection, or server deployment was used. No MySQL verification is claimed; local MySQL client/service was absent.

## Remaining Blockers and Risks

- MySQL/MariaDB runtime validation remains required in an approved environment; no local MySQL client or service was available, and this task explicitly forbids connecting or running migrations.
- Android source is absent: `git ls-files android` reports zero tracked files and `android/app/src` does not exist.
- Nested website source is absent: `website/` does not exist. Website-only schema is not inferred.
- Existing user identity and data transition, API/worker behavior, Admin caller conversion, runtime tests, and security review remain later tasks. Schema delivery does not mean Supabase removal.
