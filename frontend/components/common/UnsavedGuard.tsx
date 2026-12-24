"use client";

import { useEffect, useRef, useState } from "react";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { isForcedLeave } from "@/lib/utils/leavePage";

/** 지금 화면을 떠나지 않는 클릭인지 — 새 탭·새 창으로 열기, 파일 내려받기. */
function staysOnPage(event: MouseEvent, target: HTMLElement): boolean {
    return (
        event.ctrlKey ||
        event.metaKey ||
        event.shiftKey ||
        (target instanceof HTMLAnchorElement &&
            (target.target === "_blank" || target.hasAttribute("download")))
    );
}

/**
 * 고친 내용이 있으면(dirty) 화면을 떠나기 전에 확인 창을 띄운다(화면 안 링크, `data-leave`를 붙인 버튼).
 * 브라우저 닫기·새로고침은 브라우저가 정한 창만 쓸 수 있다.
 * shortcut: 브라우저 뒤로가기 버튼은 막지 않는다 — App Router가 이동 차단을 지원하면 붙인다.
 */
export function UnsavedGuard({ dirty }: { dirty: boolean }) {
    const [target, setTarget] = useState<HTMLElement | null>(null);
    const confirmed = useRef(false);

    useEffect(() => {
        if (!dirty) {
            return;
        }
        function handleBeforeUnload(event: BeforeUnloadEvent) {
            if (!isForcedLeave()) {
                event.preventDefault();
            }
        }
        function handleClick(event: MouseEvent) {
            const clicked = (event.target as Element).closest?.<HTMLElement>(
                "a[href], [data-leave]",
            );
            // 편집 영역 안의 링크 글자는 이동이 아니라 편집 대상이다
            if (
                !clicked ||
                confirmed.current ||
                clicked.closest("[contenteditable='true']") ||
                staysOnPage(event, clicked)
            ) {
                return;
            }
            event.preventDefault();
            event.stopPropagation();
            setTarget(clicked);
        }
        window.addEventListener("beforeunload", handleBeforeUnload);
        document.addEventListener("click", handleClick, true);
        return () => {
            window.removeEventListener("beforeunload", handleBeforeUnload);
            document.removeEventListener("click", handleClick, true);
        };
    }, [dirty]);

    async function leave() {
        setTarget(null);
        confirmed.current = true;
        target?.click();
        confirmed.current = false;
    }

    return (
        <ConfirmDialog
            open={target !== null}
            onClose={() => setTarget(null)}
            title="저장하지 않고 나갈까요?"
            confirmLabel="나가기"
            onConfirm={leave}
            errorMessage="화면을 옮기지 못했어요"
        >
            <p className="text-body-sm text-text-secondary">
                지금 나가면 고친 내용이 사라져요.
            </p>
        </ConfirmDialog>
    );
}
