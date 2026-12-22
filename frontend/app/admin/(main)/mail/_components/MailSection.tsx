"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useMemo, type ReactNode } from "react";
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
    useMobileTopBar({ title: "메일 관리", action: mobileAction });

    return (
        <>
            <PageHeader
                title="메일 관리"
                actions={
                    create && (
                        <Link
                            href={create.href}
                            className="inline-flex h-12 items-center rounded-md bg-primary px-5 text-body-sm font-bold text-text-on-primary"
                        >
                            {create.label}
                        </Link>
                    )
                }
            />
            <nav
                aria-label="메일 관리"
                className="flex shrink-0 border-b border-border-default md:mx-6 md:mb-4 md:gap-5"
            >
                {TABS.map((tab) => {
                    const active = pathname === tab.href;
                    return (
                        <Link
                            key={tab.href}
                            href={tab.href}
                            aria-current={active ? "page" : undefined}
                            className={`flex h-11 flex-1 items-center justify-center border-b-2 px-1 text-body-sm md:flex-none ${active ? "border-text-primary font-bold text-text-primary" : "border-transparent font-medium text-text-tertiary"}`}
                        >
                            {tab.label}
                        </Link>
                    );
                })}
            </nav>
            <PageBody>
                <div className="flex flex-col gap-3">{children}</div>
            </PageBody>
        </>
    );
}
