"use client";

import { useCallback, useEffect, useRef, useState } from "react";

interface UseAsyncActionResult {
    /** 실행 중이면 재호출을 무시(undefined 반환)한다. 오류는 호출부로 그대로 던진다. */
    run: <T>(fn: () => Promise<T>) => Promise<T | undefined>;
    /** 요청이 진행 중이면 true. `Button`의 `loading`에 그대로 넘긴다. */
    pending: boolean;
}

/**
 * 데이터를 바꾸는 요청(등록·수정·삭제 등)의 중복 실행을 막는 공용 훅 (ADR 0021).
 * ref 가드로 실행 중 재호출을 동기적으로 막아 화면이 다시 그려지기 전의 두 번째 클릭도 무시한다.
 * 언마운트된 뒤에는 상태를 갱신하지 않는다.
 *
 * @example
 * const { run, pending } = useAsyncAction();
 * async function handleSave() {
 *     try {
 *         const result = await run(() => saveMyStore(request));
 *         if (!result) return; // 실행 중이라 무시된 호출
 *         setStore(result);
 *     } catch (err) {
 *         setError(messageOf(err, "저장하지 못했어요"));
 *     }
 * }
 * // <Button loading={pending} onClick={handleSave}>저장</Button>
 */
export function useAsyncAction(): UseAsyncActionResult {
    const [pending, setPending] = useState(false);
    const runningRef = useRef(false);
    const mountedRef = useRef(true);

    useEffect(() => {
        mountedRef.current = true;
        return () => {
            mountedRef.current = false;
        };
    }, []);

    const run = useCallback(
        async <T>(fn: () => Promise<T>): Promise<T | undefined> => {
            if (runningRef.current) {
                return undefined;
            }
            runningRef.current = true;
            if (mountedRef.current) {
                setPending(true);
            }
            try {
                return await fn();
            } finally {
                runningRef.current = false;
                if (mountedRef.current) {
                    setPending(false);
                }
            }
        },
        [],
    );

    return { run, pending };
}
