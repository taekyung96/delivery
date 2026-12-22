import type { Metadata } from "next";
import { Noto_Sans_KR } from "next/font/google";
import { pretendard } from "./fonts/pretendard";
import "./globals.css";
import { Toast, ToastProvider } from "@/components/common/Toast";

// 디자인 시스템 대체 글꼴(Pretendard가 없는 글자용). 본문 400, 라벨 500, 강조 700 세 굵기만 받는다.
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
        <html
            lang="ko"
            className={`h-full ${pretendard.variable} ${notoSansKr.variable}`}
        >
            <body className="flex min-h-full flex-col">
                {/* 저장·삭제·전환 결과 토스트는 역할(손님·사장님·운영자)과 무관하게 화면 하나에 공통으로 떠 있는다 (F2) */}
                <ToastProvider>
                    {children}
                    <Toast />
                </ToastProvider>
            </body>
        </html>
    );
}
