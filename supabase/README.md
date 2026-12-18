# Supabase backend

Cyvora uses Supabase Auth, PostgreSQL, Row-Level Security, and Edge Functions.
The Flutter regular-user client was removed on 2026-12-03; this directory
contains the backend migrations, functions, worker, and test suites.
Synchronous message/URL/screenshot analysis continues to use
`scam-intelligence`. The `cyvora-api` `create_scan`, `get_scan_job`, and
`cancel_scan` actions now use a service-only asynchronous `scan_jobs` lifecycle;
the background worker dispatches `full_scan` jobs to the internal
`scam-intelligence` processing path. This lifecycle was validated with local
database and contract tests, but has not been deployed or verified end-to-end
against a hosted worker.

## Local setup and secrets

The Supabase CLI is not installed globally; `npx.cmd --yes supabase@latest`
was used for local verification. Another local Supabase project occupied the
default database port, so verification used a temporary project ID and
alternate local ports; that other stack was left untouched. Follow the
[isolated local setup](../docs/SUPABASE_LOCAL_SETUP.md) when preparing a
separate local environment.

[`supabase/.env.example`](.env.example) lists optional provider variable names
with empty values. It is a reference only: do not put real keys in this file,
client configuration, Git, chat, or test fixtures. Configure Edge Function
secrets through the Supabase Dashboard or an authenticated CLI session. Keep
`SUPABASE_SERVICE_ROLE_KEY` server-side; never include it in client builds.
Any future client must use only the project URL and publishable/anon key.

The branded Supabase Auth invitation email is in
[`templates/invite.html`](templates/invite.html) and is selected by
[`config.toml`](config.toml) for local Auth. For hosted Auth, copy the HTML into
Authentication > Email Templates > Invite user in the Supabase Dashboard. Keep
the `{{ .ConfirmationURL }}` placeholder intact, and configure the Site URL and
redirect allowlist separately to point invite links at the password setup page.

AI providers remain disabled unless explicitly selected with a provider order,
model ID, API key, and enabled flag. Configure up to five providers in order:
Gemini can be primary, with up to four configured providers tried when it is
unavailable or quota-limited. Verify current model availability, account terms,
and pricing before enabling a provider. Ollama is intentionally excluded.
AI calls also fail closed unless positive global, per-user, and per-provider
daily request limits are configured (up to 100,000 per limit). These are
request-count limits, not currency/billing caps; configure provider-side spend
controls separately. The guardrail migration must be applied to an approved
staging environment before enabling budgeted AI.

See [provider and capability status](PROVIDER_STATUS.md) for what is mocked,
configured, or still unverified, and
[trusted intelligence](TRUSTED_INTELLIGENCE.md) for the reviewed-example
workflow.

## Tests

Run database tests only in a disposable isolated project. The worker migration
requires Vault credentials, so the isolated workflow copies dummy test
fixtures into that temporary migration set and unschedules the test worker.
Follow the [isolated local setup](../docs/SUPABASE_LOCAL_SETUP.md) rather than
running `db reset` against the repository's configured local project.

```powershell
node --experimental-strip-types --test supabase/tests/*.test.mjs

npx.cmd --yes deno@2.9.6 check supabase/functions/family-invitations/index.ts supabase/functions/cyvora-api/index.ts supabase/functions/scam-intelligence/index.ts
```

The current worktree passes 137 Supabase Node tests, the worker syntax check,
and the Deno Edge Function type-check. A clean replay of all 42 production
migrations in an isolated local project passed all 172 pgTAP assertions across
six SQL test files. The local catalog check found
RLS enabled on all 110 public tables. Scan-job database coverage includes
idempotency, ownership, cancellation, retries, expired-lease recovery, and
result persistence, but does not exercise the worker-to-Edge runtime path.
Other tests cover write quotas, request deduplication, device caps, admin view
privileges, and admin MFA policy predicates. These use synthetic local
identities and do not verify hosted gateway behavior or live providers.

Run the Node and worker checks from the repository root:

```powershell
node --experimental-strip-types --test supabase/tests/*.test.mjs
node --check supabase/worker/background-worker.mjs
npx.cmd --yes deno check supabase/functions/family-invitations/index.ts supabase/functions/cyvora-api/index.ts supabase/functions/scam-intelligence/index.ts
```

The GitHub Actions workflow runs the Node/worker checks, Edge Function
type-check, Laravel tests, and isolated Supabase database tests. The Deno
type-check and database migrations/pgTAP tests have passed locally; use only a
disposable local or isolated staging project and never production credentials
for automated tests.

## Database and function deployment

Do not run `supabase db push` or deploy functions against production as part of
local development or CI. Review migration history and the target project
carefully, and validate changes in an isolated staging project first. A
production migration or secret change requires explicit authorization and an
independently reviewed deployment plan. No production migration or function
deployment was performed in this audit.

See the authoritative [production-readiness report](../docs/CYVORA_PRODUCTION_READINESS.md)
and [backend security audit](../docs/CYVORA_BACKEND_SECURITY_AUDIT.md), plus
[test evidence](../docs/CYVORA_BACKEND_TEST_RESULTS.md), for current status.
Earlier Flutter audit reports and staging records are historical and
superseded for current architecture; preserve them as evidence of prior work.
