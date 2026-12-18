type AuthFailure = {
  code?: string;
  status?: number;
};

export function signInErrorMessage(error: AuthFailure) {
  if (error.status === 429 || error.code === "over_request_rate_limit") {
    return "Too many sign-in attempts. Wait a moment and try again.";
  }
  if (error.code === "email_not_confirmed") {
    return "Confirm your email address before signing in.";
  }
  if (error.code === "invalid_credentials") {
    return "The email or password is incorrect.";
  }
  return "We couldn't sign you in right now. Check your connection and try again.";
}

export function signUpErrorMessage(error: AuthFailure) {
  if (error.status === 429 || error.code === "over_request_rate_limit") {
    return "Too many account requests. Wait a moment before trying again.";
  }
  if (error.code === "weak_password") {
    return "Choose a stronger password that meets the password requirements.";
  }
  return "We couldn't create your account right now. Check your details and try again.";
}

export function recoveryErrorMessage(error: AuthFailure) {
  if (error.status === 429 || error.code === "over_request_rate_limit") {
    return "Too many recovery requests. Wait a moment and try again.";
  }
  return "We couldn't send recovery instructions right now. Try again shortly.";
}
