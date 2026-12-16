# Cyvora Architecture Implementation Guide

This index is not the full contract. Do not implement from this file alone;
follow the artifact paths below.

## Global artifacts

- `unit_graph.yaml` — all workers: entrypoints, source evidence, dependencies
  and shared references. Filter to the assigned unit.
- `migration_boundary.yaml` — all workers: `must_rewrite`, `copy_as_is`,
  `legacy_allowed_to_remain` and migration acceptance. Source anchors are not
  rewrite targets.
- `wire_contracts.yaml` — API/CLI workers: filter by `unit`; retain source
  method, path, auth and error behavior. Target route names remain a design
  decision where stated.
- `shared_modules.yaml` — workers touching shared code: filter
  `used_by_units`; use only fields listed in that module's `fields`.
- `cross_unit_state.yaml` — session/auth workers: filter where writer or reader
  matches the assigned unit. Flows with `pairing != matched` require runtime
  confirmation.
- `project-structure.md`, `tech-stack.md`, `data-model.md` — global source
  context; these inventory existing structure, versions and data relationships,
  not target design.
- `seams.yaml` is intentionally absent: no partial protocol bridge has been
  approved. Do not invent bridge routes while the shared identity/API contract
  is unresolved.

For each assigned unit, read its behavior, bindings and decomposition files.
`unit_decomposition.yaml` contains candidates only (`commit: false`); it does
not decide target unit boundaries.

## Implementation Guide

| Unit / external trigger | Required per-unit artifacts |
|---|---|
| `admin-login-page` — `GET /login` | `units/admin-login-page/behavior.yaml`; `units/admin-login-page/bindings.yaml`; `units/admin-login-page/unit_decomposition.yaml` |
| `admin-password-recovery-page` — `GET /forgot-password` | `units/admin-password-recovery-page/behavior.yaml`; `units/admin-password-recovery-page/bindings.yaml`; `units/admin-password-recovery-page/unit_decomposition.yaml` |
| `admin-password-reset-page` — `GET /password/reset` | `units/admin-password-reset-page/behavior.yaml`; `units/admin-password-reset-page/bindings.yaml`; `units/admin-password-reset-page/unit_decomposition.yaml` |
| `admin-dashboard-page` — protected `GET /` | `units/admin-dashboard-page/behavior.yaml`; `units/admin-dashboard-page/bindings.yaml`; `units/admin-dashboard-page/unit_decomposition.yaml` |
| `admin-section-page` — protected `GET /{section}` | `units/admin-section-page/behavior.yaml`; `units/admin-section-page/bindings.yaml`; `units/admin-section-page/unit_decomposition.yaml` |
| `admin-family-detail-page` — protected `GET /families/{familyId}` | `units/admin-family-detail-page/behavior.yaml`; `units/admin-family-detail-page/bindings.yaml`; `units/admin-family-detail-page/unit_decomposition.yaml` |
| `admin-auth-api` — `POST /api/auth/{action}` | `units/admin-auth-api/behavior.yaml`; `units/admin-auth-api/bindings.yaml`; `units/admin-auth-api/unit_decomposition.yaml` |
| `admin-mutation-api` — `POST /api/admin/{...path}` | `units/admin-mutation-api/behavior.yaml`; `units/admin-mutation-api/bindings.yaml`; `units/admin-mutation-api/unit_decomposition.yaml` |
| `laravel-admin-web` — `/admin/*` | `units/laravel-admin-web/behavior.yaml`; `units/laravel-admin-web/bindings.yaml`; `units/laravel-admin-web/unit_decomposition.yaml` |
| `laravel-public-api` — `/api/public/*` | `units/laravel-public-api/behavior.yaml`; `units/laravel-public-api/bindings.yaml`; `units/laravel-public-api/unit_decomposition.yaml` |
| `admin-provisioning-cli` — `php artisan admin:provision` | `units/admin-provisioning-cli/behavior.yaml`; `units/admin-provisioning-cli/bindings.yaml`; `units/admin-provisioning-cli/unit_decomposition.yaml` |
| `supabase-cyvora-api` — `POST /functions/v1/cyvora-api` | `units/supabase-cyvora-api/behavior.yaml`; `units/supabase-cyvora-api/bindings.yaml`; `units/supabase-cyvora-api/unit_decomposition.yaml` |
| `supabase-family-invitations` — `POST /functions/v1/family-invitations` | `units/supabase-family-invitations/behavior.yaml`; `units/supabase-family-invitations/bindings.yaml`; `units/supabase-family-invitations/unit_decomposition.yaml` |
| `supabase-scam-intelligence` — `POST /functions/v1/scam-intelligence` | `units/supabase-scam-intelligence/behavior.yaml`; `units/supabase-scam-intelligence/bindings.yaml`; `units/supabase-scam-intelligence/unit_decomposition.yaml` |

### Completion evidence required

Before marking a unit complete, report the exact artifact paths read, each
implemented `must_preserve` behavior, unresolved/deferred contracts, focused
test/build results and runtime/API evidence where applicable. Do not claim
authentication, API, worker, Android or public website parity based on schema
migration tests alone.

## Unresolved design and source gates

- Select one Admin identity/session/MFA authority and define the cookie/token
  boundary shared by Next.js and Laravel. Today they have separate Supabase
  sessions; they are not interoperable.
- Specify existing-account password reset/invitation, MFA re-enrollment,
  session revocation and administrator-role transition without copying
  passwords or MFA secrets.
- Restore the Android and nested public website sources before changing or
  claiming those callers migrated.
- Locate/restore worker source and define the `scan_jobs`/background-job
  lifecycle before claiming async scan parity. The current MySQL schema does
  not reproduce the source RPC contract.
- Keep hosted DB migration and public-site cutover separate; neither is
  authorized by the local architecture analysis.
