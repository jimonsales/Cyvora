import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";
import { isValidMultilineText } from "../functions/_shared/cyvora-validation.ts";

const functionSource = readFileSync(
  new URL("../functions/cyvora-api/index.ts", import.meta.url),
  "utf8",
);
const keyHelperSource = readFileSync(
  new URL("../functions/_shared/supabase-keys.ts", import.meta.url),
  "utf8",
);
const configSource = readFileSync(
  new URL("../config.toml", import.meta.url),
  "utf8",
);
const migrationSource = readFileSync(
  new URL("../migrations/202612020002_backend_api_rls.sql", import.meta.url),
  "utf8",
);
const securityMigrationSource = readFileSync(
  new URL("../migrations/202612020005_security_audit_remediations.sql", import.meta.url),
  "utf8",
);
const asyncScanMigrationSource = readFileSync(
  new URL("../migrations/202612030001_async_full_scan_jobs.sql", import.meta.url),
  "utf8",
);
const securityScanReportsMigrationSource = readFileSync(
  new URL("../migrations/202612140001_security_scan_reports.sql", import.meta.url),
  "utf8",
);
const familyOwnerReadMigrationSource = readFileSync(
  new URL("../migrations/202612160001_families_owner_select.sql", import.meta.url),
  "utf8",
);
const dashboardAction = functionSource
  .split('if (action === "get_dashboard") {')[1]
  ?.split('if (action === "save_security_scan") {')[0];
const createFamilyAction = functionSource
  .split('if (action === "create_family") {')[1]
  ?.split('if (action === "remove_family_member") {')[0];

test("cyvora-api validates user JWTs in the handler for signing-key rotation", () => {
  assert.match(
    configSource,
    /\[functions\.cyvora-api\][\s\S]*?verify_jwt\s*=\s*false/,
  );
  assert.match(functionSource, /userClient\.auth\.getUser\(accessToken\)/);
});

test("cyvora-api validates the Supabase user session", () => {
  assert.match(functionSource, /userClient\.auth\.getUser\(accessToken\)/);
  assert.match(functionSource, /mfaBlockReason\(user, accessToken\)/);
});

test("cyvora-api binds normal actions to user JWT RLS operations", () => {
  assert.match(functionSource, /action === "get_dashboard"/);
  assert.match(functionSource, /action === "update_profile"/);
  assert.match(functionSource, /action === "upsert_device"/);
  assert.match(functionSource, /action === "mark_alert_read"/);
  assert.match(functionSource, /action === "create_incident"/);
  assert.match(functionSource, /action === "request_data_export"/);
  assert.match(functionSource, /action === "request_data_deletion"/);
});

test("cyvora-api dashboard only queries and returns APK dashboard fields", () => {
  assert.ok(dashboardAction);
  assert.match(dashboardAction, /user_id, first_name, last_name/);
  assert.match(
    dashboardAction,
    /share_protection_status, share_scan_results, share_security_alerts, family_activity_notifications, push_notifications_enabled/,
  );
  assert.match(dashboardAction, /id, scan_type, status, risk_score, risk_level, verdict, created_at/);
  assert.match(dashboardAction, /id, alert_type, safe_summary, severity, read_at, created_at/);
  assert.doesNotMatch(
    dashboardAction,
    /user_devices|incidents|scan_history_retention_days|delivery_status|confidence|started_at|completed_at|updated_at/,
  );
});

