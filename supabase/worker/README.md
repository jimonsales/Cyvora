# Cyvora background worker

Production background processing uses the authenticated `cyvora-worker` Edge
Function, invoked by `pg_cron` through `pg_net`. The worker token is checked by
the function itself; it is stored in Supabase Function Secrets and Vault, never
in the Android app or source control. FCM service-account credentials and the
push-token encryption key are also server-side secrets.

The user-facing Edge Functions verify bearer tokens in their handlers with
Supabase Auth. Their gateway JWT check is disabled to support Supabase signing
key rotation without accepting unauthenticated user actions.

The Node container worker in this directory is a legacy implementation. Do not
deploy or run it against production: it expects the former notification payload
format and does not decrypt the private token records introduced for the Edge
worker. The database migration `202612030003_supabase_worker_fcm.sql` installs
the production schedule and securely queues delivery IDs rather than device
tokens.

Production jobs supported by the Edge worker:

- scan and analysis data maintenance
- asynchronous full scans and completion alerts
- FCM notification delivery

Required Supabase Function Secrets:

- `CYVORA_WORKER_CRON_TOKEN`
- `CYVORA_PUSH_TOKEN_ENCRYPTION_KEY`
- `FCM_SERVICE_ACCOUNT_JSON`

The worker uses Supabase's default secret key and publishable key from the
runtime key maps, with legacy environment variables retained only as a local
development fallback. The cron job also reads the project URL, worker token,
and publishable project API key from Vault. Never place a Supabase secret key,
FCM private key, or decrypted device token in Android, Git, logs, or
background-job payloads.
