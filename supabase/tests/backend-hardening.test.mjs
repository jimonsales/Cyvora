import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const migration = readFileSync(
  new URL("../migrations/202611230004_backend_hardening.sql", import.meta.url),
  "utf8",
);
const handler = readFileSync(
  new URL("../functions/scam-intelligence/index.ts", import.meta.url),
  "utf8",
);
const apiHandler = readFileSync(
  new URL("../functions/cyvora-api/index.ts", import.meta.url),
  "utf8",
);
const familyHandler = readFileSync(
  new URL("../functions/family-invitations/index.ts", import.meta.url),
  "utf8",
);
const config = readFileSync(
  new URL("../config.toml", import.meta.url),
  "utf8",
);
const privilegeMigration = readFileSync(
  new URL(
    "../migrations/202612020004_harden_api_privileges_and_fk_indexes.sql",
    import.meta.url,
  ),
  "utf8",
);
const workerMigration = readFileSync(
  new URL(
    "../migrations/202612030003_supabase_worker_fcm.sql",
    import.meta.url,
  ),
  "utf8",
);
const edgeWorker = readFileSync(
  new URL("../functions/cyvora-worker/index.ts", import.meta.url),
  "utf8",
);
const authSettingsMigration = readFileSync(
  new URL(
    "../migrations/202612130004_auth_security_settings_trigger.sql",
    import.meta.url,
  ),
  "utf8",
);

test("Edge Functions validate user JWTs in handlers for signing-key rotation", () => {
  assert.match(config, /\[functions\.family-invitations\][\s\S]*verify_jwt = false/);
  assert.match(config, /\[functions\.cyvora-api\][\s\S]*verify_jwt = false/);
  assert.match(config, /\[functions\.scam-intelligence\][\s\S]*verify_jwt = false/);
  assert.match(config, /\[functions\.cyvora-worker\][\s\S]*verify_jwt = false/);
  assert.match(apiHandler, /userClient\.auth\.getUser\(accessToken\)/);
  assert.match(familyHandler, /admin\.auth\.getUser\(accessToken\)/);
  assert.match(handler, /admin\.auth\.getUser\(accessToken\)/);
  assert.match(edgeWorker, /x-cyvora-worker-token/);
  assert.match(edgeWorker, /constantTimeEqual/);
});

test("new auth users receive security and notification settings", () => {
  assert.match(authSettingsMigration, /create trigger auth_user_initialize_security_settings/);
  assert.match(authSettingsMigration, /after insert on auth\.users/);
  assert.match(authSettingsMigration, /insert into public\.user_security_settings/);
  assert.match(authSettingsMigration, /insert into public\.user_preferences/);
  assert.match(authSettingsMigration, /insert into public\.notification_preferences/);
  assert.match(authSettingsMigration, /on conflict \(user_id\) do nothing/);
});

test("legacy RLS event trigger is moved before its private helper is replaced", () => {
  const moveLegacyHelper = privilegeMigration.indexOf(
    "alter function public.rls_auto_enable() set schema private",
  );
  const replacePrivateHelper = privilegeMigration.indexOf(
    "create or replace function private.rls_auto_enable()",
  );

  assert.ok(moveLegacyHelper >= 0);
  assert.ok(replacePrivateHelper > moveLegacyHelper);
});

test("scan retention supports only 30, 60, and 90 days", () => {
  assert.match(migration, /scan_history_retention_days in \(30, 60, 90\)/);
  assert.match(migration, /make_interval\(days => us\.scan_history_retention_days\)/);
});

test("cloud requests have an atomic 10-per-10-minute window", () => {
  assert.match(migration, /create table if not exists public\.edge_request_windows/);
  assert.match(migration, /consume_edge_request_window/);
  assert.match(handler, /target_request_limit: 10/);
  assert.match(handler, /target_window_seconds: 600/);
});

test("account deletion runs Storage cleanup before deleting the Auth user", () => {
  const deletionFlow = handler.slice(
    handler.indexOf('if (body.action === "delete_account")'),
    handler.indexOf('if (body.action === "submit_example")'),
  );

  assert.match(handler, /DELETE MY ACCOUNT/);
  assert.match(deletionFlow, /cleanupUserStorage\(admin\.storage, userId\)/);
  assert.match(deletionFlow, /if \(!cleanupResult\.ok\)[\s\S]*?return jsonResponse\(503/);
  assert.match(handler, /admin\.auth\.admin\.deleteUser\(userId\)/);
  assert.ok(
    deletionFlow.indexOf("cleanupUserStorage") <
      deletionFlow.indexOf("admin.auth.admin.deleteUser"),
  );
});

test("push tokens stay encrypted outside the background job queue", () => {
  assert.match(workerMigration, /private\.notification_device_tokens/);
  assert.match(workerMigration, /register_notification_device/);
  assert.match(workerMigration, /token_ciphertext/);
  assert.match(workerMigration, /'notification_delivery_id',\s*target_delivery_id/);
  assert.match(workerMigration, /get_notification_delivery_for_worker/);
  assert.doesNotMatch(
    workerMigration,
    /jsonb_build_object\([^;]*recipientToken/i,
  );
  assert.match(edgeWorker, /decryptPushToken/);
  assert.match(edgeWorker, /FCM_SERVICE_ACCOUNT_JSON/);
});

test("full scan completion and push delivery are scheduled through Vault-backed cron", () => {
  assert.match(workerMigration, /create_full_scan_completion_alert/);
  assert.match(workerMigration, /after insert on public\.security_alerts/);
  assert.match(workerMigration, /vault\.decrypted_secrets/);
  assert.match(workerMigration, /cron\.schedule/);
  assert.match(edgeWorker, /reconcile_full_scan_jobs/);
  assert.match(edgeWorker, /mark_notification_delivery_sent/);
});
