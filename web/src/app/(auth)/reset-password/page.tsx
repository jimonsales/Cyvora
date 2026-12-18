import { cookies } from "next/headers";
import { AuthShell } from "@/components/auth/auth-shell";
import { ResetPasswordForm } from "@/components/auth/recovery-form";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { RECOVERY_COOKIE } from "@/lib/supabase/server";

export default async function ResetPasswordPage() {
  const cookieStore = await cookies();
  const recoveryLinkValid = cookieStore.get(RECOVERY_COOKIE)?.value === "1";
  const config = getPublicAuthConfig();
  return (
    <AuthShell
      eyebrow="SECURE ACCOUNT RECOVERY"
      title="Choose a new password"
      description="Create a strong password you haven’t used on Cyvora before."
      sideTitle="Your account, back in your hands."
      sideDescription="Update your password to restore access and keep your digital life protected."
    >
      <ResetPasswordForm enabled={recoveryLinkValid && config.backendReady} />
    </AuthShell>
  );
}
