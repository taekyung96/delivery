"use client";

import { useEffect } from "react";
import { isForcedLeave } from "@/lib/utils/leavePage";

const MESSAGE = "저장하지 않은 내용이 있어요. 나갈까요?";

/**
 * 고친 내용이 있으면 화면을 떠나기 전에 확인한다(브라우저 닫기·새로고침, 화면 안 링크, `data-leave`를 붙인 버튼).
 * shortcut: 브라우저 뒤로가기 버튼은 막지 않는다 — App Router가 이동 차단을 지원하면 붙인다.
 */
export function useUnsavedGuard(dirty: boolean): void {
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
            const link = (event.target as Element).closest?.(
                "a[href], [data-leave]",
            );
            // 편집 영역 안의 링크 글자는 이동이 아니라 편집 대상이다
            if (!link || link.closest("[contenteditable='true']")) {
                return;
            }
            if (!window.confirm(MESSAGE)) {
                event.preventDefault();
                event.stopPropagation();
            }
        }
        window.addEventListener("beforeunload", handleBeforeUnload);
        document.addEventListener("click", handleClick, true);
        return () => {
            window.removeEventListener("beforeunload", handleBeforeUnload);
            document.removeEventListener("click", handleClick, true);
        };
    }, [dirty]);
}
