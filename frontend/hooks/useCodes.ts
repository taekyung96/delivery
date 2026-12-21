"use client";

import { useEffect, useState } from "react";
import { fetchCodes } from "@/lib/api/code";
import type { CodeItem } from "@/types/code";

interface UseCodesResult {
    codes: CodeItem[];
    loading: boolean;
}

/**
 * 코드 그룹의 코드 목록을 불러온다 (ADR 0005). 화면은 이 훅으로만 코드값·라벨을 가져오고,
 * 라벨을 화면에 직접 쓰거나 코드값으로 분기하지 않는다.
 */
export function useCodes(groupCode: string): UseCodesResult {
    const [codes, setCodes] = useState<CodeItem[]>([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        let active = true;
        fetchCodes(groupCode)
            .then((result) => {
                if (active) {
                    setCodes(result);
                }
            })
            .catch(() => {
                if (active) {
                    setCodes([]);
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
    }, [groupCode]);

    return { codes, loading };
}
