"use client";

import { usePathname, useRouter } from "next/navigation";
import {
    createContext,
    useCallback,
    useContext,
    useEffect,
    useLayoutEffect,
    useRef,
    useState,
    type ReactNode,
} from "react";
import { useToast } from "@/components/common/Toast";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { useOrderSound } from "@/hooks/useOrderSound";
import { useOrderStream } from "@/hooks/useOrderStream";
import { messageOf } from "@/lib/api/client";
import { fetchOrderBoard } from "@/lib/api/order";
import type { OrderBoard, OrderDetail } from "@/types/order";

/** 주문 조회에 실패했을 때 다시 조회하기까지의 시간. */
const RETRY_MS = 5000;
/** 처리하지 않은 새 주문이 있는 동안 알림음을 다시 울리는 간격. */
const REPEAT_SOUND_MS = 30_000;
const BOARD_PATH = "/owner";

interface OwnerOrdersContextValue {
    /** 오늘의 주문 보드. 처음 불러오기 전이면 null. */
    board: OrderBoard | null;
    /** 마지막 조회가 실패했을 때의 문구. 성공할 때까지 자동으로 다시 조회한다. */
    error: string | null;
    /** 주문 알림 연결이 한동안 끊겨 있으면 true. */
    disconnected: boolean;
    /** 방금 들어와 카드 움직임을 보여줄 주문. */
    freshIds: number[];
    /** 스크린리더로 읽어 줄 새 주문 안내. */
    announcement: string;
    sound: ReturnType<typeof useOrderSound>;
    reload: () => Promise<void>;
    /** 수락·거절·조리 완료 결과를 보드에 바로 반영하고 다시 조회한다. */
    applyChange: (order: OrderDetail) => void;
    /** 움직임이 끝난 주문을 뺀다. orderId가 없으면 새 주문 표시를 모두 비운다. */
    clearFresh: (orderId?: number) => void;
}

const OwnerOrdersContext = createContext<OwnerOrdersContextValue | null>(null);

/** 동작 결과를 다시 조회하기 전에 보드에 바로 반영한다. */
function applyOrder(board: OrderBoard, order: OrderDetail): OrderBoard {
    const others = (list: OrderBoard["newOrders"]) =>
        list.filter((item) => item.orderId !== order.orderId);
    const done = order.status === "COMPLETED" || order.status === "CANCELED";
    return {
        ...board,
        newOrders: others(board.newOrders),
        cookingOrders:
            order.status === "COOKING"
                ? [...others(board.cookingOrders), order]
                : others(board.cookingOrders),
        doneOrders: done
            ? [order, ...others(board.doneOrders)]
            : others(board.doneOrders),
    };
}

/**
 * 오늘의 주문과 새 주문 알림을 사장님 화면 전체에 공급한다. 어느 화면에 있든 알림음이
 * 수락·거절할 때까지 되풀이되고, 주문 접수 화면이 아니면 토스트로도 알린다. `OwnerStoreProvider` 안에서 쓴다.
 */
export function OwnerOrdersProvider({ children }: { children: ReactNode }) {
    const router = useRouter();
    const pathname = usePathname();
    const { showToast } = useToast();
    const { store } = useOwnerStore();
    const sound = useOrderSound();
    const playSound = sound.play;

    const [board, setBoard] = useState<OrderBoard | null>(null);
    // 실패할 때마다 새 객체를 넣어 다시 조회 예약이 매번 새로 걸리게 한다
    const [failure, setFailure] = useState<{ message: string } | null>(null);
    const [freshIds, setFreshIds] = useState<number[]>([]);
    const [announcement, setAnnouncement] = useState("");
    const sequenceRef = useRef(0);
    // 이미 본 새 주문. 처음 불러올 때(null)는 소리도 움직임도 없다
    const knownIdsRef = useRef<Set<number> | null>(null);

    const notifyRef = useRef(() => {});
    useLayoutEffect(() => {
        notifyRef.current = () => {
            if (pathname !== BOARD_PATH) {
                showToast({
                    variant: "success",
                    message: "새 주문이 들어왔어요",
                    action: {
                        label: "보기",
                        onClick: () => router.push(BOARD_PATH),
                        leaves: true,
                    },
                });
            }
        };
    }, [pathname, router, showToast]);

    const reload = useCallback(async () => {
        const sequence = ++sequenceRef.current;
        try {
            const result = await fetchOrderBoard();
            // 더 늦게 보낸 조회가 있으면 이 응답은 버린다
            if (sequence !== sequenceRef.current) {
                return;
            }
            const ids = result.newOrders.map((order) => order.orderId);
            const known = knownIdsRef.current;
            const arrived = known ? ids.filter((id) => !known.has(id)) : [];
            knownIdsRef.current = new Set([...(known ?? []), ...ids]);
            setBoard(result);
            setFailure(null);
            if (arrived.length > 0) {
                setFreshIds((prev) => [...prev, ...arrived]);
                // 같은 문구는 다시 읽히지 않아 주문 번호를 함께 담는다
                const numbers = result.newOrders
                    .filter((order) => arrived.includes(order.orderId))
                    .map((order) => order.orderNo)
                    .join(", ");
                setAnnouncement(`새 주문이 들어왔어요 ${numbers}`);
                playSound();
                notifyRef.current();
            }
        } catch (err) {
            if (sequence === sequenceRef.current) {
                setFailure({
                    message: messageOf(err, "주문을 불러오지 못했어요"),
                });
            }
        }
    }, [playSound]);

    useEffect(() => {
        // effect 안에서 바로 상태를 바꾸지 않게 다음 차례에 조회한다
        const timer = setTimeout(reload, 0);
        return () => clearTimeout(timer);
    }, [reload]);

    // 알림을 받고도 조회에 실패하면 새 주문을 놓치므로 성공할 때까지 다시 조회한다
    useEffect(() => {
        if (!failure) {
            return;
        }
        const timer = setTimeout(reload, RETRY_MS);
        return () => clearTimeout(timer);
    }, [failure, reload]);

    const waiting = (board?.newOrders.length ?? 0) > 0;
    useEffect(() => {
        if (!waiting) {
            return;
        }
        const timer = setInterval(playSound, REPEAT_SOUND_MS);
        return () => clearInterval(timer);
    }, [waiting, playSound]);

    const { disconnected } = useOrderStream(store != null, reload);

    const applyChange = useCallback(
        (order: OrderDetail) => {
            setBoard((prev) => (prev ? applyOrder(prev, order) : prev));
            void reload();
        },
        [reload],
    );

    const clearFresh = useCallback((orderId?: number) => {
        if (orderId === undefined) {
            setFreshIds([]);
            setAnnouncement("");
            return;
        }
        setFreshIds((prev) => prev.filter((id) => id !== orderId));
    }, []);

    return (
        <OwnerOrdersContext.Provider
            value={{
                board,
                error: failure?.message ?? null,
                disconnected,
                freshIds,
                announcement,
                sound,
                reload,
                applyChange,
                clearFresh,
            }}
        >
            {children}
        </OwnerOrdersContext.Provider>
    );
}

/** `OwnerOrdersProvider` 안에서 오늘의 주문과 알림 상태를 읽고 쓴다. */
export function useOwnerOrders(): OwnerOrdersContextValue {
    const ctx = useContext(OwnerOrdersContext);
    if (!ctx) {
        throw new Error(
            "useOwnerOrders는 OwnerOrdersProvider 안에서만 쓸 수 있어요",
        );
    }
    return ctx;
}
