"use client";

import Link from "next/link";
import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { FilterChips } from "@/components/common/FilterChips";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { Pagination } from "@/components/common/Pagination";
import { SearchField } from "@/components/common/SearchField";
import { TD_CLASS, TH_CLASS } from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchCampaigns } from "@/lib/api/adminMail";
import {
    CAMPAIGN_STATUS,
    recipientSourceLabel,
} from "@/lib/constants/mailCampaign";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import type { CampaignStatus, MailCampaignRow } from "@/types/adminMail";
import { MailSection } from "../../_components/MailSection";

const FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "DRAFT", label: "작성 중", countKey: "draft" },
    { value: "SENDING", label: "보내는 중", countKey: "sending" },
    { value: "DONE", label: "완료", countKey: "done" },
] as const;

function StatusBadges({ item }: { item: MailCampaignRow }) {
    const status = CAMPAIGN_STATUS[item.status];
    return (
        <span className="flex gap-1">
            <Badge variant={status.badge}>{status.label}</Badge>
            {item.failedCount > 0 && (
                <Badge variant="danger">실패 {item.failedCount}</Badge>
            )}
        </span>
    );
}

/** 캠페인 목록. 상태·이름으로 좁힌다. */
export function CampaignsPage() {
    const [status, setStatus] = useState<CampaignStatus | null>(null);
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([status, q, page]),
        () => fetchCampaigns({ status: status ?? undefined, q, page }),
        "목록을 불러오지 못했어요",
    );
    const items = loading ? null : data?.items;

    return (
        <MailSection
            create={{
                label: "캠페인 만들기",
                href: "/admin/mail/campaigns/new",
            }}
        >
            <div className="flex flex-col-reverse gap-3 lg:flex-row lg:items-center lg:justify-between">
                <FilterChips<CampaignStatus | null>
                    label="상태"
                    options={FILTERS.map((filter) => ({
                        value: filter.value,
                        label: filter.label,
                        count: data?.counts[filter.countKey],
                    }))}
                    value={status}
                    onChange={(next) => {
                        setStatus(next);
                        setPage(0);
                    }}
                />
                <SearchField
                    label="캠페인 이름 검색"
                    placeholder="캠페인 이름으로 찾기"
                    onSearch={(keyword) => {
                        setQ(keyword);
                        setPage(0);
                    }}
                />
            </div>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            {loading && (
                <ListSkeleton label="캠페인 목록을 불러오는 중이에요" />
            )}
            {items && items.length === 0 && (
                <p className="text-body-sm text-text-secondary">
                    조건에 맞는 캠페인이 없어요.
                </p>
            )}
            {items && items.length > 0 && (
                <>
                    <div className="hidden overflow-x-auto rounded-xl border border-border-default md:block">
                        <table className="w-full border-collapse">
                            <thead>
                                <tr>
                                    <th className={TH_CLASS}>캠페인</th>
                                    {/* 1280px 미만에서는 표가 넘치지 않게 받는 사람 열을 뺀다 */}
                                    <th
                                        className={`${TH_CLASS} hidden xl:table-cell`}
                                    >
                                        받는 사람
                                    </th>
                                    <th className={TH_CLASS}>인원</th>
                                    <th className={TH_CLASS}>상태</th>
                                    <th className={TH_CLASS}>보냄</th>
                                    <th className={TH_CLASS}>보낸 시각</th>
                                </tr>
                            </thead>
                            <tbody>
                                {items.map((item) => {
                                    const draft = item.status === "DRAFT";
                                    return (
                                        <tr key={item.campaignId}>
                                            <td
                                                className={`${TD_CLASS} whitespace-normal! font-bold`}
                                            >
                                                <Link
                                                    href={`/admin/mail/campaigns/${item.campaignId}`}
                                                >
                                                    {item.campaignName}
                                                </Link>
                                            </td>
                                            <td
                                                className={`${TD_CLASS} hidden xl:table-cell`}
                                            >
                                                {draft
                                                    ? "—"
                                                    : recipientSourceLabel(
                                                          item.recipientSource,
                                                          item.ownerFilter,
                                                      )}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {draft
                                                    ? "—"
                                                    : `${item.totalCount}명`}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <StatusBadges item={item} />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {draft
                                                    ? "—"
                                                    : `${item.sentCount} / ${item.totalCount}`}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary tabular-nums`}
                                            >
                                                {item.startedAt
                                                    ? formatFullDateTime(
                                                          item.startedAt,
                                                      )
                                                    : "—"}
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                    <div className="flex flex-col gap-3 md:hidden">
                        {items.map((item) => (
                            <Link
                                key={item.campaignId}
                                href={`/admin/mail/campaigns/${item.campaignId}`}
                                className="flex flex-col gap-2 rounded-xl border border-border-default p-4"
                            >
                                <span className="flex items-center justify-between gap-2">
                                    <strong className="text-body">
                                        {item.campaignName}
                                    </strong>
                                    <StatusBadges item={item} />
                                </span>
                                {item.status === "DRAFT" ? (
                                    <span className="text-label text-text-secondary">
                                        {recipientSourceLabel(
                                            item.recipientSource,
                                            item.ownerFilter,
                                        ) ?? "받는 사람을 고르지 않았어요"}
                                    </span>
                                ) : (
                                    <>
                                        <span className="text-label text-text-secondary">
                                            {recipientSourceLabel(
                                                item.recipientSource,
                                                item.ownerFilter,
                                            )}{" "}
                                            {item.totalCount}명
                                        </span>
                                        <span className="text-caption text-text-tertiary">
                                            보냄 {item.sentCount} /{" "}
                                            {item.totalCount}
                                            {item.startedAt &&
                                                ` · ${formatFullDateTime(item.startedAt)}`}
                                        </span>
                                    </>
                                )}
                            </Link>
                        ))}
                    </div>
                </>
            )}
            {data && (
                <Pagination
                    page={page}
                    totalPages={data.totalPages}
                    onChange={setPage}
                />
            )}
            <p className="text-caption text-text-tertiary">
                캠페인은 사장님이나 올린 명단에 한 번에 보내는 안내 메일이에요.
                정지된 계정에는 보내지 않아요.
            </p>
        </MailSection>
    );
}
