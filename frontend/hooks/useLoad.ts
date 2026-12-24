"use client";

import { useEffect, useState } from "react";
import { ApiError, messageOf } from "@/lib/api/client";

/**
 * 조회 조건(key)이 바뀔 때마다 다시 불러온다. 늦게 온 이전 응답은 버리고, 불러오는 동안 이전 data는 남긴다.
 *
 * @returns notFound는 서버가 대상이 없다고 답한 실패인지 여부. loadCount는 불러오기에 성공한 횟수 — 받은 값으로 입력 상태를 새로 만들 때 key로 쓴다
 */
export function useLoad<T>(
    key: string,
    fetcher: () => Promise<T>,
    errorMessage: string,
) {
    const [state, setState] = useState<{ data: T | null; loadCount: number }>({
        data: null,
        loadCount: 0,
    });
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<{
        message: string;
        notFound: boolean;
    } | null>(null);
    const [reloadToken, setReloadToken] = useState(0);

    // useEffect 안에서 setState를 동기 호출하지 않도록 렌더링 중에 "불러오는 중"으로 바꾼다
    const requestKey = `${key}|${reloadToken}`;
    const [appliedKey, setAppliedKey] = useState(requestKey);
    if (requestKey !== appliedKey) {
        setAppliedKey(requestKey);
        setLoading(true);
        setError(null);
    }

    useEffect(() => {
        let active = true;
        fetcher()
            .then((data) => {
                if (active) {
                    setState((prev) => ({
                        data,
                        loadCount: prev.loadCount + 1,
                    }));
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setError({
                        message: messageOf(err, errorMessage),
                        notFound:
                            err instanceof ApiError &&
                            err.code.endsWith("NOT_FOUND"),
                    });
                }
            })
            .finally(() => {
                if (active) {
                    setLoading(false);
                }
            });
        return () => {
            active = false;
        };
        // fetcher는 매 렌더 새로 만들어지므로 requestKey로만 다시 부른다
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [requestKey]);

    return {
        ...state,
        loading,
        error: error?.message ?? null,
        notFound: error?.notFound ?? false,
        reload: () => setReloadToken((token) => token + 1),
    };
}
