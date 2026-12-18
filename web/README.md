# Cyvora Web

Standalone Next.js App Router authentication UI. Laravel remains the separate
Super Admin application; this app uses Supabase Auth and does not use a
service-role key.

## Local setup

1. Copy `.env.example` to `.env.local`. Next.js `NEXT_PUBLIC_*` values are
   embedded at build time, so provide the production values in the deployment
   build environment too.
2. Set the Supabase project URL and publishable key (the legacy anon key is
   also accepted).
3. Set `NEXT_PUBLIC_SITE_URL` to the exact local origin, normally
   `http://localhost:3000`.
4. Configure the approved Terms and Privacy URLs and their current version
   identifiers. Signup stays disabled until all four values are present.
5. Add the exact callback URL, `http://localhost:3000/auth/callback`, to the
   Supabase Auth redirect allow-list. Configure matching production URLs when
   deploying.
6. Install and start the app from this directory:

   ```powershell
   npm ci
   npm run dev
   ```

The app implements `/login`, `/signup`, `/forgot-password`, `/reset-password`,
`/auth/callback`, `/mfa`, `/consent`, and a protected `/auth/complete`
confirmation screen. Signup consent is recorded only after the user has an
authenticated session, using the existing `grant_privacy_consent` action.

## Checks

```powershell
npm test
npm run typecheck
npm run lint
npm run build
```

Supabase hosted settings and email delivery are not changed by this app.
Review [`../docs/SUPABASE_AUTH_CONFIGURATION.md`](../docs/SUPABASE_AUTH_CONFIGURATION.md)
before staging or production use.
