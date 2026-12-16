import type { Metadata } from "next";
import { Noto_Sans_KR } from "next/font/google";
import "./globals.css";

// 디자인 시스템 글꼴. 본문 400, 라벨 500, 강조 700 세 굵기만 받아 내려받는 용량을 줄인다.
const notoSansKr = Noto_Sans_KR({
    subsets: ["latin"],
    weight: ["400", "500", "700"],
    variable: "--font-noto-sans-kr",
});

export const metadata: Metadata = {
    title: "배달 주문·결제",
    description: "배달 주문·결제 사이드 프로젝트",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <html lang="ko" className={`h-full ${notoSansKr.variable}`}>
            <body className="flex min-h-full flex-col">{children}</body>
        </html>
    );
}
