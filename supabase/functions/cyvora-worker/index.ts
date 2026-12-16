import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.8";
import { decryptPushToken } from "../_shared/push-token-crypto.ts";
import { getSupabaseServiceKey } from "../_shared/supabase-keys.ts";

const fullScanProcessingTimeoutMs = 120_000;
const externalRequestTimeoutMs = 15_000;
const workerLeaseSeconds = 300;
const uuidPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

type JsonRecord = Record<string, unknown>;

function isRecord(value: unknown): value is JsonRecord {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function jsonResponse(status: number, body: JsonRecord) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Cache-Control": "no-store",
      "Content-Type": "application/json",
    },
  });
}

function constantTimeEqual(left: string, right: string): boolean {
  const leftBytes = new TextEncoder().encode(left);
  const rightBytes = new TextEncoder().encode(right);
  let mismatch = leftBytes.length ^ rightBytes.length;
  const length = Math.max(leftBytes.length, rightBytes.length);
  for (let index = 0; index < length; index++) {
    mismatch |= (leftBytes[index] ?? 0) ^ (rightBytes[index] ?? 0);
  }
  return mismatch === 0;
}

function safeFailureCode(error: unknown): string {
  const message = error instanceof Error ? error.message : "";
  return /^[A-Z0-9_-]{1,80}$/.test(message)
    ? message
    : "JOB_EXECUTION_FAILED";
}

function fetchWithTimeout(
  url: string,
  options: RequestInit,
  timeoutMs: number,
): Promise<Response> {
  return fetch(url, { ...options, signal: AbortSignal.timeout(timeoutMs) });
}

function toBase64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function toBase64UrlJson(value: JsonRecord): string {
  return toBase64Url(new TextEncoder().encode(JSON.stringify(value)));
}

function toArrayBuffer(bytes: Uint8Array): ArrayBuffer {
  const buffer = new ArrayBuffer(bytes.byteLength);
  new Uint8Array(buffer).set(bytes);
  return buffer;
}

function decodePemPrivateKey(pem: string): Uint8Array {
  const base64 = pem
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s/g, "");
  if (!base64 || !/^[A-Za-z0-9+/=]+$/.test(base64)) {
    throw new Error("FCM_SERVICE_ACCOUNT_INVALID");
  }
  return Uint8Array.from(atob(base64), (character) => character.charCodeAt(0));
}

