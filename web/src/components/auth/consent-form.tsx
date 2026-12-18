"use client";

import { useActionState } from "react";
import { saveConsentAction } from "@/app/(auth)/actions";
import type { FormState } from "@/lib/auth/types";
import { FormMessage, SubmitButton } from "./form-controls";

const initialState: FormState = { status: "idle" };

export function ConsentForm({
  termsUrl,
  privacyUrl,
  enabled,
}: {
  termsUrl: string | null;
  privacyUrl: string | null;
  enabled: boolean;
}) {
  const [state, formAction] = useActionState(saveConsentAction, initialState);
  return (
    <form action={formAction} className="auth-form">
      <label className="check-label policy-check">
        <input type="checkbox" name="acceptTerms" required />
        <span>
          I accept the{" "}
          {termsUrl ? <a className="text-link" href={termsUrl} target="_blank" rel="noreferrer">Terms of Service</a> : "Terms of Service"}.
        </span>
      </label>
      <label className="check-label policy-check">
        <input type="checkbox" name="acceptPrivacy" required />
        <span>
          I acknowledge the{" "}
          {privacyUrl ? <a className="text-link" href={privacyUrl} target="_blank" rel="noreferrer">Privacy Policy</a> : "Privacy Policy"}.
        </span>
      </label>
      {!enabled && (
        <FormMessage status="error" message="Consent cannot be saved until the current policy links and versions are configured." />
      )}
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton disabled={!enabled}>Accept and continue</SubmitButton>
    </form>
  );
}
