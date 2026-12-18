import { redirect } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { ConsentForm } from "@/components/auth/consent-form";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { getConsentStatus } from "@/lib/auth/consent";
import { getAuthGuardResult } from "@/lib/auth/guard";

export default async function ConsentPage() {
  const auth = await getAuthGuardResult();
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "mfa-required") redirect("/mfa");
  if (auth.status === "authenticated") {
    const consent = await getConsentStatus(auth.supabase, auth.user.id);
    if (consent.status === "ready" && consent.missing.length === 0) {
      redirect("/auth/complete");
    }
    const config = getPublicAuthConfig();
    return (
      <AuthShell
        eyebrow="ONE LAST STEP"
        title="Review your policies"
        description="Confirm the current policies to finish setting up your account."
        sideTitle="Your choices matter."
        sideDescription="We believe in clear terms, transparent privacy, and giving you control over your information."
      >
        {consent.status === "unavailable" && (
          <p className="form-message form-message-error" role="alert">
            We couldn’t load your saved consent status. Please refresh and try again.
          </p>
        )}
        {consent.status === "unconfigured" && (
          <p className="form-message form-message-error" role="alert">
            Current policy versions are not configured. Please try again later.
          </p>
        )}
        <ConsentForm
          termsUrl={config.termsUrl}
          privacyUrl={config.privacyUrl}
          enabled={config.legalReady && consent.status === "ready"}
        />
      </AuthShell>
    );
  }

  return (
    <AuthShell
      title="We couldn’t verify your session"
      description="Please try again in a moment."
    >
      <p className="form-message form-message-error" role="alert">
        Authentication is temporarily unavailable.
      </p>
    </AuthShell>
  );
}
