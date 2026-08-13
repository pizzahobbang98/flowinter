import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Flowinter | HR 채용 운영 대시보드",
  description: "HR 담당자를 위한 채용 운영 현황 대시보드입니다.",
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="ko">
      <body>{children}</body>
    </html>
  );
}
