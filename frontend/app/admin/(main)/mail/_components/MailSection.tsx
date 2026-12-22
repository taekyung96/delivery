"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useMemo, type ReactNode } from "react";
import { LINK_BUTTON_CLASS } from "@/components/common/Button";
import { TabNav } from "@/components/common/TabNav";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";

const TABS = [
    { label: "캠페인", href: "/admin/mail/campaigns" },
    { label: "템플릿", href: "/admin/mail/templates" },
    { label: "발송 이력", href: "/admin/mail/histories" },
];

interface MailSectionProps {
    children: ReactNode;
    /** 오른쪽 위 만들기 버튼. 모바일은 위쪽 바에 "만들기"로 보인다. */
    create?: { label: string; href: string };
}

/** 메일 관리 목록 화면의 제목 줄과 탭. */
export function MailSection({ children, create }: MailSectionProps) {
    const menuName = useAdminMenuName("MAIL");
    const pathname = usePathname();
    const createHref = create?.href;
    const mobileAction = useMemo(
        () =>
            createHref ? (
                <Link
                    href={createHref}
                    className="flex h-11 shrink-0 items-center rounded-md px-4 text-label font-bold text-primary"
                >
                    만들기
                </Link>
            ) : undefined,
        [createHref],
    );
    useMobileTopBar({ title: menuName, action: mobileAction });

    return (
        <>
            <PageHeader
                title={menuName}
                actions={
                    create && (
                        <Link href={create.href} className={LINK_BUTTON_CLASS}>
                            {create.label}
                        </Link>
                    )
                }
            />
            <TabNav
                label={menuName}
                tabs={TABS.map((tab) => ({
                    ...tab,
                    active: pathname === tab.href,
                }))}
            />
            <PageBody>
                <div className="flex flex-col gap-3">{children}</div>
            </PageBody>
        </>
    );
}
