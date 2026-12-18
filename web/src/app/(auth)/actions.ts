"use server";

import { redirect } from "next/navigation";
import { getPublicAuthConfig } from "@/lib/auth/config";
import {
  recoveryErrorMessage,
  signInErrorMessage,
  signUpErrorMessage,
} from "@/lib/auth/errors";
import {
  isStrongPassword,
  isValidEmail,
  isValidName,
  isValidTotpCode,
  PASSWORD_MAX_LENGTH,
} from "@/lib/auth/validation";
import type { FormState, MfaChallengeState } from "@/lib/auth/types";
import { saveCurrentConsents } from "@/lib/auth/consent";
import {
  clearAuthFlowCookies,
  createSupabaseServerClient,
  RECOVERY_COOKIE,
  setRememberPreference,
} from "@/lib/supabase/server";
import { cookies } from "next/headers";

const serviceUnavailable =
  "Cyvora authentication is temporarily unavailable. Please try again shortly.";

function getCallbackUrl(next: "auth/complete" | "reset-password") {
  const config = getPublicAuthConfig();
  if (!config.siteUrl) return null;
  const url = new URL("/auth/callback", config.siteUrl);
  url.searchParams.set("next", `/${next}`);
  return url.toString();
}

function validBackendConfig() {
  return getPublicAuthConfig().backendReady;
}

async function getActionUser(supabase: Awaited<ReturnType<typeof createSupabaseServerClient>>) {
  try {
    const { data, error } = await supabase.auth.getUser();
    if (error?.name === "AuthSessionMissingError" || (!error && !data.user)) {
      return { status: "signed-out" as const };
    }
    if (error) return { status: "unavailable" as const };
    return { status: "authenticated" as const, user: data.user };
  } catch (error) {
    if (error instanceof TypeError) return { status: "unavailable" as const };
    throw error;
  }
}

export async function loginAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  const email = String(formData.get("email") ?? "").trim();
  const password = String(formData.get("password") ?? "");
  const rememberMe = formData.get("remember") === "on";

  if (!isValidEmail(email)) {
    return { status: "error", message: "Enter a valid email address.", field: "email" };
  }
  if (!password || password.length > PASSWORD_MAX_LENGTH) {
    return { status: "error", message: "Enter your password.", field: "password" };
  }
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }

  await setRememberPreference(rememberMe);
  const supabase = await createSupabaseServerClient({ rememberMe });
  let result;
  try {
    result = await supabase.auth.signInWithPassword({ email, password });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }

  if (result.error) {
    return {
      status: "error",
      message: signInErrorMessage(result.error),
    };
  }

  let assurance;
  try {
    assurance = await supabase.auth.mfa.getAuthenticatorAssuranceLevel();
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
  }

  if (
    assurance?.data?.nextLevel === "aal2" &&
    assurance.data.currentLevel !== "aal2"
  ) {
    redirect("/mfa");
  }
  redirect("/auth/complete");
}

