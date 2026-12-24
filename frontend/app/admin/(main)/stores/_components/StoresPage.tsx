"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import Link from "next/link";
import { useState } from "react";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { ListToolbar } from "@/components/common/ListToolbar";
import { Pagination } from "@/components/common/Pagination";
import { SearchField } from "@/components/common/SearchField";
import { StoreOpenStatus } from "@/components/common/StoreOpenStatus";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useCodes } from "@/hooks/useCodes";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminStores } from "@/lib/api/adminQuery";
import { categoryLabel } from "@/lib/utils/categoryLabel";
import { formatFullDate } from "@/lib/utils/formatDateTime";
import type { StoreAdminFilter } from "@/types/adminQuery";

const OPEN_FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "OPEN", label: "영업 중", countKey: "open" },
    { value: "CLOSED", label: "준비 중", countKey: "closed" },
] as const;

/** 운영자 가게 목록. 영업 상태·검색으로 좁힌다. */
export function StoresPage() {
    const menuName = useAdminMenuName("STORE");
    const { codes } = useCodes("STORE_CATEGORY");
    const [status, setStatus] = useState<StoreAdminFilter | null>(null);
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const { data, loading, error } = useLoad(
        JSON.stringify([status, q, page]),
        () => fetchAdminStores({ status: status ?? undefined, q, page }),
        "가게를 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    return (
        <>
            <PageHeader title={menuName} />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListToolbar
                        filters={
                            <FilterChips<StoreAdminFilter | null>
                                label="영업 상태"
                                options={OPEN_FILTERS.map((filter) => ({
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
                        }
                        search={
                            <SearchField
                                label="가게 또는 사장님 이름으로 찾기"
                                placeholder="가게 또는 사장님 이름으로 찾기"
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
                        loadingLabel="가게를 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="조건에 맞는 가게가 없어요."
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead>
                                    <tr>
                                        <th className={TH_CLASS}>가게</th>
                                        <th className={TH_CLASS}>분류</th>
                                        <th className={TH_CLASS}>사장님</th>
                                        <th className={TH_CLASS}>영업 상태</th>
                                        <th
                                            className={`${TH_CLASS} text-right`}
                                        >
                                            메뉴
                                        </th>
                                        {/* 1280px 미만에서는 표가 넘치지 않게 등록일 열을 뺀다 */}
                                        <th
                                            className={`${TH_CLASS} hidden xl:table-cell`}
                                        >
                                            등록일
                                        </th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr key={item.storeId}>
                                            <td
                                                className={`${TD_CLASS} font-bold`}
                                            >
                                                <Link
                                                    href={`/admin/stores/${item.storeId}`}
                                                    className="text-text-primary"
                                                >
                                                    {item.storeName}
                                                </Link>
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary`}
                                            >
                                                {categoryLabel(
                                                    codes,
                                                    item.categoryCodes,
                                                )}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary`}
                                            >
                                                {item.ownerName}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <StoreOpenStatus
                                                    open={item.open}
                                                />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-right tabular-nums`}
                                            >
                                                {item.menuCount}개
                                            </td>
                                            <td
                                                className={`${TD_CLASS} hidden text-text-secondary tabular-nums xl:table-cell`}
                                            >
                                                {formatFullDate(item.createdAt)}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                        <div className="flex flex-col gap-3 md:hidden">
                            {items.map((item) => (
                                <ListCard
                                    key={item.storeId}
                                    href={`/admin/stores/${item.storeId}`}
                                >
                                    <span className="flex items-center justify-between gap-2">
                                        <strong className="text-body">
                                            {item.storeName}
                                        </strong>
                                        <span className="shrink-0 text-label">
                                            <StoreOpenStatus open={item.open} />
                                        </span>
                                    </span>
                                    <span className="text-label text-text-secondary">
                                        {categoryLabel(
                                            codes,
                                            item.categoryCodes,
                                        )}
                                    </span>
                                    <span className="text-caption text-text-tertiary">
                                        {item.ownerName} · 메뉴 {item.menuCount}
                                        개 ·{" "}
                                        <span className="whitespace-nowrap">
                                            등록{" "}
                                            {formatFullDate(item.createdAt)}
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
                        가게 정보는 사장님이 직접 고쳐요. 운영자는 조회만 할 수
                        있어요.
                    </p>
                </div>
            </PageBody>
        </>
    );
}
