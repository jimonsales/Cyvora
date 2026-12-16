## [001-transform-evidence-based-laravel-mysql-schema] Added evidence-backed Laravel schema
- Codebase/domain discoveries: Laravel is a clean skeleton with only framework migrations; Admin is Next.js and current backend control-plane paths still call Supabase. Edge Function and PostgreSQL migration sources establish the available schema requirements.
- Wrong assumptions and corrections: Existing coordinator batch report claimed a website-submission migration and tests that do not exist on this worktree; verified actual files and replaced claims with static evidence.
- Debugging dead-ends and what actually worked: `android/app/src` is absent and `git ls-files android` returns no files; do not treat generated Gradle build output as application source. Static PHP lint plus a vanilla PHPUnit test avoided Laravel boot, environment loading, SQL, and database access.
- Techniques/patterns worth reusing: Keep Laravel bigint user identities separate from UUID domain identifiers, use source-backed foreign keys, and model partial uniqueness with nullable generated columns only when the target MySQL version is confirmed.
- Learnings consumed: [none]
