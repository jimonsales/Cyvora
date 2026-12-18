import { redirect } from "next/navigation";
import { AuthShell } from "@/components/auth/auth-shell";
import { LoginForm } from "@/components/auth/login-form";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { getAuthGuardResult } from "@/lib/auth/guard";

type LoginPageProps = {
  searchParams: Promise<{ status?: string }>;
};

const callbackNotices = new Map([
  ["callback_unavailable", "We couldn’t verify that sign-in link. Please sign in or request a new link."],
  ["link_expired", "That sign-in link is invalid or expired. Please sign in again."],
  ["temporarily_unavailable", "We couldn’t verify that link right now. Please try again shortly."],
]);

export default async function LoginPage({ searchParams }: LoginPageProps) {
  const auth = await getAuthGuardResult();
  if (auth.status === "authenticated") redirect("/auth/complete");
  if (auth.status === "mfa-required") redirect("/mfa");

  const config = getPublicAuthConfig();
  const { status } = await searchParams;
  const notice = status ? callbackNotices.get(status) : undefined;
  return (
    <AuthShell
      title="Welcome back"
      description="Sign in to your Cyvora account to continue."
    >
      <LoginForm enabled={config.backendReady} notice={notice} />
    </AuthShell>
  );
}
