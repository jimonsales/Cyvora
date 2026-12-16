# Cyvora Existing Data Model

## Persistence architecture

The current source model is primarily PostgreSQL tables, views, RLS policies,
RPCs and triggers in `supabase/migrations/`; the TypeScript functions query
those resources directly. There is no single ORM entity layer that describes
the full source model. Supabase Auth owns account identity (`auth.users`), and
application tables commonly reference its UUID. The new Laravel schema uses a
Laravel user identity with unsigned bigint primary keys and therefore does not
by itself preserve Supabase IDs or credentials.

The Laravel migration set currently includes 43 domain tables plus framework
tables. Its migrations passed on a disposable MariaDB 11.8 database, producing
52 base tables. This is target-schema evidence only: most protected APIs,
Admin reads/writes, authentication and background processing are not yet
connected to those tables.

## Key entities and relationships

| Entity/table family | Source fields and relationship evidence | Description |
|---|---|---|
| `auth.users`, `profiles` | `profiles.user_id` is the UUID primary key and references `auth.users(id)`; profile fields include first/last name and `updated_at`. (`202606120001_dashboard_mvp.sql:1`) | Supabase identity and basic profile. |
| `families`, `family_members` | `family_members.family_id` references `families.id`; `user_id` references `auth.users.id`; composite primary key `(family_id,user_id)` and membership role. (`202606120001_dashboard_mvp.sql:8`) | Family owner/member relationship. |
| `family_invites` / `family_invitations` | Invitation references a family and inviter; token hash is unique; expiry and acceptance timestamps model lifecycle. Newer family model also carries invited user, role, status and revocation. (`202606120001_dashboard_mvp.sql:24`; `202612020001_mvp_database_architecture.sql:316`) | Family invitation lifecycle; never persist raw invite tokens. |
| `scans`, `scan_modules`, `scan_results`, `scan_jobs` | Scan references a user and optional device; modules/results/jobs reference scan IDs; results include classification, confidence, verdict and JSON evidence. (`202612020001_mvp_database_architecture.sql:72`) | Scan execution and normalized result data. |
| `scan_records`, `scam_reports`, `alerts`, `alert_reads` | Records reference users; reports optionally reference families; alerts relate to user or family and may reference a scan/report; reads are keyed by alert/user. (`202606120001_dashboard_mvp.sql:39`) | Earlier dashboard scan/report/alert model remains alongside the normalized scan schema. |
| `incidents` and child records | Incident references owner, optional family and scan; event/evidence/assignment/note/resolution tables reference incident IDs. (`202612020001_mvp_database_architecture.sql:560`) | Case lifecycle, assignments, evidence and resolution. |
| Privacy/request entities | `privacy_consents`, `data_export_requests`, `data_deletion_requests`, retention settings and audit events represent consent and account-data lifecycle. (`202612020001_mvp_database_architecture.sql:727`) | Privacy records and asynchronous export/deletion requests. |
| Admin audit/deletion entities | `admin_audit_logs` has actor/role/action/target/outcome/request ID/JSON metadata; `admin_account_deletion_requests` models independent review and execution states. (`202611230002_super_admin_panel.sql:82`) | Append-only administrative evidence and guarded account deletion. |

## Broader schema inventory

The PostgreSQL migrations also define user preferences/security settings,
devices and device status, login/session metadata, threat sources/indicators,
campaigns, family consent/policies/devices/alerts/reports/check-ins, parental
controls, notification devices/deliveries/templates, security reports and
generation jobs, educational content/progress, trusted scam examples and
datasets, provider quotas/runtime state, deduplication leases, and background
jobs/attempts. Their exact fields and constraints remain in the referenced SQL
files; they are not all established as required target implementation scope.

No Android or public website source is available to establish any additional
client-owned entity fields, relationships or file references. Do not copy
unreferenced schema tables or infer missing data ownership from stale generated
build output.
