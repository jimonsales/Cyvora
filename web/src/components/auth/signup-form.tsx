"use client";

import Link from "next/link";
import { useActionState } from "react";
import { signUpAction } from "@/app/(auth)/actions";
import type { FormState } from "@/lib/auth/types";
import { Field, FormMessage, PasswordField, SubmitButton } from "./form-controls";

const initialState: FormState = { status: "idle" };

export function SignupForm({
  enabled,
  termsUrl,
  privacyUrl,
}: {
  enabled: boolean;
  termsUrl: string | null;
  privacyUrl: string | null;
}) {
  const [state, formAction] = useActionState(signUpAction, initialState);

  if (state.status === "success") {
    return (
      <div className="confirmation-card">
        <span className="confirmation-icon" aria-hidden="true">✉</span>
        <h2>Check your inbox</h2>
        <p>{state.message}</p>
        <Link className="button button-primary" href="/login">Continue to sign in</Link>
      </div>
    );
  }

  return (
    <form action={formAction} className="auth-form">
      <div className="field-grid">
        <Field id="firstName" label="First name" autoComplete="given-name" maxLength={80} />
        <Field id="lastName" label="Last name" autoComplete="family-name" maxLength={80} />
      </div>
      <Field id="email" label="Email address" type="email" autoComplete="email" maxLength={254} />
      <PasswordField id="signup-password" name="password" label="Password" />
      <Field
        id="confirmPassword"
        label="Confirm password"
        type="password"
        autoComplete="new-password"
        maxLength={128}
      />
      <label className="check-label policy-check">
        <input type="checkbox" name="acceptPolicies" required />
        <span>
          I agree to the{" "}
          {termsUrl ? <a className="text-link" href={termsUrl} target="_blank" rel="noreferrer">Terms of Service</a> : "Terms of Service"}
          {" "}and{" "}
          {privacyUrl ? <a className="text-link" href={privacyUrl} target="_blank" rel="noreferrer">Privacy Policy</a> : "Privacy Policy"}.
          <small>Your acceptance is saved after you confirm your email and sign in.</small>
        </span>
      </label>
      <label className="check-label">
        <input type="checkbox" name="remember" />
        <span>Remember me on this device</span>
      </label>
      {!enabled && (
        <FormMessage
          status="error"
          message="Account creation needs Supabase, site URL, and current Terms and Privacy links and versions configured."
        />
      )}
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton disabled={!enabled}>Create account</SubmitButton>
      <p className="form-alternate">
        Already have an account? <Link className="text-link" href="/login">Sign in</Link>
      </p>
    </form>
  );
}
