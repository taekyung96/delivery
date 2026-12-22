"use client";

import {
    createContext,
    useCallback,
    useContext,
    useEffect,
    useRef,
    useState,
    type ReactNode,
} from "react";

export type ToastVariant = "success" | "error";

export interface ToastAction {
    label: string;
    onClick: () => void;
    /** 화면을 옮기는 동작이면 true — 저장하지 않은 내용이 있으면 먼저 확인한다(`useUnsavedGuard`). */
    leaves?: boolean;
}

export interface ToastOptions {
    variant: ToastVariant;
    message: string;
    /** 이어서 할 동작(예: "다시 시도", 새 주문 "보기"). */
    action?: ToastAction;
}

interface ToastState extends ToastOptions {
    id: number;
}

interface ToastContextValue {
    toast: ToastState | null;
    showToast: (options: ToastOptions) => void;
    dismiss: () => void;
    /** 화면 아래 고정 버튼 바가 떠 있는 페이지면 true — 모바일 토스트를 그 위로 띄운다(F2). */
    hasBottomBar: boolean;
    setHasBottomBar: (value: boolean) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

/** 성공·실패 토스트가 자동으로 사라지기까지 걸리는 시간 (S3). */
const DISPLAY_MS = 3000;

/**
 * 토스트 상태를 트리 전체에 공급한다. 루트 레이아웃에 한 번만 둔다(F2).
 * 한 번에 토스트 하나만 유지한다 — 새 토스트가 오면 이전 타이머를 지우고 바로 바꾼다.
 */
export function ToastProvider({ children }: { children: ReactNode }) {
    const [toast, setToast] = useState<ToastState | null>(null);
    const [hasBottomBar, setHasBottomBar] = useState(false);
    const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
    const idRef = useRef(0);

    const dismiss = useCallback(() => {
        if (timerRef.current) {
            clearTimeout(timerRef.current);
            timerRef.current = null;
        }
        setToast(null);
    }, []);

    const showToast = useCallback((options: ToastOptions) => {
        if (timerRef.current) {
            clearTimeout(timerRef.current);
        }
        idRef.current += 1;
        setToast({ ...options, id: idRef.current });
        timerRef.current = setTimeout(() => {
            setToast(null);
            timerRef.current = null;
        }, DISPLAY_MS);
    }, []);

    // 언마운트(화면 전체가 사라지는 경우) 시 남은 타이머를 정리한다
    useEffect(
        () => () => {
            if (timerRef.current) {
                clearTimeout(timerRef.current);
            }
        },
        [],
    );

    return (
        <ToastContext.Provider
            value={{
                toast,
                showToast,
                dismiss,
                hasBottomBar,
                setHasBottomBar,
            }}
        >
            {children}
        </ToastContext.Provider>
    );
}

function useToastContext(): ToastContextValue {
    const ctx = useContext(ToastContext);
    if (!ctx) {
        throw new Error("useToast는 ToastProvider 안에서만 쓸 수 있어요");
    }
    return ctx;
}

/**
 * 저장·삭제·전환 같은 동작의 성공·실패 결과를 토스트로 띄운다(F2·F4).
 * 입력값 오류(칸 아래 문구로 보여줄 것)에는 쓰지 않는다.
 *
 * @example
 * const { showToast } = useToast();
 * showToast({ variant: "success", message: "가게 정보를 저장했어요" });
 * showToast({
 *     variant: "error",
 *     message: "저장하지 못했어요",
 *     action: { label: "다시 시도", onClick: handleSave },
 * });
 */
export function useToast(): { showToast: (options: ToastOptions) => void } {
    const { showToast } = useToastContext();
    return { showToast };
}

/**
 * 화면 아래 고정 버튼 바가 있는 페이지(가게 저장 바·메뉴 저장 바 등)에서 등록한다.
 * 모바일 토스트를 그 버튼 바 위로 띄운다. 화면을 떠나면 자동으로 해제한다(F2 bottomOffset).
 */
export function useToastBottomOffset(active: boolean): void {
    const { setHasBottomBar } = useToastContext();
    useEffect(() => {
        if (!active) {
            return;
        }
        setHasBottomBar(true);
        return () => setHasBottomBar(false);
    }, [active, setHasBottomBar]);
}

/** 변형별 아이콘 선 색. 배경은 공통으로 어두운 text-primary 톤을 쓴다. */
function ToastIcon({ variant }: { variant: ToastVariant }) {
    if (variant === "success") {
        return (
            <svg
                width="20"
                height="20"
                viewBox="0 0 24 24"
                fill="none"
                stroke="#34C38F"
                strokeWidth="2.4"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
                className="shrink-0"
            >
                <circle cx="12" cy="12" r="9" />
                <path d="M8 12.5l2.5 2.5L16 9.5" />
            </svg>
        );
    }
    return (
        <svg
            width="20"
            height="20"
            viewBox="0 0 24 24"
            fill="none"
            stroke="#FF8A80"
            strokeWidth="2.4"
            strokeLinecap="round"
            aria-hidden="true"
            className="shrink-0"
        >
            <circle cx="12" cy="12" r="9" />
            <path d="M12 7.5v5.5M12 16.5v.01" />
        </svg>
    );
}

/**
 * 화면에 떠 있는 토스트 한 개(S3). 모바일(768px 미만)은 화면 아래(고정 버튼 바가 있으면 그 위),
 * 태블릿·PC는 오른쪽 위에 둔다. `role="status"`·`aria-live="polite"`로 스크린리더에 알리고,
 * 움직임 줄이기 설정이면 나타나는 움직임 없이 바로 보인다.
 */
export function Toast() {
    const { toast, dismiss, hasBottomBar } = useToastContext();
    if (!toast) {
        return null;
    }

    return (
        <div
            key={toast.id}
            className={`fixed inset-x-4 z-50 motion-safe:animate-[toast-in_200ms_ease-out] md:inset-x-auto md:top-6 md:right-6 md:bottom-auto md:left-auto md:w-100 ${
                hasBottomBar ? "bottom-24 md:bottom-auto" : "bottom-4"
            }`}
        >
            <div
                role="status"
                aria-live="polite"
                className="flex min-h-13 items-center gap-2.5 rounded-xl bg-text-primary px-4 py-2 text-body-sm font-medium text-white shadow-lg"
            >
                <ToastIcon variant={toast.variant} />
                <span className="min-w-0 flex-1">{toast.message}</span>
                {toast.action && (
                    <button
                        type="button"
                        data-leave={toast.action.leaves ? "" : undefined}
                        onClick={() => {
                            dismiss();
                            toast.action?.onClick();
                        }}
                        className="shrink-0 text-label font-bold text-primary-subtle"
                    >
                        {toast.action.label}
                    </button>
                )}
            </div>
        </div>
    );
}
