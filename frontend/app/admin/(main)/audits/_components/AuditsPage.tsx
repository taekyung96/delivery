"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { ListToolbar } from "@/components/common/ListToolbar";
import { Pagination } from "@/components/common/Pagination";
import { PeriodField } from "@/components/common/PeriodField";
import { SearchField } from "@/components/common/SearchField";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchAudits } from "@/lib/api/adminQuery";
import {
    formatFullDateTime,
    formatFullDateTimeSeconds,
} from "@/lib/utils/formatDateTime";
import { recentPeriod } from "@/lib/utils/seoulTime";
import type { AuditType } from "@/types/adminQuery";
import type { DatePeriod } from "@/types/period";

const TYPE_FILTERS: { value: AuditType | null; label: string }[] = [
    { value: null, label: "전체" },
    { value: "ACCOUNT", label: "계정" },
    { value: "MAIL", label: "메일" },
    { value: "NOTICE", label: "공지" },
    { value: "ORDER", label: "주문" },
    { value: "SETTING", label: "설정" },
];

/** 운영자 작업 기록 목록. 종류·기간·검색으로 좁힌다. 조회만 한다. */
export function AuditsPage() {
    const menuName = useAdminMenuName("AUDIT");
    const [type, setType] = useState<AuditType | null>(null);
    const [period, setPeriod] = useState<DatePeriod | null>(() =>
        recentPeriod(30),
    );
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([type, period, q, page]),
        () =>
            fetchAudits({
                type: type ?? undefined,
                ...period,
                q,
                page,
            }),
        "작업 기록을 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    <ListToolbar
                        onReset={() => {
                            setType(null);
                            setPeriod(recentPeriod(30));
                            setQ("");
                            setPage(0);
                        }}
                        filtersFirst
                        filters={
                            <FilterChips<AuditType | null>
                                label="종류"
                                options={TYPE_FILTERS}
                                value={type}
                                onChange={(next) => {
                                    setType(next);
                                    setPage(0);
                                }}
                            />
                        }
                        period={
                            <PeriodField
                                label="작업일"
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
                                label="운영자 또는 대상으로 찾기"
                                placeholder="운영자 또는 대상으로 찾기"
                                onSearch={(keyword) => {
                                    setQ(keyword);
                                    setPage(0);
                                }}
                            />
                        }
                    />
                    <ListState
                        error={error}
                        loading={loading}
                        loadingLabel="작업 기록을 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="조건에 맞는 작업 기록이 없어요."
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead className="bg-bg-subtle">
                                    <tr>
                                        <th className={TH_CLASS}>일시</th>
                                        <th className={TH_CLASS}>운영자</th>
                                        <th className={TH_CLASS}>작업</th>
                                        <th className={TH_CLASS}>대상</th>
                                        <th className={TH_CLASS}>내용</th>
                                        <th className={TH_CLASS}>IP</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr key={item.auditLogId}>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {formatFullDateTimeSeconds(
                                                    item.createdAt,
                                                )}
                                            </td>
                                            <td className={TD_CLASS}>
                                                {item.adminName}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <Badge variant="neutral">
                                                    {item.actionLabel}
                                                </Badge>
                                            </td>
                                            <td
                                                className={`${TD_CLASS} font-bold`}
                                            >
                                                {item.targetName}
                                            </td>
                                            <td className={TD_CLASS}>
                                                {item.detail ?? "—"}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {item.maskedIp}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                        <div className="flex flex-col gap-3 md:hidden">
                            {items.map((item) => (
                                <ListCard key={item.auditLogId}>
                                    <span className="flex flex-col gap-1">
                                        <span className="flex items-center justify-between gap-2">
                                            <Badge variant="neutral">
                                                {item.actionLabel}
                                            </Badge>
                                            <span className="text-caption text-text-tertiary tabular-nums">
                                                {formatFullDateTime(
                                                    item.createdAt,
                                                )}
                                            </span>
                                        </span>
                                        <strong className="text-body-sm">
                                            {item.targetName}
                                        </strong>
                                        <span className="text-caption text-text-secondary">
                                            {item.detail
                                                ? `${item.detail} · ${item.adminName}`
                                                : item.adminName}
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
                    <p className="text-caption text-text-tertiary">
                        기록은 고치거나 지울 수 없어요. 화면을 보기만 한 것은
                        남기지 않아요.
                    </p>
                </div>
            </PageBody>
        </>
    );
}
