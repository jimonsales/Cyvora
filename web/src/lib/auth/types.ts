export type FormState =
  | { status: "idle" }
  | { status: "error"; message: string; field?: string }
  | { status: "success"; message: string };

export type MfaChallengeState =
  | { status: "idle" }
  | { status: "error"; message: string }
  | {
      status: "challenge";
      factorId: string;
      challengeId: string;
      factorType: "totp" | "phone";
    };

export type ConsentKey = "terms_of_service" | "privacy_policy";

export type AuthUser = {
  id: string;
  email?: string;
  app_metadata?: Record<string, unknown>;
  factors?: Array<{ factor_type?: string; status?: string }>;
};
