# Cyvora Supabase Local Setup

## Historical environment observation — 2026-11-17

Docker Desktop 4.90.0, Engine 29.7.2, Compose 5.5.1, and Ubuntu WSL 2 Docker
integration were verified on this date. Supabase CLI 3.1.0 ran through
`npx.cmd`; it was not globally installed. The CLI status check failed because
the database container was absent at that time. These observations do not
describe the current machine state.

At that time, the configured project ID matched three retained Docker volumes
and a Supabase network. **Do not run `supabase db reset` from the repository's
`supabase` directory**: resetting it may overwrite local database contents.
The Docker host also had less than 1 GB free memory during those diagnostics.
See [the historical environment audit](./DOCKER_ENVIRONMENT_AUDIT.md).

## Prerequisites

- Docker Desktop with the WSL 2 engine running.
- Working Docker Compose plugin.
- Node.js and the `npx.cmd` shim.
- Enough free host memory to run the full Supabase service set.
- A disposable local project ID, not a linked hosted/production target.

The repository's `.temp` state is not copied into the isolated work directory.
The CLI version recorded locally is 3.1.0; CLI 3.2.0 was advertised as
available but was not validated for this project.

## Safe isolated workflow

The worker migration requires three Vault entries before migration replay. For
local database tests, use the dummy values in the test fixtures; never use
hosted credentials. These commands create an isolated Supabase work directory
containing only config, migrations, SQL tests, and templates:

```powershell
# Run from the repository root.
$testRoot = Join-Path $env:TEMP ("cyvora-supabase-test-" + [guid]::NewGuid().ToString("N"))
$supabaseDir = Join-Path $testRoot "supabase"
New-Item -ItemType Directory -Path $supabaseDir -Force | Out-Null
foreach ($name in @("config.toml", "migrations", "tests", "templates", "seed.sql")) {
    Copy-Item ".\supabase\$name" $supabaseDir -Recurse
}
Copy-Item ".\supabase\ci\fixtures\local-worker-vault-secrets.sql" `
    (Join-Path $supabaseDir "migrations\202612020010_ci_worker_vault_secrets.sql")
Copy-Item ".\supabase\ci\fixtures\disable-local-worker-schedule.sql" `
    (Join-Path $supabaseDir "migrations\202612150001_ci_disable_worker_schedule.sql")

# Edit only the copied config.toml: assign a unique project_id and, if the
# default database port is occupied, set [db].port and [db].shadow_port to
# unused ports. Do not copy .temp, .branches, .env files, or real credentials.
npx.cmd --yes supabase@3.1.0 start --workdir $testRoot --exclude gotrue,realtime,storage-api,imgproxy,kong,mailpit,postgrest,postgres-meta,studio,edge-runtime,logflare,vector,supavisor
npx.cmd --yes supabase@3.1.0 db reset --workdir $testRoot
npx.cmd --yes supabase@3.1.0 test db --workdir $testRoot
npx.cmd --yes supabase@3.1.0 stop --workdir $testRoot
```

`db reset` is destructive to the selected **local** database. Run it only
after confirming the copied config has a unique disposable project ID. Never
add `--linked`, and never run against production. The fixture cleanup migration
unschedules the test worker before pgTAP runs. Stopping the stack does not
authorize deleting Docker volumes; preserve them unless the owner explicitly
approves targeted cleanup.

## Current database validation

- There are 42 ordered production migrations in the current repository.
- The migrations require `pg_cron` for retention cleanup.
- The SQL tests are pgTAP suites in `supabase/tests/`; fixtures are wrapped in
  transactions and rolled back.
- On the latest isolated local run, all migrations replayed and 172 pgTAP
  assertions passed. The CI workflow is configured to replay migrations and
  run pgTAP with isolated dummy worker credentials.
- See the [current test results](./CYVORA_BACKEND_TEST_RESULTS.md) for precise
  scope and the limitations of local/CI evidence. Neither verifies a hosted
  project.

After database tests, run the backend application tests from the repository
root:

```powershell
node --experimental-strip-types --test .\supabase\tests\*.test.mjs
node --check .\supabase\worker\background-worker.mjs
Push-Location .\laravel
php artisan test
Pop-Location
```

The current local results are 137 Node tests and 62 Laravel tests (445
assertions). These checks and the isolated database tests do not verify a
hosted project.
