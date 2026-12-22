"use client";

import { useAdminMenu } from "@/components/layout/AdminMenuContext";
import { MenusTab } from "./MenusTab";
import { RolesTab } from "./RolesTab";
import { StaffTab } from "./StaffTab";

/** 주소의 tab에 맞는 화면을 고른다. 메뉴 탭은 마스터만 연다. */
export function StaffRoute({
    tab,
    roleId,
}: {
    tab?: string;
    roleId: number | null;
}) {
    const { menu } = useAdminMenu();
    if (tab === "roles") {
        return <RolesTab />;
    }
    if (tab === "menus" && menu.master) {
        return <MenusTab />;
    }
    return <StaffTab key={roleId ?? "all"} initialRoleId={roleId} />;
}
