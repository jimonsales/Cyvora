import { createServerClient } from "@supabase/ssr";
import { NextRequest, NextResponse } from "next/server";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { RECOVERY_COOKIE, REMEMBER_COOKIE } from "@/lib/auth/cookies";

const noStore = "private, no-store, max-age=0";
const rememberedSessionSeconds = 30 * 24 * 60 * 60;

function redirectTo(path: string, origin: string) {
  const response = NextResponse.redirect(new URL(path, origin));
  response.headers.set("Cache-Control", noStore);
  return response;
}

export async function GET(request: NextRequest) {
  const config = getPublicAuthConfig();
  const origin = config.siteUrl ?? request.nextUrl.origin;
  const next = request.nextUrl.searchParams.get("next");
  const code = request.nextUrl.searchParams.get("code");
  const tokenHash = request.nextUrl.searchParams.get("token_hash");
  const typeValue = request.nextUrl.searchParams.get("type");
  const allowedTypes = ["email", "recovery", "signup", "email_change", "invite", "magiclink"] as const;
  const type = allowedTypes.find((candidate) => candidate === typeValue);
  const destination = next === "/reset-password" || type === "recovery"
    ? "/reset-password"
    : "/auth/complete";

  if (
    !config.backendReady ||
    !config.supabaseUrl ||
    !config.publishableKey ||
    (!code && !(tokenHash && type))
  ) {
    return redirectTo("/login?status=callback_unavailable", origin);
  }

  const response = redirectTo(destination, origin);
  const secure = process.env.NODE_ENV === "production";
  const supabase = createServerClient(config.supabaseUrl, config.publishableKey, {
    cookieOptions: {
      httpOnly: true,
      secure,
      sameSite: "lax",
      path: "/",
    },
    cookies: {
      getAll() {
        return request.cookies.getAll();
      },
      setAll(cookiesToSet, headers) {
        for (const { name, value, options } of cookiesToSet) {
          response.cookies.set(name, value, {
            ...options,
            httpOnly: true,
            secure,
            sameSite: "lax",
            path: "/",
            maxAge: request.cookies.get(REMEMBER_COOKIE)?.value === "1"
              ? rememberedSessionSeconds
              : undefined,
          });
        }
        for (const [name, value] of Object.entries(headers)) {
          response.headers.set(name, value);
        }
      },
    },
  });

  let exchangeError;
  try {
    if (code) {
      const { error } = await supabase.auth.exchangeCodeForSession(code);
      exchangeError = error;
    } else if (tokenHash && type) {
      const { error } = await supabase.auth.verifyOtp({
        token_hash: tokenHash,
        type,
      });
      exchangeError = error;
    }
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
    return redirectTo(
      destination === "/reset-password"
        ? "/forgot-password?status=temporarily_unavailable"
        : "/login?status=temporarily_unavailable",
      origin,
    );
  }

  if (exchangeError) {
    return redirectTo(
      destination === "/reset-password"
        ? "/forgot-password?status=link_expired"
        : "/login?status=link_expired",
      origin,
    );
  }

  if (destination === "/reset-password") {
    response.cookies.set(RECOVERY_COOKIE, "1", {
      httpOnly: true,
      secure,
      sameSite: "lax",
      path: "/",
      maxAge: 15 * 60,
    });
  }
  response.headers.set("Cache-Control", noStore);
  return response;
}
