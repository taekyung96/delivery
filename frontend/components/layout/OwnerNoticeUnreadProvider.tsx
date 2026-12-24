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
import {
    fetchUnreadNoticeCount,
    markAllNoticesRead,
    markNoticeRead,
} from "@/lib/api/notice";

interface NoticeUnreadContextValue {
    /** 안 읽은 공지 수. 처음 불러오기 전이면 0. */
    count: number;
    /** 이 화면에서 읽어, 받아 둔 목록의 unread보다 먼저 읽음으로 보여 줄 공지. */
    readIds: ReadonlySet<number>;
    markRead: (noticeId: number) => void;
    /** noticeIds는 지금 화면에 받아 둔 공지. */
    markAllRead: (noticeIds: number[]) => void;
}

const NoticeUnreadContext = createContext<NoticeUnreadContextValue | null>(
    null,
);

/**
 * 사장님의 안 읽은 공지 수와 읽음 저장. 들어올 때·창으로 돌아올 때·읽음 저장 뒤에 서버 값을 다시 읽는다.
 */
export function OwnerNoticeUnreadProvider({
    children,
}: {
    children: ReactNode;
}) {
    const [count, setCount] = useState(0);
    const [readIds, setReadIds] = useState<ReadonlySet<number>>(new Set());
    // 이미 보냈거나 읽음으로 바꾼 공지. 다시 그려져도 한 번만 보낸다
    const sentRef = useRef(new Set<number>());
    const failedRef = useRef(new Set<number>());
    const pendingRef = useRef(0);
    const sequenceRef = useRef(0);

    const refresh = useCallback(() => {
        const sequence = ++sequenceRef.current;
        fetchUnreadNoticeCount()
            .then((value) => {
                // 더 늦게 보낸 조회나 읽음이 있으면 이 응답은 버린다
                if (sequence !== sequenceRef.current) {
                    return;
                }
                // 저장에 실패한 공지는 서버 값(안 읽음)으로 되돌린다
                const failed = failedRef.current;
                if (failed.size > 0) {
                    failed.forEach((id) => sentRef.current.delete(id));
                    setReadIds(new Set(sentRef.current));
                    failed.clear();
                }
                setCount(value);
            })
            .catch(() => {
                // 숫자를 못 읽어도 화면은 그대로 쓴다
            });
    }, []);

    useEffect(() => {
        refresh();
        function handleReturn() {
            if (document.visibilityState === "visible") {
                refresh();
            }
        }
        window.addEventListener("focus", handleReturn);
        document.addEventListener("visibilitychange", handleReturn);
        return () => {
            window.removeEventListener("focus", handleReturn);
            document.removeEventListener("visibilitychange", handleReturn);
        };
    }, [refresh]);

    /** 화면을 먼저 바꾸고 뒤에서 저장한다. */
    const save = useCallback(
        (noticeIds: number[], request: () => Promise<void>) => {
            noticeIds.forEach((id) => sentRef.current.add(id));
            setReadIds(new Set(sentRef.current));
            sequenceRef.current++;
            pendingRef.current++;
            request()
                .then(() => true)
                .catch(() => {
                    noticeIds.forEach((id) => failedRef.current.add(id));
                    return false;
                })
                .then((saved) => {
                    pendingRef.current--;
                    // 실패는 조용히 두고 다음에 불러올 때 맞춘다
                    if (saved && pendingRef.current === 0) {
                        refresh();
                    }
                });
        },
        [refresh],
    );

    const markRead = useCallback(
        (noticeId: number) => {
            if (sentRef.current.has(noticeId)) {
                return;
            }
            setCount((value) => Math.max(0, value - 1));
            save([noticeId], () => markNoticeRead(noticeId));
        },
        [save],
    );

    const markAllRead = useCallback(
        (noticeIds: number[]) => {
            setCount(0);
            save(noticeIds, markAllNoticesRead);
        },
        [save],
    );

    return (
        <NoticeUnreadContext.Provider
            value={{ count, readIds, markRead, markAllRead }}
        >
            {children}
        </NoticeUnreadContext.Provider>
    );
}

/** `OwnerNoticeUnreadProvider` 안에서 안 읽은 공지 상태를 읽고 쓴다. */
export function useNoticeUnread(): NoticeUnreadContextValue {
    const ctx = useContext(NoticeUnreadContext);
    if (!ctx) {
        throw new Error(
            "useNoticeUnread는 OwnerNoticeUnreadProvider 안에서만 쓸 수 있어요",
        );
    }
    return ctx;
}
