import { apiFetch } from "@/lib/api/client";
import type {
    OwnerPasswordSetupLinkResult,
    OwnerStatus,
} from "@/types/adminOwner";
import type {
    AdminMenuCode,
    AdminMenuGroup,
    AdminMyMenu,
    AdminRoleList,
    AdminRoleSaveRequest,
    AdminStaffListResult,
} from "@/types/adminStaff";

export function fetchMyAdminMenu(): Promise<AdminMyMenu> {
    return apiFetch<AdminMyMenu>("/api/admin/me/menus");
}

export function fetchAdminStaff(params: {
    status?: OwnerStatus;
    roleId?: number;
    q?: string;
    page?: number;
}): Promise<AdminStaffListResult> {
    const search = new URLSearchParams({ page: String(params.page ?? 0) });
    if (params.status) {
        search.set("status", params.status);
    }
    if (params.roleId) {
        search.set("roleId", String(params.roleId));
    }
    if (params.q) {
        search.set("q", params.q);
    }
    return apiFetch<AdminStaffListResult>(
        `/api/admin/staff?${search.toString()}`,
    );
}

export function registerAdminStaff(request: {
    userName: string;
    email: string;
    roleId: number;
}): Promise<OwnerPasswordSetupLinkResult> {
    return apiFetch("/api/admin/staff", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

export function reissueAdminSetupLink(
    userId: number,
): Promise<OwnerPasswordSetupLinkResult> {
    return apiFetch(`/api/admin/staff/${userId}/password-setup-link`, {
        method: "POST",
    });
}

export function changeAdminStaffRole(
    userId: number,
    roleId: number,
): Promise<void> {
    return apiFetch(`/api/admin/staff/${userId}/role`, {
        method: "PUT",
        body: JSON.stringify({ roleId }),
    });
}

export function setAdminStaffSuspended(
    userId: number,
    suspended: boolean,
): Promise<void> {
    return apiFetch(
        `/api/admin/staff/${userId}/${suspended ? "suspend" : "activate"}`,
        { method: "POST" },
    );
}

export function fetchAdminRoles(): Promise<AdminRoleList> {
    return apiFetch<AdminRoleList>("/api/admin/roles");
}

/** roleId가 없으면 새로 만들고 새 roleId를 돌려준다. */
export async function saveAdminRole(
    roleId: number | null,
    request: AdminRoleSaveRequest,
): Promise<number> {
    const body = JSON.stringify(request);
    if (roleId === null) {
        return apiFetch<number>("/api/admin/roles", { method: "POST", body });
    }
    await apiFetch<void>(`/api/admin/roles/${roleId}`, { method: "PUT", body });
    return roleId;
}

export function deleteAdminRole(roleId: number): Promise<void> {
    return apiFetch(`/api/admin/roles/${roleId}`, { method: "DELETE" });
}

export function fetchAdminMenus(): Promise<AdminMenuGroup[]> {
    return apiFetch<AdminMenuGroup[]>("/api/admin/menus");
}

export function reorderAdminMenus(
    groups: { groupCode: string; menuCodes: AdminMenuCode[] }[],
): Promise<void> {
    return apiFetch("/api/admin/menus/order", {
        method: "PUT",
        body: JSON.stringify({ groups }),
    });
}

export function renameAdminMenuGroup(
    groupCode: string,
    groupName: string,
): Promise<void> {
    return apiFetch(`/api/admin/menus/groups/${groupCode}`, {
        method: "PATCH",
        body: JSON.stringify({ groupName }),
    });
}

export function updateAdminMenu(
    menuCode: AdminMenuCode,
    change: { menuName?: string; used?: boolean },
): Promise<void> {
    return apiFetch(`/api/admin/menus/${menuCode}`, {
        method: "PATCH",
        body: JSON.stringify(change),
    });
}
