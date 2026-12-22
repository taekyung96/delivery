"use client";

import { useEffect, useMemo, useRef, type ReactNode } from "react";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";

interface MailDetailFrameProps {
    title: string;
    back: { href: string; label: string };
    /** 제목 옆 배지(태블릿·PC). */
    badge?: ReactNode;
    /** 태블릿·PC 제목 줄 오른쪽 버튼. */
    actions?: ReactNode;
    /** 모바일 위쪽 바의 "미리보기". */
    onMobilePreview?: () => void;
    /** 모바일 화면 아래에 고정하는 버튼 묶음. */
    mobileBottom?: ReactNode;
    children: ReactNode;
}

/** 메일 관리 상세 화면의 틀: 뒤로가기 제목 줄, 본문, 모바일 아래 버튼. */
export function MailDetailFrame({
    title,
    back,
    badge,
    actions,
    onMobilePreview,
    mobileBottom,
    children,
}: MailDetailFrameProps) {
    const openRef = useRef(onMobilePreview);
    useEffect(() => {
        openRef.current = onMobilePreview;
    }, [onMobilePreview]);
    const hasPreview = Boolean(onMobilePreview);
    // 매 렌더 새 객체면 위쪽 바 갱신이 무한 반복된다
    const action = useMemo(
        () =>
            hasPreview ? (
                <button
                    type="button"
                    onClick={() => openRef.current?.()}
                    className="flex h-11 shrink-0 items-center rounded-md px-4 text-label font-bold text-primary"
                >
                    미리보기
                </button>
            ) : undefined,
        [hasPreview],
    );
    useMobileTopBar({ title, backHref: back.href, action });

    return (
        <>
            <PageHeader
                title={
                    <>
                        <span className="truncate">{title}</span>
                        {badge}
                    </>
                }
                back={back}
                actions={actions && <div className="flex gap-2">{actions}</div>}
            />
            <PageBody>
                <div
                    className={`flex flex-col gap-4 ${mobileBottom ? "pb-36 md:pb-0" : ""}`}
                >
                    {children}
                </div>
            </PageBody>
            {mobileBottom && (
                <div className="fixed inset-x-0 bottom-0 z-10 flex flex-col gap-2 border-t border-border-default bg-white p-4 md:hidden">
                    {mobileBottom}
                </div>
            )}
        </>
    );
}
