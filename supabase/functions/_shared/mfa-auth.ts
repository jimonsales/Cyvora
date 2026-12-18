type AuthFactor = {
  status?: string;
};

type AuthUser = {
  factors?: AuthFactor[] | null;
  app_metadata?: object | null;
};

export type MfaBlockReason = 'enrollment_required' | 'challenge_required';

type AccessTokenClaims = {
  aal?: unknown;
  app_metadata?: unknown;
};

function accessTokenClaims(accessToken: string): AccessTokenClaims | null {
  const encodedPayload = accessToken.split('.')[1];
  if (!encodedPayload) return null;

  try {
    const normalized = encodedPayload.replace(/-/g, '+').replace(/_/g, '/');
    const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=');
    return JSON.parse(atob(padded)) as AccessTokenClaims;
  } catch {
    return null;
  }
}

function appMetadataRole(appMetadata: unknown): string {
  if (
    appMetadata !== null &&
    typeof appMetadata === 'object' &&
    'role' in appMetadata &&
    typeof appMetadata.role === 'string'
  ) {
    return appMetadata.role;
  }
  return '';
}

export function requiresMfaChallenge(
  user: AuthUser,
  accessToken: string,
): boolean {
  return mfaBlockReason(user, accessToken) !== null;
}

export function mfaBlockReason(
  user: AuthUser,
  accessToken: string,
): MfaBlockReason | null {
  const hasVerifiedFactor =
    user.factors?.some((factor) => factor.status === 'verified') ?? false;
  const claims = accessTokenClaims(accessToken);
  const privilegedRoles = [
    'super_admin',
    'admin',
    'moderator',
    'support_admin',
  ];
  const isPrivilegedAdmin = privilegedRoles.includes(
    appMetadataRole(user.app_metadata),
  ) || privilegedRoles.includes(appMetadataRole(claims?.app_metadata));
  const aal = typeof claims?.aal === 'string' ? claims.aal : null;

  if (isPrivilegedAdmin && !hasVerifiedFactor) return 'enrollment_required';
  if (hasVerifiedFactor && aal !== 'aal2') {
    return 'challenge_required';
  }
  return null;
}
