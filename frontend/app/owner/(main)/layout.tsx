import type { ReactNode } from "react";
import { RoleGuardLayout } from "@/components/layout/RoleGuardLayout";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

// 화면을 보여주기 전에 로그인 여부를 먼저 확인해야 해서 즉시 렌더링할 수 없다 (Next 16 instant 검증 끔)
export const instant = false;

/**
 * 사장님 화면 공통 레이아웃. 로그인한 사장님만 볼 수 있다. 로그인 화면(/owner/login)은 이 그룹 밖에 있다.
 */
export default function OwnerMainLayout({ children }: { children: ReactNode }) {
    return (
        <RoleGuardLayout allowedRole="OWNER" loginPath={LOGIN_PATH.OWNER}>
            {children}
        </RoleGuardLayout>
    );
}
