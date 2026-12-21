"use client";

import Link from "next/link";
import { useState } from "react";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { OwnerStatusQuickChange } from "@/components/layout/OwnerStatusQuickChange";

/**
 * 사이드바·모바일 서랍 메뉴 아래 영업 상태 카드(O3). 가게가 없으면 "가게 등록 전" + "등록"
 * (바로 가게 관리로 이동), 있으면 영업 중·준비 중 표시 + "변경"(빠른 변경을 연다)을 보여준다.
 */
export function OwnerStatusCard() {
    const { store, loading } = useOwnerStore();
    const [quickChangeOpen, setQuickChangeOpen] = useState(false);

    if (loading) {
        return null;
    }

    if (!store) {
        return (
            <div className="flex items-center justify-between gap-2 rounded-md border border-border-default bg-white p-3">
                <span className="text-label font-bold text-text-primary">
                    가게 등록 전
                </span>
                <Link
                    href="/owner/store"
                    className="flex min-h-11 items-center text-caption text-text-secondary underline"
                >
                    등록
                </Link>
            </div>
        );
    }

    return (
        <div className="flex items-center justify-between gap-2 rounded-md border border-border-default bg-white p-3">
            <span
                className={`flex items-center gap-1.5 text-label font-bold ${store.open ? "text-success" : "text-text-secondary"}`}
            >
                <span
                    className={`size-2 rounded-full ${store.open ? "bg-success" : "bg-text-tertiary"}`}
                />
                {store.open ? "영업 중" : "준비 중"}
            </span>
            <button
                type="button"
                onClick={() => setQuickChangeOpen(true)}
                className="flex min-h-11 items-center text-caption text-text-secondary underline"
            >
                변경
            </button>
            <OwnerStatusQuickChange
                open={quickChangeOpen}
                onClose={() => setQuickChangeOpen(false)}
            />
        </div>
    );
}
