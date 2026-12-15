import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
    title: "배달 주문·결제",
    description: "배달 주문·결제 사이드 프로젝트",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
    return (
        <html lang="ko" className="h-full">
            <body className="flex min-h-full flex-col">{children}</body>
        </html>
    );
}
