import { Suspense } from "react";
import { StaffRoute } from "./_components/StaffRoute";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/** 운영자·권한. "/admin/staff?tab=staff|roles|menus" 경로. */
export default function AdminStaffPage({
    searchParams,
}: {
    searchParams: Promise<{ tab?: string; roleId?: string }>;
}) {
    return (
        <Suspense fallback={null}>
            <StaffRouteParams searchParams={searchParams} />
        </Suspense>
    );
}

async function StaffRouteParams({
    searchParams,
}: {
    searchParams: Promise<{ tab?: string; roleId?: string }>;
}) {
    const { tab, roleId } = await searchParams;
    return <StaffRoute tab={tab} roleId={Number(roleId) || null} />;
}
