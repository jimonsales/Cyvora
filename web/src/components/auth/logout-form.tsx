"use client";

import { useActionState } from "react";
import { logoutAction } from "@/app/(auth)/actions";
import type { FormState } from "@/lib/auth/types";
import { FormMessage, SubmitButton } from "./form-controls";

export function LogoutForm() {
  const [state, formAction] = useActionState(logoutAction, { status: "idle" } satisfies FormState);
  return (
    <form action={formAction} className="auth-form">
      <FormMessage status={state.status} message={state.status === "idle" ? undefined : state.message} />
      <SubmitButton>Sign out</SubmitButton>
    </form>
  );
}
