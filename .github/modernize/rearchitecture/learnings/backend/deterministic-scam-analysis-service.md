# Deterministic Scam Analysis Service

Keep local scam-pattern classification in a pure PSR-4 Laravel service, separate from authenticated routes, persistence, queues, and external analysis providers.

## What Happened

For Cyvora task `003-transform-supabase-api-functions-and-worker`, the source-backed classifier in `supabase/functions/scam-intelligence/scam-patterns.ts` could be ported without provider access or database assumptions. API and worker parity remained blocked by separate auth and schema dependencies.

## Takeaway

Port the deterministic scoring behavior and result contract independently, then inject or call it from an approved application flow. Do not treat the local classifier as a replacement for the source's database, quota, idempotency, or provider-backed analysis.

## History
- 2026-12-12 (Cyvora/003-transform-supabase-api-functions-and-worker): initial