export async function signUpAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  const firstName = String(formData.get("firstName") ?? "").trim();
  const lastName = String(formData.get("lastName") ?? "").trim();
  const email = String(formData.get("email") ?? "").trim();
  const password = String(formData.get("password") ?? "");
  const confirmPassword = String(formData.get("confirmPassword") ?? "");

  if (!isValidName(firstName)) {
    return { status: "error", message: "Enter your first name.", field: "firstName" };
  }
  if (!isValidName(lastName)) {
    return { status: "error", message: "Enter your last name.", field: "lastName" };
  }
  if (!isValidEmail(email)) {
    return { status: "error", message: "Enter a valid email address.", field: "email" };
  }
  if (!isStrongPassword(password)) {
    return {
      status: "error",
      message: "Choose a password that meets all the listed requirements.",
      field: "password",
    };
  }
  if (password !== confirmPassword) {
    return { status: "error", message: "Passwords do not match.", field: "confirmPassword" };
  }
  if (!getPublicAuthConfig().backendReady) {
    return { status: "error", message: serviceUnavailable };
  }
  if (!getPublicAuthConfig().legalReady) {
    return {
      status: "error",
      message: "Account creation is unavailable until the Terms and Privacy links are configured.",
    };
  }
  if (formData.get("acceptPolicies") !== "on") {
    return {
      status: "error",
      message: "Accept the Terms of Service and Privacy Policy to continue.",
      field: "acceptPolicies",
    };
  }

  const emailRedirectTo = getCallbackUrl("auth/complete");
  if (!emailRedirectTo) {
    return { status: "error", message: serviceUnavailable };
  }

  const rememberMe = formData.get("remember") === "on";
  await setRememberPreference(rememberMe);
  const supabase = await createSupabaseServerClient({ rememberMe });
  let result;
  try {
    result = await supabase.auth.signUp({
      email,
      password,
      options: {
        data: { first_name: firstName, last_name: lastName },
        emailRedirectTo,
      },
    });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }

  if (result.error) {
    return { status: "error", message: signUpErrorMessage(result.error) };
  }

  if (!result.data.session) {
    return {
      status: "success",
      message: "Check your inbox for a confirmation link. After confirming, sign in to finish setting up your account.",
    };
  }

  let saved = false;
  try {
    saved = await saveCurrentConsents(supabase);
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
  }
  redirect(saved ? "/auth/complete" : "/consent");
}

export async function forgotPasswordAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  const email = String(formData.get("email") ?? "").trim();
  if (!isValidEmail(email)) {
    return { status: "error", message: "Enter a valid email address.", field: "email" };
  }
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }

  const redirectTo = getCallbackUrl("reset-password");
  if (!redirectTo) return { status: "error", message: serviceUnavailable };

  const supabase = await createSupabaseServerClient({ readOnly: true });
  let result;
  try {
    result = await supabase.auth.resetPasswordForEmail(email, { redirectTo });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: recoveryErrorMessage({}) };
    }
    throw error;
  }

  if (result.error) {
    return { status: "error", message: recoveryErrorMessage(result.error) };
  }
  return {
    status: "success",
    message: "If an account uses that email, recovery instructions will arrive shortly.",
  };
}

export async function resetPasswordAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  const password = String(formData.get("password") ?? "");
  const confirmPassword = String(formData.get("confirmPassword") ?? "");
  const cookieStore = await cookies();

  if (cookieStore.get(RECOVERY_COOKIE)?.value !== "1") {
    return {
      status: "error",
      message: "This recovery link is invalid or expired. Request a new one.",
    };
  }
  if (!isStrongPassword(password)) {
    return {
      status: "error",
      message: "Choose a password that meets all the listed requirements.",
      field: "password",
    };
  }
  if (password !== confirmPassword) {
    return { status: "error", message: "Passwords do not match.", field: "confirmPassword" };
  }
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }

  const supabase = await createSupabaseServerClient();
  let result;
  try {
    result = await supabase.auth.updateUser({ password });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  if (result.error) {
    return {
      status: "error",
      message: "The recovery link is invalid or expired. Request a new one.",
    };
  }

  const cookieStoreAfterUpdate = await cookies();
  cookieStoreAfterUpdate.delete(RECOVERY_COOKIE);
  redirect("/auth/complete");
}

export async function saveConsentAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  if (
    formData.get("acceptTerms") !== "on" ||
    formData.get("acceptPrivacy") !== "on"
  ) {
    return {
      status: "error",
      message: "Accept both policies to continue.",
    };
  }

  const config = getPublicAuthConfig();
  if (!config.backendReady) {
    return { status: "error", message: serviceUnavailable };
  }
  if (!config.legalReady) {
    return { status: "error", message: "The current policy links are not configured." };
  }
  const supabase = await createSupabaseServerClient();
  const auth = await getActionUser(supabase);
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "unavailable") return { status: "error", message: serviceUnavailable };

  let saved = false;
  try {
    saved = await saveCurrentConsents(supabase);
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
  }
  if (!saved) {
    return {
      status: "error",
      message: "We couldn't save your consent. Check your connection and try again.",
    };
  }
  redirect("/auth/complete");
}

