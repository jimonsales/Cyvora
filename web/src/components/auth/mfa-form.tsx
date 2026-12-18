"use client";

import { useActionState } from "react";
import {
  startMfaChallengeAction,
  verifyMfaAction,
} from "@/app/(auth)/actions";
import type { FormState, MfaChallengeState } from "@/lib/auth/types";
import { FormMessage, SubmitButton } from "./form-controls";

const initialChallenge: MfaChallengeState = { status: "idle" };
const initialVerify: FormState = { status: "idle" };

export function MfaForm() {
  const [challenge, startChallenge] = useActionState(
    startMfaChallengeAction,
    initialChallenge,
  );
  const [verification, verify] = useActionState(verifyMfaAction, initialVerify);

  if (challenge.status === "challenge") {
    return (
      <div className="auth-form">
        <p className="mfa-instructions">
          {challenge.factorType === "phone"
            ? "A verification code was sent to your registered phone."
            : "Open your authenticator app to get a verification code."}
        </p>
        <form action={verify} className="auth-form">
          <input type="hidden" name="factorId" value={challenge.factorId} />
          <input type="hidden" name="challengeId" value={challenge.challengeId} />
          <div className="field">
            <label htmlFor="mfa-code">Verification code</label>
            <input
              id="mfa-code"
              name="code"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              pattern="[0-9]{6,8}"
              minLength={6}
              maxLength={8}
              required
              autoFocus
            />
          </div>
          <FormMessage
            status={verification.status}
            message={verification.status === "idle" ? undefined : verification.message}
          />
          <SubmitButton>Verify and continue</SubmitButton>
        </form>
        <form action={startChallenge} className="secondary-form">
          <SubmitButton>Send a new code</SubmitButton>
        </form>
      </div>
    );
  }

  return (
    <form action={startChallenge} className="auth-form">
      <p className="mfa-instructions">
        Your account requires an additional verification step to finish signing in.
      </p>
      <FormMessage
        status={challenge.status}
        message={challenge.status === "idle" ? undefined : challenge.message}
      />
      <SubmitButton>Continue to verification</SubmitButton>
    </form>
  );
}
