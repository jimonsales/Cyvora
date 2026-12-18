import "server-only";

import type { SupabaseClient } from "@supabase/supabase-js";
import type { ConsentKey } from "@/lib/auth/types";
import { getPublicAuthConfig } from "@/lib/auth/config";

export async function saveCurrentConsents(supabase: SupabaseClient) {
  const config = getPublicAuthConfig();
  if (
    !config.legalReady ||
    !config.termsVersion ||
    !config.privacyVersion
  ) {
    return false;
  }

  const consents: Array<{ consentKey: ConsentKey; consentVersion: string }> = [
    { consentKey: "terms_of_service", consentVersion: config.termsVersion },
    { consentKey: "privacy_policy", consentVersion: config.privacyVersion },
  ];

  for (const consent of consents) {
    const { error } = await supabase.functions.invoke("cyvora-api", {
      body: {
        action: "grant_privacy_consent",
        consentKey: consent.consentKey,
        consentVersion: consent.consentVersion,
        granted: true,
      },
    });
    if (error) return false;
  }

  return true;
}

export async function getConsentStatus(supabase: SupabaseClient, userId: string) {
  const config = getPublicAuthConfig();
  if (
    !config.termsVersion ||
    !config.privacyVersion
  ) {
    return { status: "unconfigured" as const, missing: [] as ConsentKey[] };
  }

  let result;
  try {
    result = await supabase
      .from("privacy_consents")
      .select("consent_key, consent_version, granted, created_at")
      .eq("user_id", userId)
      .in("consent_key", ["terms_of_service", "privacy_policy"])
      .order("created_at", { ascending: false });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "unavailable" as const, missing: [] as ConsentKey[] };
    }
    throw error;
  }

  if (result.error) {
    return { status: "unavailable" as const, missing: [] as ConsentKey[] };
  }

  const latest = new Map<string, { consent_version: string; granted: boolean }>();
  for (const consent of result.data ?? []) {
    if (!latest.has(consent.consent_key)) {
      latest.set(consent.consent_key, consent);
    }
  }

  const versions: Record<ConsentKey, string> = {
    terms_of_service: config.termsVersion,
    privacy_policy: config.privacyVersion,
  };
  const missing = (Object.keys(versions) as ConsentKey[]).filter((key) => {
    const consent = latest.get(key);
    return !consent?.granted || consent.consent_version !== versions[key];
  });

  return { status: "ready" as const, missing };
}
