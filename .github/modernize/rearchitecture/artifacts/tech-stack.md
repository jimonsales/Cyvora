# Cyvora Existing Technology Stack

## Runtime and frameworks

| Area | Existing stack | Version requirement/evidence |
|---|---|---|
| Admin UI/API | Next.js App Router, React, TypeScript | Next.js `16.5.0`; React/React DOM `19.3.1`; TypeScript `6.0.3` |
| Admin server auth/data | `@supabase/supabase-js`, `jose`, Zod | Supabase JS `^2.57.0`; Jose `^6.1.0`; Zod `^4.6.7` |
| Laravel application | PHP and Laravel | PHP `^8.3`; Laravel Framework `^13.17` |
| Laravel test/build tooling | PHPUnit, Faker, Mockery, Laravel Pint | PHPUnit `^12.5.12`; Faker `^1.23`; Mockery `^1.6`; Pint `^1.27` |
| Edge Functions | Deno TypeScript and Supabase JS | Functions import `@supabase/supabase-js@2.49.8`; Deno runtime version is not pinned in the inspected configuration |
| Database | Supabase PostgreSQL source; Laravel MySQL target schema | Source DDL uses PostgreSQL-specific RLS, PL/pgSQL, JSONB, arrays, partial indexes and UUIDs; disposable validation used MariaDB 11.8 |

## Build and configuration

- `admin/package.json` requires Node `>=22 <25` and npm `>=10`; scripts include
  Next build/start, ESLint, TypeScript checking and Vitest.
- `admin/tsconfig.json` enables strict type checking, bundler module resolution
  and the `@/*` source alias.
- `admin/next.config.ts` disables the powered-by header and sets
  Permissions-Policy, Referrer-Policy, nosniff and frame-denial headers.
- `laravel/composer.json` declares PHP 8.3+ compatibility through `^8.3`;
  `laravel/bootstrap/app.php` binds Laravel web/API routes and Admin middleware.
- `supabase/config.toml` enables gateway JWT verification on all three
  inspected Edge Functions.
- Supabase URL, public/anonymous keys, service-role credentials and Admin
  session encryption material are server runtime configuration. No secret
  values were read or recorded.

## Relevant dependencies and integrations

- Next.js Admin uses Supabase Auth and REST (`@supabase/supabase-js` plus
  server-side REST helpers), `jose` for token/session cryptography, Zod for
  request schemas, and Vitest for tests.
- Laravel uses its own framework session, routing, middleware, validation,
  database and queue facilities, but the inspected Admin auth/data services
  still call Supabase Auth/REST.
- Supabase Edge Functions use Supabase Auth, PostgREST/RPC, Storage and
  provider/notification paths. The current source relies on PostgreSQL
  functions and RLS in addition to application-level checks.

No deprecated or end-of-life dependency determination is made here; this is a
source/build-file inventory rather than a dependency security assessment.
Android and public website framework/runtime versions cannot be verified
because their source/build manifests are absent.
