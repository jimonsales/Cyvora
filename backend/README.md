# Cyvora Kotlin backend

This is the first stage of the Kotlin/Ktor migration. It provides the server
runtime, Render-compatible container, health endpoint, and Supabase Auth token
verification. It is not yet a replacement for the production Supabase Edge
Functions or worker, and the Android app must not be pointed at it yet.

Supabase remains the Auth and PostgreSQL provider. The service-role key is
server-only; never add it to Android, source control, logs, or a Render
blueprint value. Configure the variables in `.env.example` in the local
environment or Render dashboard.

## Local checks

From the repository root on Windows:

```powershell
android\gradlew.bat -p backend test
android\gradlew.bat -p backend installDist
```

The service binds to `0.0.0.0:$PORT` and exposes `GET /healthz`.
`GET /api/v1/session` validates the bearer token with Supabase Auth and is
currently a foundation endpoint, not an Android integration contract.

Keep the existing production Edge Functions and scheduled worker active while
the Kotlin routes are ported and validated. No production cutover or Render
deployment has been performed.
