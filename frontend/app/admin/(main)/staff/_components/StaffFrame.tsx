"use client";

import { useMemo, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { PlusIcon } from "@/components/common/PlusIcon";
import { TabNav } from "@/components/common/TabNav";
import { useAdminMenu } from "@/components/layout/AdminMenuContext";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";

export type StaffTabKey = "staff" | "roles" | "menus";

interface StaffFrameProps {
    tab: StaffTabKey;
    /** 오른쪽 위 만들기 버튼. 모바일은 위쪽 바에 mobileLabel로 보인다. onClick은 렌더마다 같아야 한다. */
    create?: { label: string; mobileLabel: string; onClick: () => void };
    children: ReactNode;
}

/** 운영자·권한 화면의 제목 줄과 탭. */
export function StaffFrame({ tab, create, children }: StaffFrameProps) {
    const { menu } = useAdminMenu();
    const title = menu.menuNames.STAFF;
    const tabs: [StaffTabKey, string][] = [
        ["staff", "운영자"],
        ["roles", "권한"],
        ...(menu.master ? [["menus", "메뉴"] as [StaffTabKey, string]] : []),
    ];
    const mobileLabel = create?.mobileLabel;
    const onClick = create?.onClick;
    const mobileAction = useMemo(
        () =>
            mobileLabel ? (
                <button
                    type="button"
                    onClick={onClick}
                    className="flex h-11 shrink-0 items-center rounded-md px-4 text-label font-bold text-primary"
                >
                    {mobileLabel}
                </button>
            ) : undefined,
        [mobileLabel, onClick],
    );
    useMobileTopBar({ action: mobileAction });

    return (
        <>
            <PageHeader
                title={title}
                actions={
                    create && (
                        <Button size="medium" onClick={create.onClick}>
                            <PlusIcon size={18} />
                            {create.label}
                        </Button>
                    )
                }
            />
            <TabNav
                label={title}
                tabs={tabs.map(([key, label]) => ({
                    label,
                    href: `/admin/staff?tab=${key}`,
                    active: key === tab,
                }))}
            />
            <PageBody>
                <div className="flex flex-col gap-3">{children}</div>
            </PageBody>
        </>
    );
}
