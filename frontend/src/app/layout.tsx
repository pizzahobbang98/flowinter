import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Flowinter | 채용 진행 현황",
  description: "HR 담당자를 위한 채용 진행 현황입니다.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="ko">
      <body>{children}</body>
    </html>
  );
}
