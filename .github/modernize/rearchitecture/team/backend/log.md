## [003-transform-supabase-api-functions-and-worker] Ported local scam rules; API/worker work blocked
- Codebase/domain discoveries: The deterministic `scam-patterns.ts` analyzer is used by scam-intelligence and trusted-intelligence. The authenticated API/invitation handlers require Supabase JWT/MFA semantics; async scan worker RPCs depend on schema not present in the DBA migration.
- Wrong assumptions and corrections: Task 003 cannot be completed against the current schema or task 002 contract without guessing authentication, idempotency, quota, or queue design. A static analyzer slice is useful but is not endpoint or worker parity.
- Debugging dead-ends and what actually worked: Initial lint/test invocation used the repository root instead of `laravel/`; rerunning from the Laravel application root worked. An invalid-URL test expected `review`, but the source scoring threshold makes a single-point invalid-URL finding `low`; the test was corrected to preserve source behavior.
- Techniques/patterns worth reusing: Keep deterministic classification in a pure PSR-4 service, separate from database/provider orchestration; use standalone PHPUnit unit tests to avoid Laravel boot and database access under this plan's restrictions.
- Learnings consumed: [dba/laravel-user-id-mapping]

## [005-transform-public-website-database-callers] Public website source absent; task remains blocked
- Codebase/domain discoveries: The nested `website/` repository is absent. Available `admin/src/app` routes contain auth and administrator handlers only; no public feedback/security submission handler was found.
- Wrong assumptions and corrections: Stale `.next/types/validator.ts` references to missing public route modules do not prove that public handler source exists or that `/api/public/*` proxies are implemented.
- Debugging dead-ends and what actually worked: Static route and source searches established the absent source/blockers. `npm.cmd test` passed 5 tests; `npm.cmd run typecheck` exposed stale missing public-route modules and a missing Supabase package module.
- Techniques/patterns worth reusing: Do not infer website-only tables or handlers from plan/metadata names when no source callsite exists. Keep blocker evidence separate from application edits.
- Learnings consumed: [backend/deterministic-scam-analysis-service]

## [006-transform-android-supabase-call-sites] Android source absent; task remains blocked
- Codebase/domain discoveries: `git ls-files android` returns zero paths and `android/app/src` is absent; the Android application callsites and encrypted-session implementation cannot be inspected.
- Wrong assumptions and corrections: Do not infer Supabase callsite paths, Laravel endpoint shapes, or session compatibility from task descriptions alone; tasks 002/003 do not provide approved protected API or private-file contracts.
- Debugging dead-ends and what actually worked: Static availability checks established the exact source blocker without inspecting ignored build caches or touching Android files.
- Techniques/patterns worth reusing: Report absent source separately from backend contract and prerequisite blockers; do not create speculative client code.
- Learnings consumed: [backend/public-source-and-prerequisite-blockers, backend/deterministic-scam-analysis-service, dba/laravel-user-id-mapping]
