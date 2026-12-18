import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: {
    default: "Cyvora | Personal Digital Security",
    template: "%s | Cyvora",
  },
  description: "Protect your digital life with Cyvora.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
