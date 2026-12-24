"use client";

import { useEffect, useState } from "react";
import { AttachmentList } from "@/components/common/AttachmentList";
import { Dialog } from "@/components/common/Dialog";
import {
    NoticeActions,
    NoticeContent,
} from "@/components/common/NoticeContent";
import { useNoticeUnread } from "@/components/layout/OwnerNoticeUnreadProvider";
import { useAuth } from "@/hooks/useAuth";
import { downloadOwnerNoticeFile, fetchNoticePopups } from "@/lib/api/notice";
import {
    closeNotices,
    hideNoticesToday,
    visibleNotices,
} from "@/lib/utils/noticeHidden";
import { formatSeoulDate } from "@/lib/utils/seoulTime";
import type { OwnerNotice } from "@/types/notice";

/** 지금 화면에 다른 창(대화상자·서랍)이 열려 있는지. 숨겨진 화면의 것은 세지 않는다. */
function hasOpenDialog(): boolean {
    return [
        ...document.querySelectorAll('[aria-modal="true"], dialog[open]'),
    ].some((element) => element.getClientRects().length > 0);
}

function PagerButton({
    label,
    path,
    locked,
    onClick,
}: {
    label: string;
    path: string;
    locked: boolean;
    onClick: () => void;
}) {
    return (
        // 끝에서도 포커스가 남도록 disabled 대신 aria-disabled로 잠근다
        <button
            type="button"
            aria-label={label}
            aria-disabled={locked}
            onClick={locked ? undefined : onClick}
            className="flex size-11 items-center justify-center text-text-button-secondary aria-disabled:text-text-placeholder"
        >
            <svg
                viewBox="0 0 24 24"
                aria-hidden="true"
                className="size-5"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
            >
                <path d={path} />
            </svg>
        </button>
    );
}

/** 사장님 홈의 공지 모달. 게시 중인 공지를 한 창에서 넘겨 본다. 조회에 실패하면 띄우지 않는다. */
export function NoticePopup() {
    const userId = useAuth().user?.userId;
    const [notices, setNotices] = useState<OwnerNotice[]>([]);
    const [index, setIndex] = useState(0);

    useEffect(() => {
        if (userId === undefined) {
            return;
        }
        let active = true;
        fetchNoticePopups()
            .then((all) => {
                // 다른 창 위에 겹쳐 띄우지 않는다
                if (active && !hasOpenDialog()) {
                    setNotices(visibleNotices(userId, all));
                    setIndex(0);
                }
            })
            .catch(() => {
                // 공지를 못 불러와도 홈은 그대로 쓴다
            });
        return () => {
            active = false;
        };
    }, [userId]);

    const notice = notices[index];
    const { markRead } = useNoticeUnread();
    // 모달에서 보인 장만 읽음이다
    useEffect(() => {
        if (notice?.unread) {
            markRead(notice.noticeId);
        }
    }, [notice, markRead]);
    if (userId === undefined || !notice) {
        return null;
    }

    const ids = notices.map((item) => item.noticeId);
    function dismiss(remember: (userId: number, ids: number[]) => void) {
        remember(userId as number, ids);
        setNotices([]);
    }

    return (
        <Dialog
            open
            hideTitle
            title={notice.noticeTitle}
            onClose={() => dismiss(closeNotices)}
        >
            <NoticeContent
                noticeType={notice.noticeType}
                important={notice.important}
                date={formatSeoulDate(notice.startsAt)}
                title={notice.noticeTitle}
                bodyHtml={notice.bodyHtml}
                imageUrl={notice.imageUrl}
                attachments={
                    <AttachmentList
                        files={notice.files}
                        load={(fileId) =>
                            downloadOwnerNoticeFile(notice.noticeId, fileId)
                        }
                    />
                }
                aside={
                    notices.length > 1 && (
                        <span className="-my-2 flex items-center">
                            <PagerButton
                                label="이전 공지"
                                path="M15 5l-7 7 7 7"
                                locked={index === 0}
                                onClick={() => setIndex(index - 1)}
                            />
                            <span
                                aria-live="polite"
                                className="text-label font-medium whitespace-nowrap text-text-secondary tabular-nums"
                            >
                                {index + 1} / {notices.length}
                            </span>
                            <PagerButton
                                label="다음 공지"
                                path="M9 5l7 7-7 7"
                                locked={index === notices.length - 1}
                                onClick={() => setIndex(index + 1)}
                            />
                        </span>
                    )
                }
            />
            <NoticeActions
                onHideToday={() => dismiss(hideNoticesToday)}
                onClose={() => dismiss(closeNotices)}
            />
        </Dialog>
    );
}
