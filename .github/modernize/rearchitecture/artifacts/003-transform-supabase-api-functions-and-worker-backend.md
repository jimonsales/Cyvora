# 003 — Supabase API, Functions, and Worker: Partial, Blocked

## Status

**Partial implementation; full task remains blocked.** Added and tested a deterministic, side-effect-free Laravel scam-pattern analyzer based on the source rules. No Laravel API routes, user-authenticated actions, family-invitation endpoints, database RPC equivalents, or worker lifecycle were added because their required auth design/schema/provider boundaries are not available or approved.

## Upstream Artifacts Consumed

- `.github/modernize/supabase-mysql-replatform/plan.md` — target backend and no-provider/database/Artisan constraints.
- `.github/modernize/supabase-mysql-replatform/.metadata/tasks.json#003` — task scope, preserved contracts, and implementation evidence requirements.
- `.github/modernize/rearchitecture/artifacts/001-transform-evidence-based-laravel-mysql-schema-dba.md` — schema inventory and user-identity mapping.
- `.github/modernize/rearchitecture/artifacts/002-transform-laravel-auth-and-account-lifecycle-backend.md#Exact Blockers` — unapproved session/MFA/invitation bridge and token handoff.

## Evidence Mapping

- `tasks.json#003.requirements` → `laravel/app/Services/ScamIntelligence/ScamPatternAnalyzer.php` ports deterministic message/URL patterns, weighted findings, risk bands, and response fields from `supabase/functions/scam-intelligence/scam-patterns.ts`; `laravel/tests/Unit/ScamPatternAnalyzerTest.php` verifies representative behavior.
- `plan.md#Scope and Constraints` → no database, SQL/Artisan, provider, hosted-worker, provisioning, environment, or credential operations were performed.
- `001-transform-evidence-based-laravel-mysql-schema-dba.md#Table Inventory` plus `laravel/database/migrations/2026_12_11_210100_create_cyvora_replatform_schema.php#scan_jobs` → the available schema has only the legacy `scan_jobs` shape with required `scan_id`; async RPCs require user ownership, nullable scan linkage, request payload/fingerprint, idempotency, lease/retry fields, and `background_jobs`/`background_job_attempts` tables that are absent.
- `002-transform-laravel-auth-and-account-lifecycle-backend.md#Exact Blockers` plus `supabase/tests/cyvora-api.test.mjs` and `supabase/tests/family-invitation-quota.test.mjs` → source actions require verified user identity and MFA; invitation acceptance/send also rely on architect-unapproved storage, token-delivery, and cross-application session contracts. No replacement authentication behavior is assumed.

## Implemented

- Added `App\Services\ScamIntelligence\ScamPatternAnalyzer`, a stateless PSR-4 service with no database, network, provider, or file effects.
- Preserved supported input types (`message`, `url`), source rule labels/categories/weights, configurable rule disable/weight overrides, risk levels, guidance, and `bantai-rules-1` version.
- Added isolated PHPUnit coverage for positive detection, official HTTPS domains, rule overrides, negated credential requests, malformed URLs, and unsupported input types.

## Exact Blockers / Deferred Scope

1. **Authentication and MFA:** Task 002 remains blocked. `cyvora-api` and `family-invitations` validate Supabase bearer sessions and MFA before acting. No architect-approved Laravel/Next.js session bridge, API auth contract, MFA enforcement, or identity transition exists. Protected routes cannot safely be exposed or have their auth behavior guessed.
2. **Family invitations:** Send/revoke/accept require the blocked auth contract, and acceptance requires verified-email semantics plus one-time invitation token storage/delivery. The existing schema stores only a hashed family token and does not define the broader handoff contract. No invitation action is claimed.
3. **Async scan/RPC schema gap:** `scan_jobs` lacks the source-required fields (`user_id`, `request_payload`, `request_fingerprint`, `idempotency_key`, lease/retry/result fields) and its `scan_id` is non-null; `background_jobs` and `background_job_attempts` are not in the completed schema. A schema-owner change and static evidence are required before translating enqueue/status/cancel, quota, attempts, lease, or reconciliation semantics.
4. **Worker/provider boundary:** Source worker dispatch includes FCM delivery, scam-intelligence provider calls, and cleanup RPCs. Provider access and hosted jobs are explicitly out of scope; cleanup dependencies such as threat lookup cache are not represented in the current schema. No worker parity is claimed.
5. **Scam-intelligence routes/RPCs:** Submit/report/review/dataset and analysis routes require authenticated roles, persistence, quota, atomic reservation, or AI/network provider behavior. Only the deterministic local classification rules were portable without those unresolved dependencies.
6. **Endpoint verification:** No root `api-test.sh`, `api-check.sh`, `smoke.sh`, `health-check.sh`, or `test-api.sh` contract script exists. No endpoint was added, and no Laravel server was started; runtime route behavior is not verified.

## Test Results

- Command: `php -l app/Services/ScamIntelligence/ScamPatternAnalyzer.php; php -l tests/Unit/ScamPatternAnalyzerTest.php; php vendor/bin/phpunit tests/Unit`
- Passed: 12 unit tests (125 assertions); 2 PHP syntax checks
- Failed: 0
- Skipped: 0
- Failure details: none. Tests ran from `laravel/`; all unit tests are standalone/static and did not boot Laravel or access a database.
- Formatting: `php vendor/bin/pint --test app/Services/ScamIntelligence/ScamPatternAnalyzer.php tests/Unit/ScamPatternAnalyzerTest.php` — passed.
- No SQL, Artisan command, DB/provider connection, environment/credential read, external email, queue worker, or hosted job was executed.

## Upstream Notices

- DBA was notified that the schema prerequisite is missing fields/tables required by source async scan RPCs and the worker.
- Coordinator was notified that full task parity is blocked by task 002, the queue schema gap, and explicit provider/hosted-job constraints.

## Release Note

This partial code slice does **not** migrate Supabase APIs, family invitations, RPCs, queues, workers, client callsites, or provider behavior and does **not** establish Supabase removal or MySQL runtime parity.
