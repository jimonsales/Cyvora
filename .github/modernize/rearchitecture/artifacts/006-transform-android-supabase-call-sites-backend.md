# 006 — Android Supabase Call Sites: Blocked

## Status

**Blocked before implementation.** No Android application source is tracked;
`android/app/src` is absent. No Supabase callsite, encrypted-session behavior,
or client contract could be inspected, and no application code was changed.

## Upstream Artifacts Consumed

- `.github/modernize/supabase-mysql-replatform/plan.md` — Laravel/MySQL target,
  private local file boundary, and prohibited provider/database/environment
  operations.
- `.github/modernize/supabase-mysql-replatform/.metadata/tasks.json#006` —
  required Android callsite scope, Laravel API/private-file target, and
  encrypted-session preservation requirement.
- `.github/modernize/supabase-mysql-replatform/checkpoints/tasks-to-impl.yaml#tasks[006]` —
  prior task state identifying the missing Android source.
- `.github/modernize/rearchitecture/board.md` — task 005 dependency and
  current task 002/003/004/005 blocker state.
- `.github/modernize/rearchitecture/artifacts/002-transform-laravel-auth-and-account-lifecycle-backend.md#Exact Blockers` —
  missing approved session/API and MFA/token contracts.
- `.github/modernize/rearchitecture/artifacts/003-transform-supabase-api-functions-and-worker-backend.md#Exact Blockers` —
  task 003 provides no protected API, invitation, RPC, or worker parity.
- `.github/modernize/rearchitecture/artifacts/005-transform-public-website-database-callers-backend.md#Exact Blockers` —
  task 005 is blocked and is an explicit task 006 prerequisite.

## Evidence Mapping

- `tasks.json#006.requirements` → no available Android repository interfaces,
  Auth/PostgREST/Functions/Storage callsites, or session implementation to
  transform; no replacements were guessed.
- `plan.md#Scope and Constraints` → no environment/credential read, database,
  provider, SQL/Artisan, deployment, or file-storage operation was performed.
- `git ls-files android` and `Test-Path android/app/src` → zero tracked Android
  files and absent app source directory; Android build/test parity cannot be
  assessed.
- `002...backend.md#Exact Blockers` and `003...backend.md#Exact Blockers` →
  Laravel session/auth and protected API contracts needed by Android are not
  approved or implemented.
- `005...backend.md#Exact Blockers` → the declared task dependency remains
  blocked; task 006 cannot claim the prerequisite phase complete.

## Exact Blockers

1. **Android source unavailable:** `git ls-files android` returns no tracked
   files, and `android/app/src` does not exist. The remaining Android directory
   does not expose application source to inspect. Auth, profile, preferences,
   scan, family, avatar, and encrypted-session behavior therefore cannot be
   traced.
2. **Laravel auth/API contract unavailable:** task 002 remains blocked on the
   architect-approved session/MFA/invitation/API contract. Task 003 is partial
   and does not provide protected API routes or file endpoints. Retargeting
   hypothetical callsites to invented endpoints could break authentication or
   authorization.
3. **Declared prerequisite blocked:** task 006 depends on task 005, which
   remains blocked; its public website callers and prerequisites are not
   complete.

No Supabase callsite, encrypted session compatibility, or endpoint migration
is claimed. No runtime endpoint verification was applicable because no
endpoint was implemented.

## Test Results

- Command: PowerShell static verification using `git ls-files android`,
  `Test-Path android/app/src`, and branch/report/checkpoint/worktree assertions.
- Passed: 10 assertions (including the 2 source-availability checks).
- Failed: 0.
- Skipped: 0.
- Failure details: none in the final run. A preliminary plan-heading assertion
  used a Unicode matcher that falsely reported the already-written update as
  missing; the matcher was corrected and the complete verification then
  passed. These checks confirm the source-availability blocker; no Android
  unit, instrumentation, or build tests were available to run.
- No environment/credential read, hosted provider, database, SQL/Artisan,
  deployment, application startup, or storage operation was performed.

## Files Changed

- `.github/modernize/rearchitecture/artifacts/006-transform-android-supabase-call-sites-backend.md` —
  blocker evidence and verification record.
- `.github/modernize/supabase-mysql-replatform/plan.md` —
  task 006 execution status.
- `.github/modernize/supabase-mysql-replatform/checkpoints/tasks-to-impl.yaml` —
  task status and blocker trace.
- `.github/modernize/rearchitecture/team/backend/log.md` — session learnings.
- `.github/modernize/rearchitecture/learnings/backend/android-source-availability.md` —
  reusable source-availability finding.
- No files under `android/` were changed.
