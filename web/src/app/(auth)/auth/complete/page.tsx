import { redirect } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { LogoutForm } from "@/components/auth/logout-form";
import { getConsentStatus } from "@/lib/auth/consent";
import { getAuthGuardResult } from "@/lib/auth/guard";

export default async function AuthCompletePage() {
  const auth = await getAuthGuardResult();
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "mfa-required") redirect("/mfa");

  if (auth.status === "authenticated") {
    const consent = await getConsentStatus(auth.supabase, auth.user.id);
    if (consent.status === "ready" && consent.missing.length > 0) {
      redirect("/consent");
    }
    if (consent.status !== "ready") {
      return (
        <AuthShell
          title="We couldn’t confirm your setup"
          description="Your session is active, but we couldn’t verify your current policy consent."
        >
          <p className="form-message form-message-error" role="alert">
            Please refresh and try again. Your account won’t continue until consent is verified.
          </p>
          <LogoutForm />
        </AuthShell>
      );
    }
    return (
      <AuthShell
        eyebrow="YOU’RE SIGNED IN"
        title="You’re all set"
        description="Your Cyvora account is ready. We’ll take you to your personalized experience when it’s available."
        sideTitle="Protected, by design."
        sideDescription="Your account is secure and your preferences are respected. More of Cyvora is on the way."
      >
        <LogoutForm />
      </AuthShell>
    );
  }

  return (
    <AuthShell
      title="Sign-in unavailable"
      description="We couldn’t verify your session right now. Please try again."
    >
      <p className="form-message form-message-error" role="alert">
        Authentication is temporarily unavailable.
      </p>
    </AuthShell>
  );
}
