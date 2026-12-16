# Laravel User ID Mapping

When replacing Supabase Auth with Laravel, map user foreign keys to Laravel's canonical unsigned bigint identity while retaining UUIDs for source-domain records that are client-visible.

## What Happened

For Cyvora task `001-transform-evidence-based-laravel-mysql-schema`, the Laravel framework migration already defines `users.id` as an auto-incrementing bigint, while PostgreSQL tables reference Supabase auth UUIDs. The schema keeps domain UUID primary keys and changes user references to Laravel foreign IDs; no identity/data import was authorized.

## Takeaway

Do not silently keep UUID user foreign keys or imply old Supabase IDs remain valid. Make account reset/invitation and client ID resolution explicit downstream work. Preserve audit/deletion history without cascading away the records needed after account deletion.

## History
- 2026-12-12 (Cyvora/001-transform-evidence-based-laravel-mysql-schema): initial
