"use client";

import { useAdminMenuName } from "@/components/layout/AdminMenuContext";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState } from "react";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { ListToolbar } from "@/components/common/ListToolbar";
import { OrderBadges } from "@/components/common/OrderBadges";
import { Pagination } from "@/components/common/Pagination";
import { PeriodField } from "@/components/common/PeriodField";
import { SearchField } from "@/components/common/SearchField";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { ExcelPageHeader } from "@/components/layout/ExcelPageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminOrders, adminOrdersFilePath } from "@/lib/api/adminQuery";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { recentPeriod } from "@/lib/utils/seoulTime";
import type { OrderAdminFilter } from "@/types/adminQuery";
import type { DatePeriod } from "@/types/period";

const STATUS_FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "REFUND_FAILED", label: "환불 실패", countKey: "refundFailed" },
    { value: "PAID", label: "새 주문", countKey: "paid" },
    { value: "COOKING", label: "조리 중", countKey: "cooking" },
    { value: "COMPLETED", label: "조리 완료", countKey: "completed" },
    { value: "CLOSED", label: "취소·실패", countKey: "closed" },
] as const;

/** 주소의 ?q=를 읽어 목록을 그린다. 검색어가 바뀌면 목록을 새로 만든다. */
export function OrdersRoute() {
    const q = useSearchParams().get("q") ?? "";
    return <OrdersPage key={q} initialQ={q} />;
}

/** 운영자 주문 목록. 상태·기간·검색으로 좁힌다. */
function OrdersPage({ initialQ }: { initialQ: string }) {
    const menuName = useAdminMenuName("ORDER");
    const [status, setStatus] = useState<OrderAdminFilter | null>(null);
    // 검색어를 받고 들어오면 전체 기간에서 찾는다
    const [period, setPeriod] = useState<DatePeriod | null>(() =>
        initialQ ? null : recentPeriod(1),
    );
    // 환불 실패는 기간과 상관없이 모두 보여 준다
    const refundFailedOnly = status === "REFUND_FAILED";
    const [q, setQ] = useState(initialQ);
    const [page, setPage] = useState(0);
    const conditions = { status: status ?? undefined, ...period, q };
    const { data, loading, error } = useLoad(
        JSON.stringify([status, period, q, page]),
        () => fetchAdminOrders({ ...conditions, page }),
        "주문을 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    return (
        <>
            <ExcelPageHeader
                title={menuName}
                filePath={
                    loading || error || items.length === 0
                        ? null
                        : adminOrdersFilePath(conditions)
                }
                fileName="주문 조회.xlsx"
            />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListToolbar
                        onReset={() => {
                            setStatus(null);
                            setPeriod(recentPeriod(1));
                            setQ("");
                            setPage(0);
                        }}
                        filters={
                            <FilterChips<OrderAdminFilter | null>
                                label="상태"
                                options={STATUS_FILTERS.map((filter) => ({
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
                        period={
                            <PeriodField
                                label="접수일"
                                value={refundFailedOnly ? null : period}
                                disabled={refundFailedOnly}
                                onChange={(next) => {
                                    setPeriod(next);
                                    setPage(0);
                                }}
                            />
                        }
                        search={
                            <SearchField
                                heading="찾기"
                                label="주문번호 또는 가게로 찾기"
                                placeholder="주문번호 또는 가게로 찾기"
                                defaultValue={q}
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
                        loadingLabel="주문을 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="조건에 맞는 주문이 없어요."
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead>
                                    <tr>
                                        <th className={TH_CLASS}>주문번호</th>
                                        <th className={TH_CLASS}>가게</th>
                                        {/* 1280px 미만에서는 표가 넘치지 않게 메뉴 열을 뺀다 */}
                                        <th
                                            className={`${TH_CLASS} hidden xl:table-cell`}
                                        >
                                            메뉴
                                        </th>
                                        <th
                                            className={`${TH_CLASS} text-right`}
                                        >
                                            금액
                                        </th>
                                        <th className={TH_CLASS}>상태</th>
                                        <th className={TH_CLASS}>접수</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr key={item.orderId}>
                                            <td
                                                className={`${TD_CLASS} font-bold`}
                                            >
                                                <Link
                                                    href={`/admin/orders/${item.orderId}`}
                                                    className="text-text-primary"
                                                >
                                                    {item.orderNo}
                                                </Link>
                                            </td>
                                            <td className={TD_CLASS}>
                                                {item.storeName}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} hidden xl:table-cell`}
                                            >
                                                {item.itemSummary}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-right tabular-nums`}
                                            >
                                                {formatPrice(item.totalAmount)}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <OrderBadges {...item} />
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary tabular-nums`}
                                            >
                                                {formatFullDateTime(
                                                    item.orderedAt,
                                                )}
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                        <div className="flex flex-col gap-3 md:hidden">
                            {items.map((item) => (
                                <ListCard
                                    key={item.orderId}
                                    href={`/admin/orders/${item.orderId}`}
                                >
                                    <span className="flex items-start justify-between gap-2">
                                        <strong className="text-body">
                                            {item.storeName}
                                        </strong>
                                        <OrderBadges {...item} />
                                    </span>
                                    <span className="text-label text-text-secondary">
                                        {item.itemSummary} ·{" "}
                                        {formatPrice(item.totalAmount)}
                                    </span>
                                    <span className="text-caption text-text-tertiary">
                                        {item.orderNo} ·{" "}
                                        <span className="whitespace-nowrap">
                                            {formatFullDateTime(item.orderedAt)}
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
                        {refundFailedOnly
                            ? "환불은 끝날 때까지 자동으로 다시 시도해요. 주문을 누르면 실패한 이유를 볼 수 있어요."
                            : "테스트 주문은 사장님이 연습으로 보낸 주문이라 결제가 없어요."}
                    </p>
                </div>
            </PageBody>
        </>
    );
}
