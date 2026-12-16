"use client";

import { useEffect, useState } from "react";
import { fetchMe } from "@/lib/api/auth";
import type { AuthUser } from "@/types/auth";

/**
 * useAuth가 돌려주는 로그인 상태.
 */
export interface AuthState {
    user: AuthUser | null;
    loading: boolean;
}

/**
 * 로그인한 사용자 정보를 불러온다. 로그인하지 않았으면 user가 null.
 */
export function useAuth(): AuthState {
    const [state, setState] = useState<AuthState>({
        user: null,
        loading: true,
    });

    useEffect(() => {
        let active = true;
        fetchMe()
            .then((user) => {
                if (active) {
                    setState({ user, loading: false });
                }
            })
            .catch(() => {
                if (active) {
                    setState({ user: null, loading: false });
                }
            });
        return () => {
            active = false;
        };
    }, []);

    return state;
}
