"use client";

import { useRef } from "react";
import { useToast } from "@/components/common/Toast";
import { ApiError } from "@/lib/api/client";

interface UseOrderSaveOptions<L> {
    send: (layout: L) => Promise<unknown>;
    /** 배치를 화면에 반영한다. 최신 상태를 고치는 함수여야 한다. */
    apply: (layout: L) => void;
    /** 서버의 목록과 달라졌을 때 다시 불러온다. */
    reload: () => void;
}

/**
 * 끌어서 바꾼 순서를 바로 반영하고 차례로 저장한다. 저장 중에 또 옮기면 마지막 배치만 이어서 보낸다.
 * 실패하면 마지막으로 저장된 배치로 되돌리고 "다시 시도"를 띄운다.
 *
 * @returns save(before, next) — before는 옮기기 전 배치
 */
export function useOrderSave<L>({
    send,
    apply,
    reload,
}: UseOrderSaveOptions<L>) {
    const { showToast } = useToast();
    const savedRef = useRef<L | null>(null);
    const queuedRef = useRef<{ layout: L } | null>(null);
    const runningRef = useRef(false);
    const moveCountRef = useRef(0);

    async function flush() {
        runningRef.current = true;
        while (queuedRef.current) {
            const { layout } = queuedRef.current;
            queuedRef.current = null;
            try {
                await send(layout);
                savedRef.current = layout;
            } catch (err) {
                const saved = savedRef.current as L;
                if (
                    err instanceof ApiError &&
                    err.code === "MENU_LIST_CHANGED"
                ) {
                    queuedRef.current = null;
                    apply(saved);
                    reload();
                    showToast({ variant: "error", message: err.message });
                } else if (!queuedRef.current) {
                    const failedMove = moveCountRef.current;
                    apply(saved);
                    showToast({
                        variant: "error",
                        message: "순서를 저장하지 못했어요",
                        action: {
                            label: "다시 시도",
                            onClick: () => {
                                // 그사이 새로 옮겼으면 옛 배치로 덮지 않는다
                                if (moveCountRef.current === failedMove) {
                                    save(savedRef.current as L, layout);
                                }
                            },
                        },
                    });
                }
            }
        }
        runningRef.current = false;
    }

    function save(before: L, next: L) {
        moveCountRef.current += 1;
        if (!runningRef.current) {
            savedRef.current = before;
        }
        queuedRef.current = { layout: next };
        apply(next);
        if (!runningRef.current) {
            void flush();
        }
    }

    return save;
}
