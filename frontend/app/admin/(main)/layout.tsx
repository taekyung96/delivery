import type { ReactNode } from "react";
import { RoleGuardLayout } from "@/components/layout/RoleGuardLayout";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

/**
 * 운영자 화면 공통 레이아웃. 로그인한 운영자만 볼 수 있다. 로그인 화면(/admin/login)은 이 그룹 밖에 있다.
 */
export default function AdminMainLayout({ children }: { children: ReactNode }) {
    return (
        <RoleGuardLayout allowedRole="ADMIN" loginPath={LOGIN_PATH.ADMIN}>
            {children}
        </RoleGuardLayout>
    );
}
