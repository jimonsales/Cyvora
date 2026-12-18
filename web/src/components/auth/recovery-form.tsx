"use client";

import Link from "next/link";
import { useActionState } from "react";
import { forgotPasswordAction, resetPasswordAction } from "@/app/(auth)/actions";
import type { FormState } from "@/lib/auth/types";
import { Field, FormMessage, PasswordField, SubmitButton } from "./form-controls";

const initialState: FormState = { status: "idle" };

export function ForgotPasswordForm({
  enabled,
  notice,
}: {
  enabled: boolean;
  notice?: string;
}) {
  const [state, formAction] = useActionState(forgotPasswordAction, initialState);

  if (state.status === "success") {
    return (
      <div className="confirmation-card">
        <span className="confirmation-icon" aria-hidden="true">✉</span>
        <h2>Check your inbox</h2>
        <p>{state.message}</p>
        <Link className="button button-primary" href="/login">Back to sign in</Link>
      </div>
    );
  }

  return (
    <form action={formAction} className="auth-form">
      {notice && <FormMessage status="error" message={notice} />}
      <Field id="email" label="Email address" type="email" autoComplete="email" maxLength={254} />
      {!enabled && (
        <FormMessage status="error" message="Password recovery is unavailable until Supabase and the site URL are configured." />
      )}
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton disabled={!enabled}>Send recovery link</SubmitButton>
      <p className="form-alternate"><Link className="text-link" href="/login">Back to sign in</Link></p>
    </form>
  );
}

export function ResetPasswordForm({ enabled }: { enabled: boolean }) {
  const [state, formAction] = useActionState(resetPasswordAction, initialState);
  return (
    <form action={formAction} className="auth-form">
      <PasswordField id="reset-password" name="password" label="New password" />
      <PasswordField id="confirmPassword" label="Confirm new password" />
      {!enabled && (
        <FormMessage status="error" message="This recovery link is invalid or expired. Request a new one." />
      )}
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton disabled={!enabled}>Update password</SubmitButton>
      <p className="form-alternate"><Link className="text-link" href="/forgot-password">Request another recovery link</Link></p>
    </form>
  );
}