export async function startMfaChallengeAction(
  _previousState: MfaChallengeState,
  _formData: FormData,
): Promise<MfaChallengeState> {
  void _previousState;
  void _formData;
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }
  const supabase = await createSupabaseServerClient();
  const auth = await getActionUser(supabase);
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "unavailable") {
    return { status: "error", message: serviceUnavailable };
  }

  let factorResult;
  try {
    factorResult = await supabase.auth.mfa.listFactors();
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  const { data: factors, error: factorsError } = factorResult;
  if (factorsError) {
    return { status: "error", message: "We couldn't load your verified sign-in factors." };
  }
  const factor = factors.totp.find((item) => item.status === "verified") ??
    factors.phone.find((item) => item.status === "verified");
  if (!factor) {
    return { status: "error", message: "No verified multi-factor method is available for this account." };
  }

  let challengeResult;
  try {
    challengeResult = await supabase.auth.mfa.challenge({ factorId: factor.id });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  const { data: challenge, error: challengeError } = challengeResult;
  if (challengeError) {
    return { status: "error", message: "We couldn't start verification. Try again shortly." };
  }
  return {
    status: "challenge",
    factorId: factor.id,
    challengeId: challenge.id,
    factorType: factor.factor_type,
  };
}

export async function verifyMfaAction(
  _previousState: FormState,
  formData: FormData,
): Promise<FormState> {
  const factorId = String(formData.get("factorId") ?? "");
  const challengeId = String(formData.get("challengeId") ?? "");
  const code = String(formData.get("code") ?? "");
  if (!factorId || !challengeId || !isValidTotpCode(code)) {
    return { status: "error", message: "Enter the verification code from your authenticator or phone." };
  }
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }

  const supabase = await createSupabaseServerClient();
  const auth = await getActionUser(supabase);
  if (auth.status === "signed-out") redirect("/login");
  if (auth.status === "unavailable") {
    return { status: "error", message: serviceUnavailable };
  }

  let factorResult;
  try {
    factorResult = await supabase.auth.mfa.listFactors();
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  const { data: factors, error: factorsError } = factorResult;
  if (factorsError) {
    return { status: "error", message: "We couldn't verify your sign-in factor. Try again." };
  }
  const isVerifiedFactor = [...factors.totp, ...factors.phone].some(
    (factor) => factor.id === factorId && factor.status === "verified",
  );
  if (!isVerifiedFactor) {
    return { status: "error", message: "This sign-in factor is no longer available. Start again." };
  }

  let verifyResult;
  try {
    verifyResult = await supabase.auth.mfa.verify({ factorId, challengeId, code });
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  const { error } = verifyResult;
  if (error) {
    return { status: "error", message: "That code is invalid or expired. Try again." };
  }
  let assuranceResult;
  try {
    assuranceResult = await supabase.auth.mfa.getAuthenticatorAssuranceLevel();
  } catch (error) {
    if (error instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw error;
  }
  const { data: assurance, error: assuranceError } = assuranceResult;
  if (assuranceError || assurance.currentLevel !== "aal2") {
    return { status: "error", message: "Multi-factor verification was not completed. Try again." };
  }
  redirect("/auth/complete");
}

export async function logoutAction(
  _previousState: FormState,
  _formData: FormData,
): Promise<FormState> {
  void _previousState;
  void _formData;
  if (!validBackendConfig()) {
    return { status: "error", message: serviceUnavailable };
  }
  const supabase = await createSupabaseServerClient();
  let error;
  try {
    ({ error } = await supabase.auth.signOut());
  } catch (caught) {
    if (caught instanceof TypeError) {
      return { status: "error", message: serviceUnavailable };
    }
    throw caught;
  }
  if (error) {
    return { status: "error", message: "We couldn't sign you out. Please try again." };
  }
  await clearAuthFlowCookies();
  redirect("/login");
}
