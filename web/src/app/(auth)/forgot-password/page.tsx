import { AuthShell } from "@/components/auth/auth-shell";
import { ForgotPasswordForm } from "@/components/auth/recovery-form";
import { getPublicAuthConfig } from "@/lib/auth/config";

type ForgotPasswordPageProps = {
  searchParams: Promise<{ status?: string }>;
};

const recoveryNotices = new Map([
  ["link_expired", "That recovery link is invalid or expired. Request a new one."],
  ["temporarily_unavailable", "We couldn’t verify that link right now. Please try again shortly."],
]);

export default async function ForgotPasswordPage({ searchParams }: ForgotPasswordPageProps) {
  const config = getPublicAuthConfig();
  const { status } = await searchParams;
  const notice = status ? recoveryNotices.get(status) : undefined;
  return (
    <AuthShell
      eyebrow="ACCOUNT RECOVERY"
      title="Forgot your password?"
      description="Enter the email address linked to your account and we’ll send recovery instructions."
      sideTitle="A fresh start, securely."
      sideDescription="We’ll help you regain access without compromising the safety of your account."
    >
      <ForgotPasswordForm
        enabled={config.backendReady}
        notice={notice}
      />
    </AuthShell>
  );
}
