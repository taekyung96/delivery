"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { useAdminMenu } from "@/components/layout/AdminMenuContext";
import { AdminNoPermission } from "@/components/layout/AdminNoPermission";
import { toAdminMenuItems } from "@/lib/constants/adminMenu";

/** 운영자 첫 화면. 쓸 수 있는 첫 메뉴로 보내고, 하나도 없으면 권한 없음을 보여준다. */
export function AdminHome() {
    const router = useRouter();
    const first = toAdminMenuItems(useAdminMenu().menu)[0]?.href;

    useEffect(() => {
        if (first) {
            router.replace(first);
        }
    }, [first, router]);

    return first ? (
        <PageLoading message="화면을 여는 중이에요" />
    ) : (
        <AdminNoPermission title="운영자" />
    );
}
