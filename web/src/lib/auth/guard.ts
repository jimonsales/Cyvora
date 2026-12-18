import "server-only";

import type { SupabaseClient, User } from "@supabase/supabase-js";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { createSupabaseServerClient } from "@/lib/supabase/server";

export type AuthGuardResult =
  | { status: "unconfigured" }
  | { status: "signed-out" }
  | { status: "unavailable" }
  | { status: "mfa-required"; supabase: SupabaseClient; user: User }
  | { status: "authenticated"; supabase: SupabaseClient; user: User };

export async function getAuthGuardResult(): Promise<AuthGuardResult> {
  if (!getPublicAuthConfig().backendReady) return { status: "unconfigured" };

  const supabase = await createSupabaseServerClient({ readOnly: true });
  let userResult;
  try {
    userResult = await supabase.auth.getUser();
  } catch (error) {
    if (error instanceof TypeError) return { status: "unavailable" };
    throw error;
  }

  if (userResult.error) {
    if (userResult.error.name === "AuthSessionMissingError") {
      return { status: "signed-out" };
    }
    return { status: "unavailable" };
  }
  if (!userResult.data.user) return { status: "signed-out" };

  let assurance;
  try {
    assurance = await supabase.auth.mfa.getAuthenticatorAssuranceLevel();
  } catch (error) {
    if (error instanceof TypeError) return { status: "unavailable" };
    throw error;
  }
  if (assurance.error) return { status: "unavailable" };

  if (
    assurance.data.nextLevel === "aal2" &&
    assurance.data.currentLevel !== "aal2"
  ) {
    return { status: "mfa-required", supabase, user: userResult.data.user };
  }
  return { status: "authenticated", supabase, user: userResult.data.user };
}
