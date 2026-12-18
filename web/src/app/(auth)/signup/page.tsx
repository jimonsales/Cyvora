import { redirect } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { SignupForm } from "@/components/auth/signup-form";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { getAuthGuardResult } from "@/lib/auth/guard";

export default async function SignupPage() {
  const auth = await getAuthGuardResult();
  if (auth.status === "authenticated") redirect("/auth/complete");
  if (auth.status === "mfa-required") redirect("/mfa");

  const config = getPublicAuthConfig();
  return (
    <AuthShell
      eyebrow="START WITH CYVORA"
      title="Create your account"
      description="Take the first step toward a safer, more confident digital life."
      sideTitle="Your security journey starts here."
      sideDescription="Create your account to get clear, practical insight into the security of your digital life."
    >
      <SignupForm
        enabled={config.backendReady && config.legalReady}
        termsUrl={config.termsUrl}
        privacyUrl={config.privacyUrl}
      />
    </AuthShell>
  );
}
