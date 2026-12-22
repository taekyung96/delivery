"use client";

import Link from "next/link";
import { useState } from "react";
import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { OwnerStatusQuickChange } from "@/components/layout/OwnerStatusQuickChange";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";

const ROW_CLASS = "flex items-center justify-between gap-2 py-1";

/**
 * 사이드바·모바일 서랍 메뉴 아래 카드. 윗줄은 영업 상태, 아랫줄은 사장님 이름과 로그아웃이다.
 */
export function OwnerStatusCard({ userName }: { userName: string }) {
    return (
        <div className="flex flex-col divide-y divide-border-default rounded-md border border-border-default bg-white px-3">
            <StoreStatusRow />
            <div className={ROW_CLASS}>
                <span className="min-w-0 truncate text-label font-bold text-text-primary">
                    {userName}
                </span>
                <LogoutButton variant="text" loginPath={LOGIN_PATH.OWNER} />
            </div>
        </div>
    );
}

/**
 * 영업 상태 줄(O3). 가게가 없으면 "가게 등록 전" + "등록"
 * (바로 가게 관리로 이동), 있으면 영업 중·준비 중 표시 + "변경"(빠른 변경을 연다)을 보여준다.
 */
function StoreStatusRow() {
    const { store, loading } = useOwnerStore();
    const [quickChangeOpen, setQuickChangeOpen] = useState(false);

    if (loading) {
        return null;
    }

    if (!store) {
        return (
            <div className={ROW_CLASS}>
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
        <div className={ROW_CLASS}>
            <StoreOpenStatus open={store.open} size="md" />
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
