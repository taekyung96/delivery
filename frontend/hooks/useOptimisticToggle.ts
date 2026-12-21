"use client";

import { startTransition, useCallback, useRef } from "react";
import { useToast } from "@/components/common/Toast";
import { ApiError } from "@/lib/api/client";

/**
 * 스위치(영업 상태·품절)를 옵티미스틱으로 바꾸는 공용 훅 (F5, ADR 0021).
 * 누르는 즉시 `apply`로 화면 값을 바꾸고 `request`를 보낸다. 실패하면 실패 토스트를 띄우고,
 * `useOptimistic` 값은 원래 상태로 자동으로 돌아간다. 같은 `key`의 요청이 진행 중이면
 * 다시 눌러도 무시한다 — 응답 순서가 뒤바뀌어 마지막 상태가 어긋나는 것을 막는다.
 *
 * @example
 * const toggle = useOptimisticToggle();
 * toggle(menu.menuId, () => setOptimisticSoldOut(next), async () => {
 *     setMenu(await changeMenuSoldOut(menu.menuId, next));
 * }, "품절 상태를 바꾸지 못했어요");
 */
export function useOptimisticToggle() {
    const { showToast } = useToast();
    const pendingRef = useRef(new Set<string | number>());

    return useCallback(
        (
            key: string | number,
            apply: () => void,
            request: () => Promise<void>,
            failMessage: string,
        ) => {
            if (pendingRef.current.has(key)) {
                return;
            }
            pendingRef.current.add(key);
            startTransition(async () => {
                apply();
                try {
                    await request();
                } catch (err) {
                    showToast({
                        variant: "error",
                        message:
                            err instanceof ApiError ? err.message : failMessage,
                    });
                } finally {
                    pendingRef.current.delete(key);
                }
            });
        },
        [showToast],
    );
}
