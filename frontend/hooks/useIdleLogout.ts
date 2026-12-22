"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { postActivity } from "@/lib/api/auth";
import { leaveForIdle, messageOf } from "@/lib/api/client";
import { IDLE_MINUTES_KEY } from "@/lib/utils/idleLogout";

const LAST_USED_KEY = "admin-idle:last-used";
const LAST_SENT_KEY = "admin-idle:last-sent";
const WARNING_MS = 60_000;
/** 서버에 사용을 알리는 간격 (탭 전체 합쳐). */
const SEND_INTERVAL_MS = 60_000;
/** 사용 시각을 저장하는 간격. */
const WRITE_INTERVAL_MS = 1_000;
/** 화면이 스스로 만드는 scroll 이벤트는 빼고, 사람이 낸 입력만 사용으로 친다. */
const USE_EVENTS = [
    "pointerdown",
    "keydown",
    "input",
    "wheel",
    "touchmove",
] as const;

/** localStorage를 쓸 수 없을 때 이 탭에서만 쓰는 값. */
const memory = new Map<string, number>();

function read(key: string): number {
    try {
        return Number(localStorage.getItem(key)) || 0;
    } catch {
        return memory.get(key) ?? 0;
    }
}

function write(key: string, value: number): void {
    memory.set(key, value);
    try {
        localStorage.setItem(key, String(value));
    } catch {
        // 이 탭의 메모리 값으로만 동작한다
    }
}

export interface IdleLogoutState {
    /** 경고 창을 띄울 때만 남은 초, 아니면 null. */
    secondsLeft: number | null;
    /** 서버가 알려 준 기준 시간(분). */
    minutes: number;
    /** "계속 사용하기". 실패하면 창을 닫지 않고 error를 채운다. */
    extend: () => Promise<void>;
    extending: boolean;
    error: string | null;
}

/**
 * 클릭·입력·스크롤이 기준 시간 동안 없으면 로그아웃한다. 마지막 사용 시각은 탭끼리 함께 쓰고,
 * 남은 시간은 타이머 횟수가 아니라 시각 차이로 계산한다.
 */
export function useIdleLogout(): IdleLogoutState {
    const [minutes, setMinutes] = useState(0);
    const [secondsLeft, setSecondsLeft] = useState<number | null>(null);
    const [extending, setExtending] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const minutesRef = useRef(0);
    const leaving = useRef(false);

    const applyMinutes = useCallback((value: number) => {
        minutesRef.current = value;
        setMinutes(value);
        write(IDLE_MINUTES_KEY, value);
    }, []);

    /** 남은 시간을 확인해 로그아웃하거나 경고를 띄운다. 경고 중이거나 지났으면 true. */
    const check = useCallback((): boolean => {
        if (!minutesRef.current) {
            return false;
        }
        // 다른 탭의 사용까지 보도록 매번 저장된 값을 읽는다
        const left =
            read(LAST_USED_KEY) + minutesRef.current * 60_000 - Date.now();
        if (left <= 0) {
            if (!leaving.current) {
                leaving.current = true;
                void leaveForIdle();
            }
            return true;
        }
        const warning = left <= WARNING_MS;
        setSecondsLeft(warning ? Math.ceil(left / 1000) : null);
        if (!warning) {
            setError(null);
        }
        return warning;
    }, []);

    /** 서버에 사용을 알리고 기준 시간을 새로 받는다. */
    const send = useCallback(async () => {
        write(LAST_SENT_KEY, Date.now());
        applyMinutes((await postActivity()).idleMinutes);
    }, [applyMinutes]);

    useEffect(() => {
        let active = true;

        /** 들어올 때 한 번 — 성공한 뒤에만 사용 시각을 지금으로 적는다. */
        function start() {
            send()
                .then(() => {
                    if (active) {
                        write(LAST_USED_KEY, Date.now());
                    }
                })
                .catch(() => {
                    // 네트워크 오류로는 로그아웃하지 않는다. 다음 사용 때 다시 시도한다
                });
        }

        function handleUse() {
            if (!minutesRef.current) {
                if (Date.now() - read(LAST_SENT_KEY) >= SEND_INTERVAL_MS) {
                    start();
                }
                return;
            }
            // 기록하기 전에 확인해야, 잠자기에서 깨어난 뒤의 첫 클릭이 사용 시각을 되살리지 않는다
            if (check()) {
                return;
            }
            const now = Date.now();
            if (now - read(LAST_USED_KEY) >= WRITE_INTERVAL_MS) {
                write(LAST_USED_KEY, now);
            }
            if (now - read(LAST_SENT_KEY) >= SEND_INTERVAL_MS) {
                send().catch(() => {});
            }
        }

        start();
        const timer = setInterval(check, 1000);
        const options = { capture: true, passive: true };
        USE_EVENTS.forEach((type) =>
            document.addEventListener(type, handleUse, options),
        );
        document.addEventListener("visibilitychange", check);
        window.addEventListener("focus", check);
        return () => {
            active = false;
            clearInterval(timer);
            USE_EVENTS.forEach((type) =>
                document.removeEventListener(type, handleUse, options),
            );
            document.removeEventListener("visibilitychange", check);
            window.removeEventListener("focus", check);
        };
    }, [check, send]);

    const extend = useCallback(async () => {
        setExtending(true);
        setError(null);
        try {
            await send();
            write(LAST_USED_KEY, Date.now());
            check();
        } catch (e) {
            setError(messageOf(e, "연장하지 못했어요. 다시 눌러 주세요"));
        } finally {
            setExtending(false);
        }
    }, [check, send]);

    return { secondsLeft, minutes, extend, extending, error };
}
