"use client";

import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { fetchOrderBoard, ORDER_STREAM_PATH } from "@/lib/api/order";

const EVENT_NAMES = [
    "ORDER_PAID",
    "ORDER_ACCEPTED",
    "ORDER_COMPLETED",
    "ORDER_CANCELED",
];
const RETRY_MS = 5000;
/** 30분마다의 정상 재연결(브라우저 재시도 약 3초)에는 안내를 띄우지 않는 시간. */
const NOTICE_DELAY_MS = 4000;

/**
 * 내 가게의 주문 알림을 구독한다. 이벤트가 오거나 연결이 (다시) 열리면 onChange를 부른다.
 *
 * @param enabled 가게가 없으면 false (구독 API가 404를 낸다)
 * @returns disconnected 연결이 한동안 끊겨 있으면 true
 */
export function useOrderStream(
    enabled: boolean,
    onChange: () => void,
): { disconnected: boolean } {
    const [disconnected, setDisconnected] = useState(false);
    const onChangeRef = useRef(onChange);
    useLayoutEffect(() => {
        onChangeRef.current = onChange;
    }, [onChange]);

    useEffect(() => {
        if (!enabled) {
            return;
        }
        let disposed = false;
        let source: EventSource | null = null;
        let retryTimer: ReturnType<typeof setTimeout> | undefined;
        let noticeTimer: ReturnType<typeof setTimeout> | undefined;
        let retryDelay = 0;
        const notify = () => onChangeRef.current();

        function open() {
            source = new EventSource(ORDER_STREAM_PATH);
            EVENT_NAMES.forEach((name) =>
                source?.addEventListener(name, notify),
            );
            source.onopen = () => {
                retryDelay = 0;
                clearTimeout(noticeTimer);
                noticeTimer = undefined;
                setDisconnected(false);
                notify();
            };
            source.onerror = () => {
                noticeTimer ??= setTimeout(
                    () => setDisconnected(true),
                    NOTICE_DELAY_MS,
                );
                // CONNECTING이면 브라우저가 알아서 다시 붙는다. CLOSED(401 등)는 직접 다시 연다
                if (source?.readyState === EventSource.CLOSED) {
                    retryTimer = setTimeout(recover, retryDelay);
                    retryDelay = RETRY_MS;
                }
            };
        }

        async function recover() {
            try {
                // apiFetch가 만료된 토큰을 재발급한다
                await fetchOrderBoard();
                if (!disposed) {
                    open();
                }
            } catch {
                if (!disposed) {
                    retryTimer = setTimeout(recover, RETRY_MS);
                }
            }
        }

        open();
        return () => {
            disposed = true;
            clearTimeout(retryTimer);
            clearTimeout(noticeTimer);
            source?.close();
            setDisconnected(false);
        };
    }, [enabled]);

    return { disconnected };
}