async function getFcmAccessToken(): Promise<{ accessToken: string; projectId: string }> {
  const rawAccount = Deno.env.get("FCM_SERVICE_ACCOUNT_JSON");
  if (!rawAccount) throw new Error("FCM_NOT_CONFIGURED");

  let account: unknown;
  try {
    account = JSON.parse(rawAccount);
  } catch {
    throw new Error("FCM_SERVICE_ACCOUNT_INVALID");
  }
  if (
    !isRecord(account) ||
    typeof account.client_email !== "string" ||
    typeof account.private_key !== "string" ||
    typeof account.token_uri !== "string" ||
    typeof account.project_id !== "string" ||
    !/^[a-z0-9-]{3,80}$/.test(account.project_id)
  ) {
    throw new Error("FCM_SERVICE_ACCOUNT_INVALID");
  }
  const tokenUrl = new URL(account.token_uri);
  if (
    tokenUrl.origin !== "https://oauth2.googleapis.com" ||
    tokenUrl.pathname !== "/token" ||
    tokenUrl.search ||
    tokenUrl.hash
  ) {
    throw new Error("FCM_TOKEN_URI_UNSUPPORTED");
  }

  const now = Math.floor(Date.now() / 1000);
  const unsigned = `${toBase64UrlJson({ alg: "RS256", typ: "JWT" })}.${
    toBase64UrlJson({
      iss: account.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: account.token_uri,
      iat: now,
      exp: now + 3600,
    })
  }`;
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    toArrayBuffer(decodePemPrivateKey(account.private_key)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = new Uint8Array(
    await crypto.subtle.sign(
      "RSASSA-PKCS1-v1_5",
      privateKey,
      new TextEncoder().encode(unsigned),
    ),
  );
  const assertion = `${unsigned}.${toBase64Url(signature)}`;
  const body = new URLSearchParams({
    grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
    assertion,
  });
  const response = await fetchWithTimeout(
    account.token_uri,
    {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body,
    },
    externalRequestTimeoutMs,
  );
  if (!response.ok) throw new Error(`FCM_AUTH_FAILED_${response.status}`);

  let result: unknown;
  try {
    result = await response.json();
  } catch {
    throw new Error("FCM_AUTH_RESPONSE_INVALID");
  }
  if (!isRecord(result) || typeof result.access_token !== "string") {
    throw new Error("FCM_AUTH_RESPONSE_INVALID");
  }
  return { accessToken: result.access_token, projectId: account.project_id };
}

const supabaseUrl = Deno.env.get("SUPABASE_URL")?.replace(/\/$/, "");
const serviceRoleKey = getSupabaseServiceKey();
const encryptionKey = Deno.env.get("CYVORA_PUSH_TOKEN_ENCRYPTION_KEY");
const cronToken = Deno.env.get("CYVORA_WORKER_CRON_TOKEN");
const admin = supabaseUrl && serviceRoleKey
  ? createClient(supabaseUrl, serviceRoleKey, {
    auth: { autoRefreshToken: false, persistSession: false },
  })
  : null;

async function rpc(name: string, args: Record<string, unknown> = {}): Promise<unknown> {
  if (!admin) throw new Error("WORKER_BACKEND_NOT_CONFIGURED");
  const { data, error } = await admin.rpc(name, args);
  if (error) {
    console.error("Cyvora worker RPC failed.", name, error.code);
    throw new Error(`${name.toUpperCase()}_RPC_FAILED`);
  }
  return data;
}

async function sendFcmNotification(
  token: string,
  accessToken: string,
  projectId: string,
  title: string,
  body: string,
  alertId: string,
): Promise<string> {
  const response = await fetchWithTimeout(
    `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token,
          data: { alert_id: alertId, body, title },
          android: { priority: "HIGH" },
        },
      }),
    },
    externalRequestTimeoutMs,
  );
  if (!response.ok) {
    const responseText = await response.text();
    if (
      response.status === 404 ||
      responseText.includes("UNREGISTERED")
    ) {
      throw new Error("FCM_TOKEN_UNREGISTERED");
    }
    throw new Error(`FCM_DELIVERY_FAILED_${response.status}`);
  }

  let result: unknown;
  try {
    result = await response.json();
  } catch {
    throw new Error("FCM_RESPONSE_INVALID");
  }
  if (!isRecord(result) || typeof result.name !== "string") {
    throw new Error("FCM_RESPONSE_INVALID");
  }
  return result.name;
}

async function executeFullScan(job: JsonRecord, workerId: string) {
  const payload = isRecord(job.payload) ? job.payload : {};
  const scanJobId = payload.scan_job_id;
  if (typeof scanJobId !== "string" || !uuidPattern.test(scanJobId)) {
    throw new Error("INVALID_FULL_SCAN_JOB");
  }
  const started = await rpc("mark_full_scan_job_running", {
    target_job_id: scanJobId,
    target_worker_id: workerId,
  });
  if (started !== true) throw new Error("FULL_SCAN_CLAIM_MISMATCH");
  if (!supabaseUrl || !serviceRoleKey) {
    throw new Error("WORKER_BACKEND_NOT_CONFIGURED");
  }
  const response = await fetchWithTimeout(
    `${supabaseUrl}/functions/v1/scam-intelligence`,
    {
      method: "POST",
      headers: {
        apikey: serviceRoleKey,
        Authorization: `Bearer ${serviceRoleKey}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        action: "process_full_scan",
        scan_job_id: scanJobId,
      }),
    },
    fullScanProcessingTimeoutMs,
  );
  if (!response.ok) throw new Error(`FULL_SCAN_PROCESSING_FAILED_${response.status}`);

  let result: unknown;
  try {
    result = await response.json();
  } catch {
    throw new Error("FULL_SCAN_RESULT_INVALID");
  }
  if (
    !isRecord(result) ||
    result.status !== "completed" ||
    typeof result.scan_id !== "string" ||
    !uuidPattern.test(result.scan_id)
  ) {
    throw new Error("FULL_SCAN_RESULT_INVALID");
  }
  await rpc("create_full_scan_completion_alert", {
    target_scan_job_id: scanJobId,
  });
}

