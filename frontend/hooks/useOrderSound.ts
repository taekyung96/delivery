"use client";

import { useCallback, useEffect, useSyncExternalStore } from "react";

const STORAGE_KEY = "order-sound";
const listeners = new Set<() => void>();
let context: AudioContext | null = null;
let preference: boolean | null = null;

function emit() {
    listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
    listeners.add(listener);
    return () => {
        listeners.delete(listener);
    };
}

/** 저장된 켜짐 설정. 저장소를 못 쓰면 켜짐으로 시작한다. */
function readPreference(): boolean {
    if (preference === null) {
        try {
            preference = localStorage.getItem(STORAGE_KEY) !== "off";
        } catch {
            preference = true;
        }
    }
    return preference;
}

function writePreference(on: boolean) {
    preference = on;
    try {
        localStorage.setItem(STORAGE_KEY, on ? "on" : "off");
    } catch {
        // 저장이 막혀 있으면 이번 방문 동안만 기억한다
    }
    emit();
}

function getContext(): AudioContext | null {
    if (!context && typeof AudioContext !== "undefined") {
        context = new AudioContext();
        context.addEventListener("statechange", emit);
    }
    return context;
}

/** 설정이 켜져 있고 브라우저가 소리를 허용한 상태인지. */
function isAudible(): boolean {
    return readPreference() && context?.state === "running";
}

/** 짧은 두 음("딩동")을 낸다. */
function chime() {
    const audio = context;
    if (!audio || !isAudible()) {
        return;
    }
    const start = audio.currentTime;
    [880, 1175].forEach((frequency, index) => {
        const at = start + index * 0.18;
        const oscillator = audio.createOscillator();
        const gain = audio.createGain();
        oscillator.frequency.value = frequency;
        gain.gain.setValueAtTime(0.3, at);
        gain.gain.exponentialRampToValueAtTime(0.001, at + 0.3);
        oscillator.connect(gain).connect(audio.destination);
        oscillator.start(at);
        oscillator.stop(at + 0.3);
    });
}

/**
 * 새 주문 알림음. enabled는 실제로 소리가 나는 상태일 때만 true다.
 */
export function useOrderSound() {
    const enabled = useSyncExternalStore(subscribe, isAudible, () => false);

    useEffect(() => {
        // 브라우저는 사용자 동작 전에는 소리를 막으므로 첫 클릭에서도 다시 켠다.
        // 버튼의 onClick보다 늦게 도는 click을 써야 토글이 뒤집히지 않는다
        const unlock = () => {
            if (readPreference()) {
                void getContext()?.resume();
            }
        };
        unlock();
        document.addEventListener("click", unlock);
        return () => document.removeEventListener("click", unlock);
    }, []);

    const toggle = useCallback(() => {
        if (isAudible()) {
            writePreference(false);
            return;
        }
        writePreference(true);
        void getContext()
            ?.resume()
            .then(() => {
                emit();
                chime();
            });
    }, []);

    return { enabled, toggle, play: chime };
}
