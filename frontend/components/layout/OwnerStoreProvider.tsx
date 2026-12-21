"use client";

import {
    createContext,
    startTransition,
    useCallback,
    useContext,
    useEffect,
    useOptimistic,
    useState,
    type ReactNode,
} from "react";
import { useToast } from "@/components/common/Toast";
import { ApiError } from "@/lib/api/client";
import { changeStoreOpen, fetchMyStore } from "@/lib/api/store";
import type { StoreDetail } from "@/types/store";

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

interface OwnerStoreContextValue {
    /** 가게 정보(영업 상태는 옵티미스틱 값 — 전환 중에는 바로 바뀐 값을 보여준다). */
    store: StoreDetail | null;
    loading: boolean;
    error: string | null;
    /** 저장·사진 업로드처럼 서버가 가게 전체를 돌려줄 때 그 값으로 바꾼다. */
    setStore: (store: StoreDetail) => void;
    /** 영업 상태를 옵티미스틱으로 전환한다. 실패하면 자동으로 원래대로 돌아가고 실패 토스트를 띄운다(F5). */
    setOpen: (open: boolean) => void;
    /** 가게 정보를 다시 불러온다. */
    refresh: () => Promise<void>;
}

const OwnerStoreContext = createContext<OwnerStoreContextValue | null>(null);

/**
 * 로그인한 사장님의 가게 정보를 한 번만 불러와 트리 전체(가게 관리 화면·사이드바 카드·빠른 변경)가
 * 같은 값을 보게 한다(O1). 한쪽에서 영업 상태를 바꾸면 다른 쪽에도 바로 반영된다.
 */
export function OwnerStoreProvider({ children }: { children: ReactNode }) {
    const { showToast } = useToast();
    const [store, setStore] = useState<StoreDetail | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [optimisticStore, setOptimisticOpen] = useOptimistic(
        store,
        (state, open: boolean) => (state ? { ...state, open } : state),
    );

    /** 이벤트 핸들러에서 호출하는 다시 불러오기 — 로딩 상태를 다시 true로 보여준다. */
    const refresh = useCallback(async () => {
        setLoading(true);
        setError(null);
        try {
            const result = await fetchMyStore();
            setStore(result);
        } catch (err) {
            setError(messageOf(err, "가게 정보를 불러오지 못했어요"));
        } finally {
            setLoading(false);
        }
    }, []);

    // 처음 마운트될 때 한 번만 불러온다. loading은 useState 초기값이 이미 true라 effect 몸체에서
    // 동기적으로 setState를 부르지 않도록(react-hooks/set-state-in-effect) 결과가 온 뒤에만 상태를 바꾼다
    useEffect(() => {
        let active = true;
        fetchMyStore()
            .then((result) => {
                if (active) {
                    setStore(result);
                }
            })
            .catch((err: unknown) => {
                if (active) {
                    setError(messageOf(err, "가게 정보를 불러오지 못했어요"));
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
    }, []);

    function setOpen(open: boolean) {
        if (!store) {
            return;
        }
        // 누르는 즉시 바뀐 값을 보여주고(옵티미스틱), 실패하면 store가 그대로라 자동으로 원래 값으로 돌아간다
        startTransition(async () => {
            setOptimisticOpen(open);
            try {
                const result = await changeStoreOpen(open);
                setStore(result);
            } catch (err) {
                showToast({
                    variant: "error",
                    message: messageOf(err, "영업 상태를 바꾸지 못했어요"),
                });
            }
        });
    }

    return (
        <OwnerStoreContext.Provider
            value={{
                store: optimisticStore,
                loading,
                error,
                setStore,
                setOpen,
                refresh,
            }}
        >
            {children}
        </OwnerStoreContext.Provider>
    );
}

/** `OwnerStoreProvider` 안에서 가게 정보·영업 상태 전환을 읽고 쓴다. */
export function useOwnerStore(): OwnerStoreContextValue {
    const ctx = useContext(OwnerStoreContext);
    if (!ctx) {
        throw new Error(
            "useOwnerStore는 OwnerStoreProvider 안에서만 쓸 수 있어요",
        );
    }
    return ctx;
}
