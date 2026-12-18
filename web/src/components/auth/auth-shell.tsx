import type { ReactNode } from "react";
import Link from "next/link";

export function AuthShell({
  children,
  eyebrow = "CYVORA SECURITY",
  title,
  description,
  sideTitle = "Security that starts with you.",
  sideDescription = "One secure place to protect your digital life, understand risk, and take action with confidence.",
}: {
  children: ReactNode;
  eyebrow?: string;
  title: string;
  description: string;
  sideTitle?: string;
  sideDescription?: string;
}) {
  return (
    <main className="auth-page">
      <section className="auth-panel" aria-labelledby="auth-title">
        <Link className="brand" href="/" aria-label="Cyvora home">
          <span className="brand-mark" aria-hidden="true">C</span>
          <span>cyvora</span>
        </Link>
        <div className="auth-content">
          <p className="eyebrow">{eyebrow}</p>
          <h1 id="auth-title">{title}</h1>
          <p className="auth-description">{description}</p>
          {children}
        </div>
        <p className="auth-footer">© {new Date().getFullYear()} Cyvora. All rights reserved.</p>
      </section>
      <aside className="auth-aside" aria-label="About Cyvora">
        <div className="aside-glow aside-glow-one" />
        <div className="aside-glow aside-glow-two" />
        <div className="aside-content">
          <div className="shield-mark" aria-hidden="true">
            <svg viewBox="0 0 64 72" fill="none">
              <path d="M32 4 57 14v19c0 16-10.5 28.5-25 35C17.5 61.5 7 49 7 33V14L32 4Z" />
              <path d="m22 35 7 7 14-15" />
            </svg>
          </div>
          <p className="aside-kicker">YOUR DIGITAL LIFE, PROTECTED</p>
          <h2>{sideTitle}</h2>
          <p>{sideDescription}</p>
          <div className="aside-points" aria-label="Cyvora values">
            <span><i aria-hidden="true" /> Privacy by design</span>
            <span><i aria-hidden="true" /> Clarity over complexity</span>
            <span><i aria-hidden="true" /> Protection that puts you first</span>
          </div>
        </div>
        <p className="aside-caption">A safer digital world starts here.</p>
      </aside>
    </main>
  );
}
