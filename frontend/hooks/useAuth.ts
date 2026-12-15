"use client";

import { useEffect, useState } from "react";
import { fetchMe } from "@/lib/api/auth";
import type { AuthMember } from "@/types/auth";

/**
 * useAuth가 돌려주는 로그인 상태.
 */
export interface AuthState {
    member: AuthMember | null;
    loading: boolean;
}

/**
 * 로그인한 회원 정보를 불러온다. 로그인하지 않았으면 member가 null.
 */
export function useAuth(): AuthState {
    const [state, setState] = useState<AuthState>({
        member: null,
        loading: true,
    });

    useEffect(() => {
        let active = true;
        fetchMe()
            .then((member) => {
                if (active) {
                    setState({ member, loading: false });
                }
            })
            .catch(() => {
                if (active) {
                    setState({ member: null, loading: false });
                }
            });
        return () => {
            active = false;
        };
    }, []);

    return state;
}