test("family creation returns the owner overview without requiring a second request", () => {
  assert.ok(createFamilyAction);
  assert.match(createFamilyAction, /members:\s*\[\{\s*user_id:\s*user\.id,\s*role:\s*"owner"\s*\}\]/);
  assert.match(createFamilyAction, /membership:\s*\{\s*family_id:\s*data\.id,\s*role:\s*"owner"\s*\}/);
  assert.match(createFamilyAction, /invitations:\s*\[\]/);
  assert.match(createFamilyAction, /jsonResponse\(201/);
});

test("family creation explains row-level security denials without exposing database details", () => {
  assert.ok(createFamilyAction);
  assert.match(createFamilyAction, /error\?\.code === "42501"/);
  assert.match(createFamilyAction, /family creation was blocked by row-level security/);
  assert.match(createFamilyAction, /jsonResponse\(403,[\s\S]*two-factor authentication[\s\S]*complete verification/);
  assert.match(createFamilyAction, /family creation failed\.", error\.code/);
  assert.match(createFamilyAction, /family creation returned no row/);
});

test("family owners can read their own row during insert returning", () => {
  assert.match(
    familyOwnerReadMigrationSource,
    /create policy families_select_member[\s\S]*?for select to authenticated[\s\S]*?owner_id = \(select auth\.uid\(\)\)[\s\S]*?private\.is_family_member\(id\)/,
  );
});

test("cyvora-api exposes authenticated async scan enqueue, status, and cancel actions", () => {
  assert.match(functionSource, /action === "create_scan"/);
  assert.match(functionSource, /action === "get_scan_job"/);
  assert.match(functionSource, /action === "cancel_scan"/);
  assert.match(functionSource, /mfaBlockReason\(user, accessToken\)[\s\S]*?enqueue_full_scan_job/);
  assert.match(functionSource, /get_my_full_scan_job/);
  assert.match(functionSource, /cancel_full_scan_job/);
  assert.match(functionSource, /data\.status === "failed" \|\| data\.status === "cancelled"/);
  assert.match(functionSource, /getSupabaseServiceKey\(\)/);
  assert.match(functionSource, /getSupabasePublishableKey\(\)/);
  assert.match(keyHelperSource, /SUPABASE_SECRET_KEYS/);
  assert.match(keyHelperSource, /SUPABASE_PUBLISHABLE_KEYS/);
  assert.match(keyHelperSource, /SUPABASE_SERVICE_ROLE_KEY/);
  assert.doesNotMatch(functionSource, /from\("scan_jobs"\)/);
  assert.match(asyncScanMigrationSource, /grant execute on function public\.enqueue_full_scan_job[\s\S]*to service_role/);
  assert.match(asyncScanMigrationSource, /create or replace function public\.record_full_scan_job_result/);
});

test("security scan reports are saved and listed through account-scoped RLS", () => {
  assert.match(functionSource, /action === "save_security_scan"/);
  assert.match(functionSource, /action === "get_security_scan_history"/);
  assert.match(functionSource, /const MAX_SECURITY_SCAN_CHECKS = 512/);
  assert.match(functionSource, /checks\.length <= MAX_SECURITY_SCAN_CHECKS/);
  assert.match(functionSource, /security_scan_reports"\)\.insert/);
  assert.match(functionSource, /security_scan_reports"\)[\s\S]*?\.eq\("user_id", user\.id\)/);
  assert.match(securityScanReportsMigrationSource, /enable row level security/);
  assert.match(securityScanReportsMigrationSource, /security_scan_reports_select_self/);
  assert.match(securityScanReportsMigrationSource, /security_scan_reports_insert_self/);
  assert.match(securityScanReportsMigrationSource, /grant select, insert on public\.security_scan_reports to authenticated/);
  assert.match(securityScanReportsMigrationSource, /ssr\.completed_at[\s\S]*?scan_history_retention_days/);
});

test("security scan report text allows safe multiline AI explanations", () => {
  assert.equal(
    isValidMultilineText("First sentence.\nSecond sentence.", 2000),
    true,
  );
  assert.equal(
    isValidMultilineText("First sentence.\r\nSecond sentence.", 2000),
    true,
  );
  assert.equal(isValidMultilineText("Contains\u0000control", 2000), false);
  assert.equal(isValidMultilineText("Too long", 4), false);
  assert.match(functionSource, /isValidMultilineText\(check\.details, 2000\)/);
  assert.match(functionSource, /isValidMultilineText\(check\.recommendation, 1000\)/);
});

test("cyvora-api backend RLS migration covers incident and privacy rows", () => {
  assert.match(migrationSource, /incident_events_owner/);
  assert.match(migrationSource, /incident_evidence_owner/);
  assert.match(migrationSource, /privacy_exports_self/);
  assert.match(migrationSource, /privacy_deletion_self/);
  assert.match(migrationSource, /notification_delivery_attempts_owner/);
});

test("family consent withdrawal uses the caller-scoped database operation", () => {
  assert.match(functionSource, /userClient\.rpc\(\s*"withdraw_family_consent"/);
  assert.match(
    securityMigrationSource,
    /consent\.member_user_id = \(select auth\.uid\(\)\)/,
  );
  assert.match(
    securityMigrationSource,
    /consent\.status = 'GRANTED'[\s\S]*?consent\.withdrawn_at is null/,
  );
});

test("family reports and parental controls require active consent", () => {
  assert.match(
    securityMigrationSource,
    /create policy scam_reports_select_author_or_family[\s\S]*?has_active_family_consent[\s\S]*?'REPORT_SHARING'/,
  );
  assert.match(
    securityMigrationSource,
    /create policy mvp_parental_controls_owner_insert[\s\S]*?has_active_family_consent[\s\S]*?'PARENTAL_POLICY'/,
  );
});
