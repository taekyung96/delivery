"use client";

import { useEffect, useState } from "react";
import { AttachmentList } from "@/components/common/AttachmentList";
import { Badge } from "@/components/common/Badge";
import { Dialog } from "@/components/common/Dialog";
import { ListState } from "@/components/common/ListState";
import { NoticeBadge, NoticeContent } from "@/components/common/NoticeContent";
import { Pagination } from "@/components/common/Pagination";
import { useNoticeUnread } from "@/components/layout/OwnerNoticeUnreadProvider";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { downloadOwnerNoticeFile, fetchOwnerNotices } from "@/lib/api/notice";
import { formatSeoulDate } from "@/lib/utils/seoulTime";
import type { OwnerNotice } from "@/types/notice";

function content(notice: OwnerNotice) {
    return (
        <NoticeContent
            noticeType={notice.noticeType}
            important={notice.important}
            ended={notice.ended}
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
        />
    );
}

/** 사장님 공지·이벤트 목록. 태블릿·PC는 목록 + 내용, 모바일은 목록에서 눌러 창으로 본다. */
export function OwnerNoticesPage() {
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        String(page),
        () => fetchOwnerNotices(page),
        "공지를 불러오지 못했어요",
    );
    const items = data?.items ?? [];
    const [selectedId, setSelectedId] = useState<number | null>(null);
    const [dialogOpen, setDialogOpen] = useState(false);
    const selected =
        items.find((item) => item.noticeId === selectedId) ?? items[0];

    const { count, readIds, markRead, markAllRead } = useNoticeUnread();

    // 내용이 화면에 보이면 읽음이다. 모바일은 창을 열었을 때, 그보다 넓으면 고른 공지가 바로 보인다
    useEffect(() => {
        if (
            selected?.unread &&
            (dialogOpen || window.matchMedia("(min-width: 768px)").matches)
        ) {
            markRead(selected.noticeId);
        }
    }, [selected, dialogOpen, markRead]);

    const readAll = count > 0 && (
        <button
            type="button"
            onClick={() => markAllRead(items.map((item) => item.noticeId))}
            className="min-h-11 px-2 text-label font-bold text-primary"
        >
            모두 읽음으로 표시
        </button>
    );

    function select(noticeId: number) {
        setSelectedId(noticeId);
        setDialogOpen(!window.matchMedia("(min-width: 768px)").matches);
    }

    return (
        <>
            <PageHeader title="공지·이벤트" actions={readAll} />
            <PageBody>
                <div className="flex flex-col gap-3">
                    {count > 0 && (
                        <div className="flex items-center justify-between gap-3 md:hidden">
                            <span className="text-label text-text-button-secondary">
                                안 읽은 공지 {count}개
                            </span>
                            {readAll}
                        </div>
                    )}
                    <ListState
                        error={error}
                        loading={loading}
                        loadingLabel="공지를 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="아직 공지가 없어요."
                    >
                        <div className="grid grid-cols-1 gap-4 md:grid-cols-11 md:items-start">
                            <ul className="flex min-w-0 flex-col gap-3 md:col-span-5 md:gap-2">
                                {items.map((item) => {
                                    const unread =
                                        item.unread &&
                                        !readIds.has(item.noticeId);
                                    return (
                                        <li key={item.noticeId}>
                                            <button
                                                type="button"
                                                aria-current={
                                                    item === selected
                                                        ? "true"
                                                        : undefined
                                                }
                                                onClick={() =>
                                                    select(item.noticeId)
                                                }
                                                className={`flex min-h-18 w-full flex-col gap-1 rounded-lg border border-border-default px-4 py-3 text-left ${item === selected ? "md:border-primary md:bg-primary-surface md:ring-1 md:ring-primary" : ""}`}
                                            >
                                                <span className="flex items-center gap-2">
                                                    <NoticeBadge
                                                        noticeType={
                                                            item.noticeType
                                                        }
                                                        important={
                                                            item.important
                                                        }
                                                    />
                                                    {item.ended && (
                                                        <Badge variant="neutral">
                                                            종료
                                                        </Badge>
                                                    )}
                                                    <span className="text-caption text-text-tertiary tabular-nums">
                                                        {formatSeoulDate(
                                                            item.startsAt,
                                                        )}
                                                    </span>
                                                    {item.files.length > 0 && (
                                                        <svg
                                                            viewBox="0 0 24 24"
                                                            role="img"
                                                            aria-label="첨부파일 있음"
                                                            className="size-4 shrink-0 text-text-tertiary"
                                                            fill="none"
                                                            stroke="currentColor"
                                                            strokeWidth="2"
                                                            strokeLinecap="round"
                                                            strokeLinejoin="round"
                                                        >
                                                            <path d="M20 11l-8.5 8.5a5 5 0 0 1-7-7L13 4a3.3 3.3 0 0 1 4.7 4.7l-8.5 8.4a1.7 1.7 0 0 1-2.4-2.4L14 7.5" />
                                                        </svg>
                                                    )}
                                                </span>
                                                <span className="flex min-w-0 items-center gap-2">
                                                    {unread && (
                                                        <span
                                                            role="img"
                                                            aria-label="안 읽음"
                                                            className="size-2 shrink-0 rounded-full bg-primary"
                                                        />
                                                    )}
                                                    <span
                                                        className={`min-w-0 text-body-sm break-words ${unread ? "font-bold text-text-primary" : "text-text-button-secondary"}`}
                                                    >
                                                        {item.noticeTitle}
                                                    </span>
                                                </span>
                                            </button>
                                        </li>
                                    );
                                })}
                            </ul>
                            {selected && (
                                <section
                                    aria-label="공지 내용"
                                    className="hidden min-w-0 rounded-xl border border-border-default p-5 md:col-span-6 md:block"
                                >
                                    {content(selected)}
                                </section>
                            )}
                        </div>
                    </ListState>
                    {data && (
                        <Pagination
                            page={page}
                            totalPages={data.totalPages}
                            onChange={setPage}
                        />
                    )}
                </div>
            </PageBody>
            <Dialog
                open={dialogOpen && !!selected}
                onClose={() => setDialogOpen(false)}
                title="공지·이벤트"
                mobileScreen={{}}
            >
                {selected && (
                    <div className="min-h-0 flex-1 overflow-y-auto p-4 md:p-0">
                        {content(selected)}
                    </div>
                )}
            </Dialog>
        </>
    );
}