async function executeNotificationDelivery(job: JsonRecord) {
  const payload = isRecord(job.payload) ? job.payload : {};
  const deliveryId = payload.notification_delivery_id;
  if (typeof deliveryId !== "string" || !uuidPattern.test(deliveryId)) {
    throw new Error("INVALID_NOTIFICATION_DELIVERY");
  }
  if (!encryptionKey) throw new Error("PUSH_TOKEN_ENCRYPTION_KEY_MISSING");

  const delivery = await rpc("get_notification_delivery_for_worker", {
    target_delivery_id: deliveryId,
  });
  if (!isRecord(delivery)) throw new Error("NOTIFICATION_DELIVERY_NOT_FOUND");
  if (delivery.status === "SENT" || delivery.status === "DELIVERED") return;
  if (
    delivery.status !== "QUEUED" ||
    delivery.device_enabled !== true ||
    typeof delivery.token_ciphertext !== "string" ||
    typeof delivery.token_nonce !== "string" ||
    typeof delivery.alert_id !== "string" ||
    typeof delivery.safe_summary !== "string"
  ) {
    await rpc("expire_notification_delivery", {
      target_delivery_id: deliveryId,
    });
    return;
  }

  const token = await decryptPushToken(
    delivery.token_ciphertext,
    delivery.token_nonce,
    encryptionKey,
  );
  const fcm = await getFcmAccessToken();
  let messageId: string;
  try {
    messageId = await sendFcmNotification(
      token,
      fcm.accessToken,
      fcm.projectId,
      "Cyvora security update",
      delivery.safe_summary,
      delivery.alert_id,
    );
  } catch (error) {
    if (error instanceof Error && error.message === "FCM_TOKEN_UNREGISTERED") {
      await rpc("expire_notification_delivery", {
        target_delivery_id: deliveryId,
        target_disable_device: true,
      });
      return;
    }
    throw error;
  }
  const recorded = await rpc("mark_notification_delivery_sent", {
    target_delivery_id: deliveryId,
    target_provider_message_id: messageId,
  });
  if (recorded !== true) throw new Error("NOTIFICATION_DELIVERY_ACCOUNTING_FAILED");
}

async function executeJob(job: JsonRecord, workerId: string) {
  switch (job.job_type) {
    case "delete_expired_scan_history":
      await rpc("delete_expired_scan_history");
      return;
    case "delete_expired_notification_scan_idempotency":
      await rpc("delete_expired_notification_scan_idempotency");
      return;
    case "prune_threat_lookup_cache":
      await rpc("prune_threat_lookup_cache");
      return;
    case "prune_analysis_data":
      await rpc("prune_analysis_data");
      return;
    case "full_scan":
      await executeFullScan(job, workerId);
      return;
    case "notification_delivery":
      await executeNotificationDelivery(job);
      return;
    default:
      throw new Error("UNSUPPORTED_JOB_TYPE");
  }
}

async function processOneJob() {
  const workerId = `cyvora-edge-${crypto.randomUUID()}`;
  try {
    await rpc("reconcile_full_scan_jobs");
  } catch (error) {
    console.error("Cyvora worker scan reconciliation failed.", safeFailureCode(error));
  }

  const claimed = await rpc("claim_next_background_job", {
    target_worker_id: workerId,
    target_lease_seconds: workerLeaseSeconds,
  });
  if (claimed === null) return { status: "idle" };
  if (!isRecord(claimed) || typeof claimed.id !== "string" || !uuidPattern.test(claimed.id)) {
    throw new Error("CLAIMED_JOB_INVALID");
  }

  try {
    await executeJob(claimed, workerId);
    const completed = await rpc("complete_background_job", {
      target_job_id: claimed.id,
      target_worker_id: workerId,
    });
    if (completed !== true) throw new Error("JOB_COMPLETION_REJECTED");
    return { status: "completed", job_type: claimed.job_type };
  } catch (error) {
    const errorCode = safeFailureCode(error);
    try {
      const accounted = await rpc("fail_background_job", {
        target_job_id: claimed.id,
        target_worker_id: workerId,
        target_error_code: errorCode,
      });
      if (accounted !== true) throw new Error("JOB_FAILURE_ACCOUNTING_REJECTED");
      await rpc("reconcile_full_scan_jobs");
      if (
        typeof claimed.job_type === "string" &&
        claimed.job_type === "notification_delivery" &&
        isRecord(claimed.payload) &&
        typeof claimed.payload.notification_delivery_id === "string" &&
        typeof claimed.attempt_number === "number" &&
        typeof claimed.max_attempts === "number" &&
        claimed.attempt_number >= claimed.max_attempts
      ) {
        await rpc("fail_notification_delivery", {
          target_delivery_id: claimed.payload.notification_delivery_id,
          target_error_code: errorCode,
        });
      }
    } catch (accountingError) {
      console.error(
        "Cyvora worker failure accounting failed.",
        safeFailureCode(accountingError),
      );
    }
    console.error("Cyvora worker job failed.", errorCode);
    return { status: "failed", error_code: errorCode };
  }
}

Deno.serve(async (request) => {
  if (request.method !== "POST") {
    return jsonResponse(405, { error: "Method not allowed." });
  }
  if (!cronToken || !constantTimeEqual(
    request.headers.get("x-cyvora-worker-token") ?? "",
    cronToken,
  )) {
    return jsonResponse(401, { error: "Unauthorized." });
  }
  if (!admin) {
    return jsonResponse(503, { error: "Worker backend is not configured." });
  }

  try {
    return jsonResponse(200, await processOneJob());
  } catch (error) {
    const errorCode = safeFailureCode(error);
    console.error("Cyvora worker invocation failed.", errorCode);
    return jsonResponse(503, { error: "Worker invocation failed.", error_code: errorCode });
  }
});
