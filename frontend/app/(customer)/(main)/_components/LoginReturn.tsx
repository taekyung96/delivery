"use client";

import { useEffect } from "react";
import { useAuth } from "@/hooks/useAuth";
import { clearLoginReturn, readLoginReturn } from "@/lib/utils/loginReturn";

/** 간편 로그인 뒤 "/"로 돌아오면 가려던 화면으로 옮긴다. */
export function LoginReturn() {
    const { user } = useAuth();

    useEffect(() => {
        const path = readLoginReturn();
        if (path && user?.userRole === "CUSTOMER") {
            clearLoginReturn();
            window.location.replace(path);
        }
    }, [user]);

    return null;
}
