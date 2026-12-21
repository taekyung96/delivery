"use client";

import { useMemo, useState } from "react";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { OwnerStatusQuickChange } from "@/components/layout/OwnerStatusQuickChange";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";

/**
 * 주문 접수 화면의 모바일 위쪽 바 오른쪽 영업 상태 표시(O5). 누르면 빠른 변경(O4, 바텀시트)을 연다.
 * 가게가 없으면 아무것도 보여주지 않는다.
 */
export function OwnerOrdersStatusBar() {
    const { store } = useOwnerStore();
    const [quickChangeOpen, setQuickChangeOpen] = useState(false);

    // 매 렌더 새 JSX를 만들면 모바일 위쪽 바 등록이 무한 반복된다 — store.open이 바뀔 때만 새로 만든다
    const statusAction = useMemo(
        () =>
            store ? (
                <button
                    type="button"
                    onClick={() => setQuickChangeOpen(true)}
                    className={`flex h-11 shrink-0 items-center gap-1.5 px-2 text-caption font-bold ${
                        store.open ? "text-success" : "text-text-secondary"
                    }`}
                >
                    <span
                        aria-hidden="true"
                        className={`size-2 rounded-full ${store.open ? "bg-success" : "bg-text-tertiary"}`}
                    />
                    {store.open ? "영업 중" : "준비 중"}
                </button>
            ) : undefined,
        [store],
    );
    useMobileTopBar({ action: statusAction });

    return (
        <OwnerStatusQuickChange
            open={quickChangeOpen}
            onClose={() => setQuickChangeOpen(false)}
        />
    );
}
