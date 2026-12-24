import type { ReactNode } from "react";
import { CustomerLayout } from "@/components/layout/CustomerLayout";

/** 손님 화면 공통 틀. 로그인 화면(/login)은 이 그룹 밖에 있다. */
export default function CustomerMainLayout({
    children,
}: {
    children: ReactNode;
}) {
    return <CustomerLayout>{children}</CustomerLayout>;
}
