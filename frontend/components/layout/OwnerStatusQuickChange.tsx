"use client";

import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import Link from "next/link";
import { useEffect, useId, useLayoutEffect, useRef } from "react";
import { Switch } from "@/components/common/Switch";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";

interface OwnerStatusQuickChangeProps {
    open: boolean;
    onClose: () => void;
}

/**
 * 모바일 주문 접수 화면의 위쪽 바에서 영업 상태를 눌렀을 때 뜨는 바텀시트(O4).
 * 열리면 포커스를 안으로 옮기고 닫히면 누른 버튼으로 돌려준다. Esc·바깥 클릭으로 닫힌다.
 */
export function OwnerStatusQuickChange({
    open,
    onClose,
}: OwnerStatusQuickChangeProps) {
    const { store, setOpen } = useOwnerStore();
    const titleId = useId();
    const panelRef = useRef<HTMLDivElement>(null);
    const previouslyFocused = useRef<HTMLElement | null>(null);
    // 부모가 렌더마다 새 onClose를 넘겨도 열림 처리 효과가 다시 돌지 않도록 최신 값만 기억한다 (Dialog와 같은 방식)
    const onCloseRef = useRef(onClose);
    useLayoutEffect(() => {
        onCloseRef.current = onClose;
    }, [onClose]);

    useEffect(() => {
        if (!open) {
            return;
        }
        previouslyFocused.current =
            document.activeElement as HTMLElement | null;
        panelRef.current?.focus();

        const previousOverflow = document.body.style.overflow;
        document.body.style.overflow = "hidden";

        function handleKeyDown(event: KeyboardEvent) {
            if (event.key === "Escape") {
                onCloseRef.current();
            }
        }
        document.addEventListener("keydown", handleKeyDown);

        const prevFocused = previouslyFocused.current;
        return () => {
            document.body.style.overflow = previousOverflow;
            document.removeEventListener("keydown", handleKeyDown);
            prevFocused?.focus();
        };
    }, [open]);

    if (!open || !store) {
        return null;
    }

    return (
        <div className="fixed inset-0 z-50">
            {/* 바깥 클릭으로 닫기 */}
            <button
                type="button"
                aria-label="닫기 배경"
                onClick={onClose}
                tabIndex={-1}
                className="fixed inset-0 bg-overlay"
            />
            <div
                ref={panelRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
                tabIndex={-1}
                className="fixed inset-x-0 bottom-0 flex max-h-[90vh] flex-col gap-4 overflow-y-auto rounded-t-3xl bg-white p-6"
            >
                {/* 모바일 바텀시트 손잡이 */}
                <div className="mx-auto -mt-2 h-1 w-10 shrink-0 rounded-full bg-border-strong" />
                <h2
                    id={titleId}
                    className="text-title-3 font-bold text-text-primary"
                >
                    영업 상태
                </h2>
                <div className="flex min-h-12 items-center justify-between gap-4">
                    <StoreOpenStatus open={store.open} size="lg" />
                    <Switch
                        checked={store.open}
                        onChange={setOpen}
                        label="영업 상태"
                    />
                </div>
                <p className="text-body-sm text-text-tertiary">
                    끄면 손님 화면에 &quot;준비 중&quot;으로 보이고 새 주문을
                    받지 않아요. 이미 받은 주문은 그대로 처리할 수 있어요.
                </p>
                <Link
                    href="/owner/store"
                    onClick={onClose}
                    className="flex min-h-11 items-center self-start text-label text-text-secondary underline"
                >
                    가게 정보 수정하기
                </Link>
            </div>
        </div>
    );
}
