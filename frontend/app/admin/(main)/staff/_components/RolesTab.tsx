"use client";

import { useCallback, useState } from "react";
import { LockIcon } from "@/components/common/LockIcon";
import { ListState } from "@/components/common/ListState";
import { useAdminMenu } from "@/components/layout/AdminMenuContext";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminRoles } from "@/lib/api/adminStaff";
import type { AdminRole } from "@/types/adminStaff";
import { RoleForm } from "./RoleForm";
import { StaffFrame } from "./StaffFrame";

/** 고른 권한. "new"는 새로 만들기. */
type Selection = number | "new";

function summary(role: AdminRole): string {
    const menus = role.master ? "모든 메뉴" : `메뉴 ${role.menuCodes.length}개`;
    return `레벨 ${role.level} · ${role.userCount}명 · ${menus}`;
}

/** 권한 목록과 편집. 태블릿·PC는 왼쪽 목록 + 오른쪽 편집, 모바일은 눌러서 전체 화면으로 고친다. */
export function RolesTab() {
    const reloadMyMenu = useAdminMenu().reload;
    const { data, error, loadCount, reload } = useLoad(
        "roles",
        fetchAdminRoles,
        "권한을 불러오지 못했어요",
    );
    const [picked, setPicked] = useState<Selection | null>(null);
    const [mobile, setMobile] = useState<Selection | null>(null);
    const openNew = useCallback(() => {
        setPicked("new");
        // 768px 미만은 편집 화면을 따로 연다
        if (!window.matchMedia("(min-width: 768px)").matches) {
            setMobile("new");
        }
    }, []);

    const roles = data?.roles ?? [];
    const fallback = (roles.find((role) => role.editable) ?? roles[0])?.roleId;
    const selected = picked ?? fallback;
    const roleOf = (key: Selection | null | undefined) =>
        roles.find((role) => role.roleId === key) ?? null;

    /** 저장·삭제 뒤. 내 권한의 메뉴가 바뀌었을 수 있어 왼쪽 메뉴도 다시 받는다. */
    function changed(next: Selection | null) {
        setPicked(next);
        setMobile(null);
        reload();
        reloadMyMenu();
    }

    const form = (key: Selection, inDialog: boolean) =>
        data && (
            <RoleForm
                key={`${key}|${loadCount}`}
                data={data}
                role={roleOf(key)}
                mobile={inDialog}
                onCancel={() => (inDialog ? setMobile(null) : setPicked(null))}
                onSaved={changed}
                onDeleted={() => changed(null)}
            />
        );

    return (
        <StaffFrame
            tab="roles"
            create={
                data?.levels.length
                    ? {
                          label: "권한 만들기",
                          mobileLabel: "만들기",
                          onClick: openNew,
                      }
                    : undefined
            }
        >
            <ListState
                error={data ? null : error}
                loading={!data}
                loadingLabel="권한을 불러오는 중이에요"
                empty={false}
                emptyText=""
            >
                <div className="flex flex-col gap-4 md:flex-row md:items-start">
                    <ul className="flex flex-col gap-2 md:w-60 md:shrink-0 lg:w-78">
                        {roles.map((role) => (
                            <li key={role.roleId}>
                                {[false, true].map((isMobile) => (
                                    <button
                                        key={String(isMobile)}
                                        type="button"
                                        onClick={() =>
                                            isMobile
                                                ? setMobile(role.roleId)
                                                : setPicked(role.roleId)
                                        }
                                        aria-current={
                                            !isMobile &&
                                            selected === role.roleId
                                                ? "true"
                                                : undefined
                                        }
                                        className={`w-full flex-col gap-1 rounded-xl border p-4 text-left ${isMobile ? "flex md:hidden" : "hidden md:flex"} ${!isMobile && selected === role.roleId ? "border-primary bg-primary-surface ring-1 ring-primary ring-inset" : "border-border-default"}`}
                                    >
                                        <span className="flex items-center justify-between gap-2 text-body font-bold text-text-primary">
                                            {role.roleName}
                                            {role.master && (
                                                <span className="text-text-tertiary">
                                                    <LockIcon />
                                                </span>
                                            )}
                                        </span>
                                        <span className="text-caption text-text-tertiary">
                                            {summary(role)}
                                        </span>
                                    </button>
                                ))}
                            </li>
                        ))}
                    </ul>
                    <p className="text-caption text-text-tertiary md:hidden">
                        마스터는 모든 메뉴를 쓰고, 고치거나 지울 수 없어요.
                    </p>
                    <div className="hidden min-w-0 flex-1 md:block">
                        {selected !== undefined && form(selected, false)}
                    </div>
                </div>
            </ListState>
            {mobile !== null && form(mobile, true)}
        </StaffFrame>
    );
}
