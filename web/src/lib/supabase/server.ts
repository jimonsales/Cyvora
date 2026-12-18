import "server-only";

import { createServerClient } from "@supabase/ssr";
import type { CookieMethodsServer } from "@supabase/ssr";
import { cookies } from "next/headers";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { RECOVERY_COOKIE, REMEMBER_COOKIE } from "@/lib/auth/cookies";

export { RECOVERY_COOKIE, REMEMBER_COOKIE } from "@/lib/auth/cookies";

const rememberedSessionSeconds = 30 * 24 * 60 * 60;

export async function createSupabaseServerClient(options?: {
  readOnly?: boolean;
  rememberMe?: boolean;
}) {
  const config = getPublicAuthConfig();
  if (!config.backendReady || !config.supabaseUrl || !config.publishableKey) {
    throw new Error("AUTH_BACKEND_NOT_CONFIGURED");
  }

  const cookieStore = await cookies();
  const rememberMe = options?.rememberMe ??
    cookieStore.get(REMEMBER_COOKIE)?.value === "1";
  const secure = process.env.NODE_ENV === "production";

  const cookieMethods: CookieMethodsServer = {
    getAll() {
      return cookieStore.getAll();
    },
  };

  if (!options?.readOnly) {
    cookieMethods.setAll = (cookiesToSet) => {
      for (const { name, value, options: cookieOptions } of cookiesToSet) {
        cookieStore.set(name, value, {
          ...cookieOptions,
          httpOnly: true,
          secure,
          sameSite: "lax",
          path: "/",
          maxAge: rememberMe ? rememberedSessionSeconds : undefined,
        });
      }
    };
  }

  return createServerClient(config.supabaseUrl, config.publishableKey, {
    cookieOptions: {
      httpOnly: true,
      secure,
      sameSite: "lax",
      path: "/",
    },
    cookies: cookieMethods,
  });
}

export async function setRememberPreference(rememberMe: boolean) {
  const cookieStore = await cookies();
  cookieStore.set(REMEMBER_COOKIE, rememberMe ? "1" : "0", {
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "lax",
    path: "/",
    ...(rememberMe ? { maxAge: rememberedSessionSeconds } : {}),
  });
}

export async function clearAuthFlowCookies() {
  const cookieStore = await cookies();
  cookieStore.delete(REMEMBER_COOKIE);
  cookieStore.delete(RECOVERY_COOKIE);
}
