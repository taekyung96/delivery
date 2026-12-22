"use client";

import { useEffect, useState } from "react";

/** 30초마다 갱신되는 현재 시각(ms). 대기 시간·조리 진행 표시에 쓴다. */
export function useNow(): number {
    const [now, setNow] = useState(() => Date.now());

    useEffect(() => {
        const tick = () => setNow(Date.now());
        // 숨겨졌던 화면이 다시 보이면 바로 한 번 갱신한다
        const first = setTimeout(tick, 0);
        const timer = setInterval(tick, 30_000);
        return () => {
            clearTimeout(first);
            clearInterval(timer);
        };
    }, []);

    return now;
}
