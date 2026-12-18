import { createServerClient } from "@supabase/ssr";
import { NextRequest, NextResponse } from "next/server";
import { getPublicAuthConfig } from "@/lib/auth/config";
import { REMEMBER_COOKIE } from "@/lib/auth/cookies";

const rememberedSessionSeconds = 30 * 24 * 60 * 60;

export async function proxy(request: NextRequest) {
  const config = getPublicAuthConfig();
  if (!config.backendReady || !config.supabaseUrl || !config.publishableKey) {
    return NextResponse.next({ request });
  }

  const rememberMe = request.cookies.get(REMEMBER_COOKIE)?.value === "1";
  const secure = process.env.NODE_ENV === "production";
  let response = NextResponse.next({ request });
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
        for (const { name, value } of cookiesToSet) {
          request.cookies.set(name, value);
        }
        response = NextResponse.next({ request });
        for (const { name, value, options } of cookiesToSet) {
          response.cookies.set(name, value, {
            ...options,
            httpOnly: true,
            secure,
            sameSite: "lax",
            path: "/",
            maxAge: rememberMe ? rememberedSessionSeconds : undefined,
          });
        }
        for (const [name, value] of Object.entries(headers)) {
          response.headers.set(name, value);
        }
      },
    },
  });

  try {
    await supabase.auth.getUser();
  } catch (error) {
    if (!(error instanceof TypeError)) throw error;
    console.error("Supabase session refresh is temporarily unavailable.");
  }
  response.headers.set("Cache-Control", "private, no-store, max-age=0");
  response.headers.set("Expires", "0");
  response.headers.set("Pragma", "no-cache");
  return response;
}

export const config = {
  matcher: [
    "/((?!_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)",
  ],
};
