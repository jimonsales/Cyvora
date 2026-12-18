const versionPattern = /^[A-Za-z0-9][A-Za-z0-9._-]{0,39}$/;

function parseHttpUrl(value: string | undefined, allowPath: boolean) {
  if (!value) return null;

  try {
    const url = new URL(value);
    const localHost = ["localhost", "127.0.0.1", "::1"].includes(url.hostname);
    if (
      (url.protocol !== "https:" && !(localHost && url.protocol === "http:")) ||
      url.username ||
      url.password ||
      url.search ||
      url.hash ||
      (!allowPath && url.pathname !== "/")
    ) {
      return null;
    }

    return url;
  } catch {
    return null;
  }
}

function validVersion(value: string | undefined) {
  return value && versionPattern.test(value) ? value : null;
}

export function getPublicAuthConfig() {
  const supabaseUrl = parseHttpUrl(
    process.env.NEXT_PUBLIC_SUPABASE_URL,
    false,
  );
  const siteUrl = parseHttpUrl(process.env.NEXT_PUBLIC_SITE_URL, false);
  const termsUrl = parseHttpUrl(process.env.NEXT_PUBLIC_TERMS_URL, true);
  const privacyUrl = parseHttpUrl(process.env.NEXT_PUBLIC_PRIVACY_URL, true);
  const termsVersion = validVersion(process.env.NEXT_PUBLIC_TERMS_VERSION);
  const privacyVersion = validVersion(process.env.NEXT_PUBLIC_PRIVACY_VERSION);
  const publishableKey =
    process.env.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY ||
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY ||
    null;

  return {
    supabaseUrl: supabaseUrl?.origin ?? null,
    siteUrl: siteUrl?.origin ?? null,
    publishableKey,
    backendReady: Boolean(supabaseUrl && siteUrl && publishableKey),
    legalReady: Boolean(
      termsUrl && privacyUrl && termsVersion && privacyVersion,
    ),
    termsUrl: termsUrl?.toString() ?? null,
    privacyUrl: privacyUrl?.toString() ?? null,
    termsVersion,
    privacyVersion,
  };
}
