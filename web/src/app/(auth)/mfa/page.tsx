import { redirect } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { MfaForm } from "@/components/auth/mfa-form";
import { getAuthGuardResult } from "@/lib/auth/guard";

export default async function MfaPage() {
  const auth = await getAuthGuardResult();
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "authenticated") redirect("/auth/complete");

  return (
    <AuthShell
      eyebrow="ACCOUNT PROTECTION"
      title="Verify it’s you"
      description="Complete multi-factor verification to securely continue."
      sideTitle="An extra layer of confidence."
      sideDescription="Multi-factor verification helps ensure only you can access your account."
    >
      {auth.status === "unavailable" || auth.status === "unconfigured"
        ? <p className="form-message form-message-error" role="alert">We couldn’t verify your sign-in session. Please try signing in again.</p>
        : <MfaForm />}
    </AuthShell>
  );
}
