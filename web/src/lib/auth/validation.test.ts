import { describe, expect, it } from "vitest";
import {
  isStrongPassword,
  isValidEmail,
  isValidName,
  isValidTotpCode,
  passwordRules,
} from "./validation";

describe("authentication input validation", () => {
  it("trims and validates email addresses without accepting oversized input", () => {
    expect(isValidEmail("  person@example.com  ")).toBe(true);
    expect(isValidEmail("person@localhost")).toBe(false);
    expect(isValidEmail(`${"a".repeat(250)}@example.com`)).toBe(false);
  });

  it("requires a 12-character password and three complexity classes", () => {
    expect(passwordRules("abcdefghijkl1!")[0]).toBe(true);
    expect(isStrongPassword("abcdefghijkl1!")).toBe(true);
    expect(isStrongPassword("Abcdefghijkl")).toBe(false);
    expect(isStrongPassword("A".repeat(129) + "a1!")).toBe(false);
  });

  it("accepts readable Unicode names but rejects empty and control-character names", () => {
    expect(isValidName(" Zoë ")).toBe(true);
    expect(isValidName("  ")).toBe(false);
    expect(isValidName("First\nLast")).toBe(false);
  });

  it("accepts only six-to-eight digit verification codes", () => {
    expect(isValidTotpCode("123456")).toBe(true);
    expect(isValidTotpCode("12345678")).toBe(true);
    expect(isValidTotpCode("12345")).toBe(false);
    expect(isValidTotpCode("12345a")).toBe(false);
  });
});
