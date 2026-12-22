"use client";

import { useState, type ReactNode } from "react";
import { FilterChips } from "@/components/common/FilterChips";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { Pagination } from "@/components/common/Pagination";
import { SearchField } from "@/components/common/SearchField";
import { TH_CLASS } from "@/components/common/tableClass";
import { useLoad } from "@/hooks/useLoad";
import { fetchRecipients } from "@/lib/api/adminMail";
import type { MailRecipient, RecipientStatus } from "@/types/adminMail";

interface RecipientListProps {
    campaignId: number;
    refreshKey?: string;
    filters: {
        value: RecipientStatus | null;
        label: string;
        count: number;
    }[];
    heads: string[];
    /** 표 한 줄의 칸들. */
    row: (item: MailRecipient) => ReactNode;
    /** 모바일 카드 내용. */
    card: (item: MailRecipient) => ReactNode;
}

/** 받는 사람 목록: 상태 칩·검색·페이지. 태블릿·PC는 표, 모바일은 카드. */
export function RecipientList({
    campaignId,
    refreshKey = "",
    filters,
    heads,
    row,
    card,
}: RecipientListProps) {
    const [status, setStatus] = useState<RecipientStatus | null>(null);
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, error } = useLoad(
        JSON.stringify([status, q, page, refreshKey]),
        () =>
            fetchRecipients(campaignId, {
                status: status ?? undefined,
                q,
                page,
            }),
        "명단을 불러오지 못했어요",
    );
    // 자동 갱신 때 깜빡이지 않게 이전 목록을 둔 채 바꾼다
    const items = data?.items;

    return (
        <>
            <div className="flex flex-col-reverse gap-3 lg:flex-row lg:items-center lg:justify-between">
                <FilterChips<RecipientStatus | null>
                    label="상태"
                    options={filters}
                    value={status}
                    onChange={(next) => {
                        setStatus(next);
                        setPage(0);
                    }}
                />
                <SearchField
                    label="이름 또는 이메일 검색"
                    placeholder="이름 또는 이메일로 찾기"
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
            {!items && !error && (
                <ListSkeleton label="명단을 불러오는 중이에요" />
            )}
            {items && items.length === 0 && (
                <p className="text-body-sm text-text-secondary">
                    조건에 맞는 사람이 없어요.
                </p>
            )}
            {items && items.length > 0 && (
                <>
                    <div className="hidden overflow-x-auto rounded-xl border border-border-default md:block">
                        <table className="w-full border-collapse">
                            <thead>
                                <tr>
                                    {heads.map((head) => (
                                        <th key={head} className={TH_CLASS}>
                                            {head}
                                        </th>
                                    ))}
                                </tr>
                            </thead>
                            <tbody>
                                {items.map((item) => (
                                    <tr key={item.recipientId}>{row(item)}</tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                    <div className="flex flex-col gap-3 md:hidden">
                        {items.map((item) => (
                            <div
                                key={item.recipientId}
                                className="flex flex-col gap-2 rounded-xl border border-border-default p-4"
                            >
                                {card(item)}
                            </div>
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
        </>
    );
}
