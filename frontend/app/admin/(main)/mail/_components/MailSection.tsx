"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ReactNode } from "react";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";

const TABS = [
    { label: "템플릿", href: "/admin/mail/templates" },
    { label: "발송 이력", href: "/admin/mail/histories" },
];

/** 메일 관리 목록 화면의 제목 줄과 탭. */
export function MailSection({ children }: { children: ReactNode }) {
    const pathname = usePathname();
    return (
        <>
            <PageHeader title="메일 관리" />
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
