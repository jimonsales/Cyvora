export const PASSWORD_MIN_LENGTH = 12;
export const PASSWORD_MAX_LENGTH = 128;
export const NAME_MAX_LENGTH = 80;

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const controlCharacters = /[\u0000-\u001f\u007f]/;

export function isValidEmail(value: string) {
  const email = value.trim();
  return email.length <= 254 && emailPattern.test(email);
}

export function passwordRules(password: string) {
  return [
    password.length >= PASSWORD_MIN_LENGTH,
    /[a-z]/.test(password),
    /[A-Z]/.test(password),
    /\d/.test(password),
    /[^A-Za-z0-9]/.test(password),
  ];
}

export function isStrongPassword(password: string) {
  return password.length <= PASSWORD_MAX_LENGTH &&
    passwordRules(password).filter(Boolean).length >= 4;
}

export function isValidName(value: string) {
  const name = value.trim();
  return name.length > 0 &&
    name.length <= NAME_MAX_LENGTH &&
    !controlCharacters.test(name);
}

export function isValidTotpCode(value: string) {
  return /^\d{6,8}$/.test(value);
}
