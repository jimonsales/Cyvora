# 005 — Public Website Database Callers: Blocked

## Status

**Blocked before implementation.** The nested `website/` repository is absent,
and the available `admin/src/app` route tree contains no public feedback or
public security submission handler. No application source files were changed.

## Upstream Artifacts Consumed

- `.github/modernize/supabase-mysql-replatform/plan.md` — public-website absence,
  Laravel/MySQL target, and static-only/no-provider constraints.
- `.github/modernize/supabase-mysql-replatform/.metadata/tasks.json#005` —
  nested website absence, public proxy intent, and downstream task dependencies.
- `.github/modernize/rearchitecture/board.md` — exact task 004 blocker and task
  002/003 prerequisite state.
- `.github/modernize/rearchitecture/artifacts/001-transform-evidence-based-laravel-mysql-schema-dba.md#Excluded Candidates` —
  evidence that website-only tables have no available source/callsite.
- `.github/modernize/rearchitecture/artifacts/003-transform-supabase-api-functions-and-worker-backend.md#Exact Blockers` —
  task 003 partial state and missing routes/RPC/worker prerequisites.

## Evidence Mapping

- `tasks.json#005.requirements` → no nested `website/` source exists, so no
  website caller could be traced or migrated.
- `plan.md#Scope and Constraints` → no environment, credential, provider,
  database, SQL/Artisan, email, deployment, or historical-migration operation
  was performed.
- `001 ... dba.md#Excluded Candidates` →
  `website_feedback_submissions`, `website_security_reports`, and
  `website_submission_notifications` were excluded rather than inferred.
- `board.md#Task 004 blocker` → task 004 was blocked before source edits on the
  missing Laravel/Next.js session-MFA bridge and JSON API contract.
- Admin route inventory → only auth and administrator API route handlers are
  present; no public feedback or public security route is implemented in
  `admin/src/app`.

## Source/Proxy Findings

- No `website/` directory or nested repository exists.
- `admin/src/app/api/auth/[action]/route.ts` is an administrator auth BFF.
- `admin/src/app/api/admin/[...path]/route.ts` is an administrator mutation
  proxy and remains blocked by task 004/auth/API prerequisites.
- Stale generated Next.js types reference missing public paths:
  `/invitations/accept`, `/api/public/control-plane`, `/api/public/feedback`,
  `/api/public/health`, and `/api/public/security`. These are build artifacts,
  not evidence that source handlers exist.
- No public validation, privacy, rate-limit, or upstream-error behavior could
  be verified or changed without the missing source and proxy contract.

## Exact Blockers

1. **Absent website source:** the nested public website repository is absent,
   so direct Supabase callsites cannot be traced or migrated.
2. **Task 004 is blocked:** no approved Admin Laravel/Next.js session/MFA bridge
   or JSON API contract; required Laravel routes/schema/services are incomplete.
3. **Task 002 is blocked:** shared auth/session, MFA, invitation, and token
   delivery contracts remain architect-owned.
4. **Task 003 is partial only:** deterministic scam scoring is implemented,
   but protected API, invitation, RPC, and worker behavior is not.
5. **No public handler source exists:** no existing Next.js public
   feedback/security handler could be safely redirected to a Laravel route.

## Test Results

- Command: `npm.cmd test`
- Passed: 2 test files; 5 tests
- Failed: 0
- Skipped: 0
- Failure details: none.
- Command: `npm.cmd run typecheck`
- Passed: 0
- Failed: 1 static typecheck invocation
- Skipped: 0
- Failure details: stale/generated missing public route modules
  (`invitations/accept`, public control-plane, feedback, health, and security)
  and missing `@supabase/supabase-js` module. No source route or package
  implementation was altered for this blocker.
- No environment/credential read, database/provider connection, SQL/Artisan
  operation, email, server startup, deployment, or historical migration was
  performed.

## Files Changed

- None in `admin/` or `laravel/`.
- Updated the task 005 plan report and task checkpoint/report records listed
  in this workspace.

## Release Note

Task 005 is **not implemented and must not be reported as migrated**. Public
website callsite removal remains blocked until the nested source is restored
and task 002/003/004 backend prerequisites provide an approved Laravel proxy
contract.
