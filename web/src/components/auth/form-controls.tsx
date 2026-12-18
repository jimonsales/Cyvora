"use client";

import { useFormStatus } from "react-dom";
import { useState, type ReactNode } from "react";
import { passwordRules } from "@/lib/auth/validation";

export function SubmitButton({
  children,
  disabled = false,
}: {
  children: ReactNode;
  disabled?: boolean;
}) {
  const { pending } = useFormStatus();
  return (
    <button className="button button-primary" type="submit" disabled={disabled || pending}>
      {pending ? <><span className="spinner" aria-hidden="true" /> Please wait…</> : children}
    </button>
  );
}

export function Field({
  id,
  label,
  type = "text",
  autoComplete,
  required = true,
  maxLength,
  autoCapitalize,
}: {
  id: string;
  label: string;
  type?: string;
  autoComplete?: string;
  required?: boolean;
  maxLength?: number;
  autoCapitalize?: string;
}) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        name={id}
        type={type}
        autoComplete={autoComplete}
        autoCapitalize={autoCapitalize}
        maxLength={maxLength}
        required={required}
      />
    </div>
  );
}

export function PasswordField({
  id,
  name = id,
  label,
  autoComplete = "new-password",
}: {
  id: string;
  name?: string;
  label: string;
  autoComplete?: string;
}) {
  const [password, setPassword] = useState("");
  const rules = passwordRules(password);

  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        name={name}
        type="password"
        autoComplete={autoComplete}
        maxLength={128}
        required
        value={password}
        onChange={(event) => setPassword(event.target.value)}
        aria-describedby={`${id}-guidance`}
      />
      <div className="password-meter" aria-hidden="true">
        {rules.map((passed, index) => (
          <span key={index} className={passed ? "meter-segment meter-segment-active" : "meter-segment"} />
        ))}
      </div>
      <ul className="password-guidance" id={`${id}-guidance`}>
        <li className={rules[0] ? "rule-passed" : ""}>At least 12 characters</li>
        <li className={rules.slice(1).filter(Boolean).length >= 3 ? "rule-passed" : ""}>
          Use 3 of: uppercase, lowercase, number, symbol
        </li>
      </ul>
    </div>
  );
}

export function FormMessage({
  status,
  message,
}: {
  status: "idle" | "error" | "success";
  message?: string;
}) {
  if (status === "idle" || !message) return null;
  return (
    <p
      className={`form-message ${status === "error" ? "form-message-error" : "form-message-success"}`}
      role={status === "error" ? "alert" : "status"}
    >
      {message}
    </p>
  );
}
