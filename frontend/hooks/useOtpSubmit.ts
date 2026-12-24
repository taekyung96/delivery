"use client";

import { useState } from "react";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError, messageOf } from "@/lib/api/client";

/**
 * 인증 앱 코드·복구 코드를 보내고 틀림 안내를 만든다. 틀리면 입력값을 비운다.
 *
 * @param subject 틀림 안내의 주어 ("코드", "복구 코드")
 * @param send 실패하면 ApiError를 던지는 요청
 * @param onFatal 다른 화면으로 넘겨야 하는 오류를 처리했으면 true
 */
export function useOtpSubmit(
    subject: string,
    send: (value: string) => Promise<void>,
    onFatal?: (error: ApiError) => boolean,
) {
    const [value, setValue] = useState("");
    const [error, setError] = useState<string>();
    const { run, pending } = useAsyncAction();

    async function submit(submitted: string) {
        try {
            await run(() => send(submitted));
        } catch (e) {
            if (e instanceof ApiError && onFatal?.(e)) {
                return;
            }
            setValue("");
            const count =
                e instanceof ApiError ? e.details?.failureCount : undefined;
            setError(
                typeof count === "number"
                    ? `${subject}가 맞지 않아요. 5번 틀리면 30분 동안 로그인할 수 없어요 (${count}/5)`
                    : messageOf(e, "확인하지 못했어요. 다시 시도해 주세요"),
            );
        }
    }

    return { value, setValue, error, pending, submit };
}
