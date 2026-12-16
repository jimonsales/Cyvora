type JsonRecord = Record<string, unknown>;

function getDefaultKey(environmentName: string): string | undefined {
  const rawKeys = Deno.env.get(environmentName);
  if (!rawKeys) return undefined;

  let parsed: unknown;
  try {
    parsed = JSON.parse(rawKeys);
  } catch {
    throw new Error(`${environmentName}_INVALID`);
  }
  if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) {
    throw new Error(`${environmentName}_INVALID`);
  }

  const defaultKey = (parsed as JsonRecord).default;
  if (typeof defaultKey !== "string" || defaultKey.length === 0) {
    throw new Error(`${environmentName}_DEFAULT_MISSING`);
  }
  return defaultKey;
}

export function getSupabaseServiceKey(): string | undefined {
  return getDefaultKey("SUPABASE_SECRET_KEYS") ??
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? undefined;
}

export function getSupabasePublishableKey(): string | undefined {
  return getDefaultKey("SUPABASE_PUBLISHABLE_KEYS") ??
    Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ??
    Deno.env.get("SUPABASE_ANON_KEY") ?? undefined;
}
