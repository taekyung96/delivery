"use client";

import Link from "next/link";
import { useEffect, useId, useLayoutEffect, useRef } from "react";
import { Switch } from "@/components/common/Switch";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";

interface OwnerStatusQuickChangeProps {
    open: boolean;
    onClose: () => void;
}

/**
 * 사이드바·모바일 서랍 카드의 "변경"을 눌렀을 때 뜨는 영업 상태 빠른 변경(O4).
 * 태블릿·PC(768px 이상)는 카드 옆에 뜨는 작은 팝오버, 그 미만은 화면 아래 바텀시트로
 * 같은 내용(상태 본문)을 보여준다 — 한 컴포넌트가 Tailwind 반응형 클래스로만 모양을 바꾼다.
 * 열리면 포커스를 안으로 옮기고 닫히면 "변경" 버튼으로 돌려준다. Esc·바깥 클릭으로 닫힌다.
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
            {/* 바깥 클릭으로 닫기 — 모바일은 어둡게, 태블릿·PC는 투명한 채로 클릭만 받는다 */}
            <button
                type="button"
                aria-label="닫기 배경"
                onClick={onClose}
                tabIndex={-1}
                className="fixed inset-0 bg-overlay md:bg-transparent"
            />
            <div
                ref={panelRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
                tabIndex={-1}
                className="fixed inset-x-0 bottom-0 flex max-h-[90vh] flex-col gap-4 overflow-y-auto rounded-t-3xl bg-white p-6 md:inset-x-auto md:bottom-5 md:left-53 md:w-80 md:max-h-none md:rounded-2xl md:border md:border-border-default md:p-5 md:shadow-lg lg:left-63 xl:left-73"
            >
                {/* 모바일 바텀시트 손잡이 */}
                <div className="mx-auto -mt-2 h-1 w-10 shrink-0 rounded-full bg-border-strong md:hidden" />
                <h2
                    id={titleId}
                    className="text-title-3 font-bold text-text-primary md:text-subheading"
                >
                    영업 상태
                </h2>
                <div className="flex min-h-12 items-center justify-between gap-4">
                    <span
                        className={`flex items-center gap-2 text-heading font-bold ${store.open ? "text-success" : "text-text-secondary"}`}
                    >
                        <span
                            className={`size-2.5 rounded-full ${store.open ? "bg-success" : "bg-text-tertiary"}`}
                        />
                        {store.open ? "영업 중" : "준비 중"}
                    </span>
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
