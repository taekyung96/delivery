"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import Link from "next/link";
import { useMemo, useState } from "react";
import { Badge } from "@/components/common/Badge";
import { LINK_BUTTON_CLASS } from "@/components/common/Button";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { NoticeBadge } from "@/components/common/NoticeContent";
import { Pagination } from "@/components/common/Pagination";
import { PlusIcon } from "@/components/common/PlusIcon";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminNotices } from "@/lib/api/notice";
import {
    NOTICE_AUDIENCE_LABEL,
    NOTICE_STATUS_LABEL,
} from "@/lib/constants/notice";
import { formatSeoulDateTime } from "@/lib/utils/seoulTime";
import type { NoticeStatus } from "@/types/notice";

const NEW_PATH = "/admin/notices/new";

const STATUS_FILTERS: { value: NoticeStatus | null; label: string }[] = [
    { value: null, label: "전체" },
    ...(["ACTIVE", "SCHEDULED", "ENDED"] as const).map((value) => ({
        value,
        label: NOTICE_STATUS_LABEL[value],
    })),
];

function StatusBadge({ status }: { status: NoticeStatus }) {
    return (
        <Badge variant={status === "ACTIVE" ? "primary" : "neutral"}>
            {NOTICE_STATUS_LABEL[status]}
        </Badge>
    );
}

/** 운영자 공지·이벤트 목록. 태블릿·PC는 표, 모바일은 카드. */
export function NoticesPage() {
    const menuName = useAdminMenuName("NOTICE");
    const [status, setStatus] = useState<NoticeStatus | null>(null);
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([status, page]),
        () => fetchAdminNotices({ status: status ?? undefined, page }),
        "공지를 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    const mobileAction = useMemo(
        () => (
            <Link
                href={NEW_PATH}
                aria-label="공지 쓰기"
                className="flex size-11 shrink-0 items-center justify-center text-primary"
            >
                <PlusIcon size={24} />
            </Link>
        ),
        [],
    );
    useMobileTopBar({ action: mobileAction });

    return (
        <>
            <PageHeader
                title={menuName}
                actions={
                    <Link href={NEW_PATH} className={LINK_BUTTON_CLASS}>
                        <PlusIcon size={18} />
                        공지 쓰기
                    </Link>
                }
            />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    <FilterChips<NoticeStatus | null>
                        label="상태"
                        options={STATUS_FILTERS}
                        value={status}
                        onChange={(next) => {
                            setStatus(next);
                            setPage(0);
                        }}
                    />
                    <ListState
                        error={error}
                        loading={loading}
                        loadingLabel="공지를 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText={
                            status
                                ? "조건에 맞는 공지가 없어요."
                                : "아직 공지가 없어요."
                        }
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead className="bg-bg-subtle">
                                    <tr>
                                        <th className={TH_CLASS}>종류</th>
                                        <th className={TH_CLASS}>제목</th>
                                        <th className={TH_CLASS}>받는 사람</th>
                                        <th className={TH_CLASS}>게시 기간</th>
                                        <th className={TH_CLASS}>상태</th>
                                        <th
                                            className={`${TH_CLASS} hidden xl:table-cell`}
                                        >
                                            작성자
                                        </th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr key={item.noticeId}>
                                            <td className={TD_CLASS}>
                                                <NoticeBadge
                                                    noticeType={item.noticeType}
                                                    important={item.important}
                                                />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} font-bold whitespace-normal!`}
                                            >
                                                <Link
                                                    href={`/admin/notices/${item.noticeId}`}
                                                    className="flex min-h-11 items-center"
                                                >
                                                    {item.noticeTitle}
                                                </Link>
                                            </td>
                                            <td className={TD_CLASS}>
                                                {
                                                    NOTICE_AUDIENCE_LABEL[
                                                        item.noticeAudience
                                                    ]
                                                }
                                            </td>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {/* 1280px 미만은 두 줄 */}
                                                <span className="block xl:inline">
                                                    {formatSeoulDateTime(
                                                        item.startsAt,
                                                    )}
                                                    {" ~ "}
                                                </span>
                                                {formatSeoulDateTime(
                                                    item.endsAt,
                                                )}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <StatusBadge
                                                    status={item.status}
                                                />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} hidden xl:table-cell`}
                                            >
                                                {item.authorName}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                        <div className="flex flex-col gap-3 md:hidden">
                            {items.map((item) => (
                                <ListCard
                                    key={item.noticeId}
                                    href={`/admin/notices/${item.noticeId}`}
                                >
                                    <span className="flex flex-col gap-1">
                                        <span className="flex items-center justify-between gap-2">
                                            <StatusBadge status={item.status} />
                                            <span className="text-caption text-text-secondary">
                                                {
                                                    NOTICE_AUDIENCE_LABEL[
                                                        item.noticeAudience
                                                    ]
                                                }
                                            </span>
                                        </span>
                                        <span className="flex items-center gap-2">
                                            <NoticeBadge
                                                noticeType={item.noticeType}
                                                important={item.important}
                                            />
                                            <strong className="min-w-0 text-body-sm">
                                                {item.noticeTitle}
                                            </strong>
                                        </span>
                                        <span className="text-caption text-text-tertiary tabular-nums">
                                            {formatSeoulDateTime(item.startsAt)}{" "}
                                            ~ {formatSeoulDateTime(item.endsAt)}
                                        </span>
                                    </span>
                                </ListCard>
                            ))}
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
        </>
    );
}
