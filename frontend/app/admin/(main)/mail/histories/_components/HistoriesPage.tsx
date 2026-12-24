"use client";

import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { ListToolbar } from "@/components/common/ListToolbar";
import { Pagination } from "@/components/common/Pagination";
import { PeriodField } from "@/components/common/PeriodField";
import { SearchField } from "@/components/common/SearchField";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchMailHistories } from "@/lib/api/adminMail";
import { mailFailureLabel } from "@/lib/constants/mailFailure";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { recentPeriod } from "@/lib/utils/seoulTime";
import type { MailHistoryItem, MailSendResult } from "@/types/adminMail";
import type { DatePeriod } from "@/types/period";
import { MailSection } from "../../_components/MailSection";

const RESULT_FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "SUCCESS", label: "보냄", countKey: "success" },
    { value: "FAIL", label: "실패", countKey: "fail" },
] as const;

function ResultBadges({ item }: { item: MailHistoryItem }) {
    return (
        <span className="flex gap-1">
            <Badge variant={item.success ? "success" : "danger"}>
                {item.success ? "보냄" : "실패"}
            </Badge>
            {item.test && <Badge variant="neutral">테스트</Badge>}
        </span>
    );
}

/** 발송 이력 목록. 결과·기간·검색으로 좁힌다. */
export function HistoriesPage() {
    const [result, setResult] = useState<MailSendResult | null>(null);
    const [period, setPeriod] = useState<DatePeriod | null>(() =>
        recentPeriod(30),
    );
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([result, period, q, page]),
        () =>
            fetchMailHistories({
                result: result ?? undefined,
                ...period,
                q: q || undefined,
                page,
            }),
        "이력을 불러오지 못했어요",
    );
    const items = loading ? null : data?.items;

    return (
        <MailSection>
            <ListToolbar
                onReset={() => {
                    setResult(null);
                    setPeriod(recentPeriod(30));
                    setQ("");
                    setPage(0);
                }}
                filters={
                    <FilterChips<MailSendResult | null>
                        label="결과"
                        options={RESULT_FILTERS.map((filter) => ({
                            value: filter.value,
                            label: filter.label,
                            count: data?.counts[filter.countKey],
                        }))}
                        value={result}
                        onChange={(next) => {
                            setResult(next);
                            setPage(0);
                        }}
                    />
                }
                period={
                    <PeriodField
                        label="보낸 날짜"
                        value={period}
                        onChange={(next) => {
                            setPeriod(next);
                            setPage(0);
                        }}
                    />
                }
                search={
                    <SearchField
                        heading="찾기"
                        label="받는 사람 이름 또는 이메일로 찾기"
                        placeholder="받는 사람 이름 또는 이메일로 찾기"
                        onSearch={(keyword) => {
                            setQ(keyword);
                            setPage(0);
                        }}
                    />
                }
            />
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            {loading && <ListSkeleton label="발송 이력을 불러오는 중이에요" />}
            {items && items.length === 0 && (
                <p className="text-body-sm text-text-secondary">
                    조건에 맞는 발송 이력이 없어요.
                </p>
            )}
            {items && items.length > 0 && (
                <>
                    <div className={TABLE_WRAP_CLASS}>
                        <table className="w-full border-collapse">
                            <thead>
                                <tr>
                                    {[
                                        "보낸 시각",
                                        "메일",
                                        "받는 사람",
                                        "이메일",
                                        "결과",
                                        "실패 이유",
                                    ].map((head) => (
                                        <th
                                            key={head}
                                            // 1280px 미만에서는 표가 넘치지 않게 이메일 열을 뺀다
                                            className={`${TH_CLASS} ${head === "이메일" ? "hidden xl:table-cell" : ""}`}
                                        >
                                            {head}
                                        </th>
                                    ))}
                                </tr>
                            </thead>
                            <tbody>
                                {items.map((item) => (
                                    <tr key={item.historyId}>
                                        <td
                                            className={`${TD_CLASS} tabular-nums`}
                                        >
                                            {formatFullDateTime(item.sentAt)}
                                        </td>
                                        <td className={TD_CLASS}>
                                            {item.templateName}
                                            {item.campaignName && (
                                                <span className="block text-caption text-text-tertiary">
                                                    {item.campaignName}
                                                </span>
                                            )}
                                        </td>
                                        <td className={`${TD_CLASS} font-bold`}>
                                            {item.userName}
                                        </td>
                                        <td
                                            className={`${TD_CLASS} hidden text-text-secondary xl:table-cell`}
                                        >
                                            {item.maskedEmail}
                                        </td>
                                        <td className={TD_CLASS}>
                                            <ResultBadges item={item} />
                                        </td>
                                        <td
                                            className={`${TD_CLASS} text-text-secondary`}
                                        >
                                            {mailFailureLabel(
                                                item.failureReason,
                                            )}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                    <div className="flex flex-col gap-3 md:hidden">
                        {items.map((item) => (
                            <ListCard key={item.historyId}>
                                <span className="flex items-center justify-between gap-2">
                                    <strong className="text-body">
                                        {item.userName}
                                    </strong>
                                    <ResultBadges item={item} />
                                </span>
                                <span className="text-label text-text-secondary">
                                    {item.templateName}
                                    {item.campaignName &&
                                        ` · ${item.campaignName}`}
                                </span>
                                <span className="text-caption text-text-tertiary">
                                    {item.maskedEmail} ·{" "}
                                    <span className="whitespace-nowrap">
                                        {formatFullDateTime(item.sentAt)}
                                    </span>
                                    {!item.success && (
                                        <span className="block">
                                            {mailFailureLabel(
                                                item.failureReason,
                                            )}
                                        </span>
                                    )}
                                </span>
                            </ListCard>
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
                다시 보내려면 사장님 상세에서 설정 링크를 다시 보내 주세요. 메일
                본문과 링크는 저장하지 않아요.
            </p>
        </MailSection>
    );
}
