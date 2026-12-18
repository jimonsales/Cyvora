"use client";

import Link from "next/link";
import { useActionState } from "react";
import { loginAction } from "@/app/(auth)/actions";
import type { FormState } from "@/lib/auth/types";
import { Field, FormMessage, SubmitButton } from "./form-controls";

const initialState: FormState = { status: "idle" };

export function LoginForm({
  enabled,
  notice,
}: {
  enabled: boolean;
  notice?: string;
}) {
  const [state, formAction] = useActionState(loginAction, initialState);

  return (
    <form action={formAction} className="auth-form">
      {notice && <FormMessage status="error" message={notice} />}
      <Field id="email" label="Email address" type="email" autoComplete="email" maxLength={254} />
      <Field id="password" label="Password" type="password" autoComplete="current-password" maxLength={128} />
      <div className="form-row">
        <label className="check-label">
          <input type="checkbox" name="remember" />
          <span>Remember me</span>
        </label>
        <Link className="text-link" href="/forgot-password">Forgot password?</Link>
      </div>
      {!enabled && (
        <FormMessage status="error" message="Sign in is unavailable until the Supabase URL, public key, and site URL are configured." />
      )}
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton disabled={!enabled}>Sign in</SubmitButton>
      <p className="form-alternate">
        New to Cyvora? <Link className="text-link" href="/signup">Create an account</Link>
      </p>
    </form>
  );
}
