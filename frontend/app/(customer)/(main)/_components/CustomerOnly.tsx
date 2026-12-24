"use client";

import type { ReactNode } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { saveCurrentPath } from "@/lib/utils/loginReturn";

/** 손님만 보는 화면. 아니면 지금 경로를 남기고 로그인 화면으로 옮긴다. */
export function CustomerOnly({ children }: { children: ReactNode }) {
    const { user } = useRoleGuard(
        "CUSTOMER",
        LOGIN_PATH.CUSTOMER,
        saveCurrentPath,
    );
    return user ? children : <PageLoading message="불러오는 중이에요" />;
}
