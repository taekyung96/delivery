"use client";

import { createContext, useContext } from "react";
import type { AdminMenuCode, AdminMyMenu } from "@/types/adminStaff";

/** AdminLayout이 불러온 내 메뉴와 다시 불러오기. */
export const AdminMenuContext = createContext<{
    menu: AdminMyMenu;
    reload: () => void;
} | null>(null);

export function useAdminMenu() {
    const value = useContext(AdminMenuContext);
    if (!value) {
        throw new Error("AdminLayout 밖에서 useAdminMenu를 썼어요");
    }
    return value;
}

/** 운영자가 정한 메뉴 이름. 화면 제목에 쓴다. */
export function useAdminMenuName(code: AdminMenuCode): string {
    return useAdminMenu().menu.menuNames[code];
}
