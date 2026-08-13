import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Flowinter | HR Dashboard",
  description: "Recruitment operations dashboard for HR teams.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
