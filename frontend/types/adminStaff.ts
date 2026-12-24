import type { OwnerStatus, OwnerStatusCounts } from "@/types/adminOwner";

/** 운영자 메뉴 코드. backend AdminMenu와 짝을 이룬다. */
export type AdminMenuCode =
    | "OWNER"
    | "STORE"
    | "ORDER"
    | "MAIL"
    | "NOTICE"
    | "LOGIN_HISTORY"
    | "AUDIT"
    | "CODE"
    | "STAFF"
    | "SETTING"
    | "IP_ACCESS";

/** 내가 쓸 수 있는 메뉴. menuNames는 전체 메뉴의 이름이다. */
export interface AdminMyMenu {
    roleName: string;
    master: boolean;
    groups: {
        groupName: string;
        menus: { menuCode: AdminMenuCode; menuName: string }[];
    }[];
    menuNames: Record<AdminMenuCode, string>;
}

/** 운영자 1명. email은 가린 값이다. */
export interface AdminStaff {
    userId: number;
    userName: string;
    email: string;
    roleId: number;
    roleName: string;
    status: OwnerStatus;
    otpConnected: boolean;
    lastLoginAt: string | null;
    self: boolean;
    editable: boolean;
}

export interface AdminStaffListResult {
    items: AdminStaff[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: OwnerStatusCounts;
}

export interface AdminRole {
    roleId: number;
    roleName: string;
    level: number;
    master: boolean;
    userCount: number;
    menuCodes: AdminMenuCode[];
    editable: boolean;
    assignable: boolean;
}

/** 내가 볼 수 있는 권한과 권한 편집에 쓰는 값. */
export interface AdminRoleList {
    roles: AdminRole[];
    menuGroups: {
        groupName: string;
        menus: {
            menuCode: AdminMenuCode;
            menuName: string;
            description: string;
            masterOnly: boolean;
            grantable: boolean;
        }[];
    }[];
    levels: number[];
}

export interface AdminRoleSaveRequest {
    roleName: string;
    level: number;
    menuCodes: AdminMenuCode[];
}

/** 메뉴 관리 화면의 묶음. */
export interface AdminMenuGroup {
    groupCode: string;
    groupName: string;
    menus: {
        menuCode: AdminMenuCode;
        menuName: string;
        used: boolean;
        hideable: boolean;
    }[];
}
