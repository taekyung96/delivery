"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { ListState } from "@/components/common/ListState";
import { ListToolbar } from "@/components/common/ListToolbar";
import { OrderDetailPanel } from "@/components/common/OrderDetailPanel";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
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
import { useNow } from "@/hooks/useNow";
import { useOrderDetail } from "@/hooks/useOrderDetail";
import { fetchOrderHistory, orderHistoryFilePath } from "@/lib/api/order";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { recentPeriod } from "@/lib/utils/seoulTime";
import type { OrderHistoryFilter } from "@/types/adminQuery";
import type { DatePeriod } from "@/types/period";

const STATUS_FILTERS = [
    { value: null, label: "전체", countKey: "all" },
    { value: "COMPLETED", label: "조리 완료", countKey: "completed" },
    { value: "CLOSED", label: "거절·취소", countKey: "closed" },
] as const;

const DESKTOP_QUERY = "(min-width: 768px)";

/** 모바일 상세. ?from=history는 뒤로 가기가 이 화면으로 오게 한다. */
const mobileDetailPath = (orderId: number) =>
    `/owner/orders/${orderId}?from=history`;

/** 사장님의 끝난 주문 목록. 태블릿·PC의 상세는 "?orderId=" 옆 패널이다. */
export function OrderHistoryPage() {
    const router = useRouter();
    const orderIdParam = useSearchParams().get("orderId");
    const orderId = orderIdParam === null ? null : Number(orderIdParam);
    const now = useNow();
    const detail = useOrderDetail(orderId, null);

    const [status, setStatus] = useState<OrderHistoryFilter | null>(null);
    const [period, setPeriod] = useState<DatePeriod | null>(() =>
        recentPeriod(7),
    );
    const [q, setQ] = useState("");
    const [page, setPage] = useState(0);
    const conditions = { status: status ?? undefined, ...period, q };
    const { data, loading, error } = useLoad(
        JSON.stringify([status, period, q, page]),
        () => fetchOrderHistory({ ...conditions, page }),
        "지난 주문을 불러오지 못했어요",
    );
    const items = data?.items ?? [];

    const openDetail = (id: number) => {
        if (window.matchMedia(DESKTOP_QUERY).matches) {
            router.replace(`/owner/orders?orderId=${id}`, { scroll: false });
        } else {
            router.push(mobileDetailPath(id));
        }
    };
    const closeDetail = () =>
        router.replace("/owner/orders", { scroll: false });

    // 옆 패널 주소를 모바일 폭에서 열면 상세 화면으로 보낸다
    useEffect(() => {
        if (orderId !== null && !window.matchMedia(DESKTOP_QUERY).matches) {
            router.replace(mobileDetailPath(orderId));
        }
    }, [orderId, router]);

    return (
        <>
            <ExcelPageHeader
                title="지난 주문"
                filePath={
                    loading || error || items.length === 0
                        ? null
                        : orderHistoryFilePath(conditions)
                }
                fileName="지난 주문.xlsx"
            />
            <PageBody>
                <div className="flex flex-col gap-4">
                    <ListToolbar
                        onReset={() => {
                            setStatus(null);
                            setPeriod(recentPeriod(7));
                            setQ("");
                            setPage(0);
                        }}
                        filters={
                            <FilterChips<OrderHistoryFilter | null>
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
                                label="주문번호로 찾기"
                                placeholder="주문번호로 찾기"
                                onSearch={(keyword) => {
                                    setQ(keyword);
                                    setPage(0);
                                }}
                            />
                        }
                    />
                    {data && !loading && !error && (
                        <p className="text-body-sm text-text-secondary">
                            조리 완료{" "}
                            <strong className="text-text-primary">
                                {data.sales.count}건
                            </strong>{" "}
                            · 합계{" "}
                            <strong className="text-text-primary">
                                {formatPrice(data.sales.amount)}
                            </strong>{" "}
                            <span className="text-caption text-text-tertiary">
                                (거절·테스트 주문 제외)
                            </span>
                        </p>
                    )}
                    <ListState
                        error={error}
                        loading={loading}
                        loadingLabel="지난 주문을 불러오는 중이에요"
                        empty={!error && items.length === 0}
                        emptyText="조건에 맞는 지난 주문이 없어요."
                    >
                        <div className={TABLE_WRAP_CLASS}>
                            <table className="w-full border-collapse">
                                <thead>
                                    <tr>
                                        <th className={TH_CLASS}>접수</th>
                                        <th className={TH_CLASS}>주문번호</th>
                                        <th className={TH_CLASS}>메뉴</th>
                                        <th
                                            className={`${TH_CLASS} text-right`}
                                        >
                                            금액
                                        </th>
                                        <th className={TH_CLASS}>상태</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {items.map((item) => (
                                        <tr
                                            key={item.orderId}
                                            onClick={() =>
                                                openDetail(item.orderId)
                                            }
                                            className="cursor-pointer hover:bg-bg-subtle"
                                        >
                                            <td
                                                className={`${TD_CLASS} tabular-nums`}
                                            >
                                                {/* 키보드로도 열 수 있게 버튼을 둔다. 클릭은 줄의 onClick이 받는다 */}
                                                <button
                                                    type="button"
                                                    className="min-h-11 cursor-pointer"
                                                >
                                                    {formatFullDateTime(
                                                        item.orderedAt,
                                                    )}
                                                </button>
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-text-secondary`}
                                            >
                                                {item.orderNo}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} max-w-48 truncate`}
                                            >
                                                {item.itemSummary}
                                            </td>
                                            <td
                                                className={`${TD_CLASS} text-right tabular-nums`}
                                            >
                                                {formatPrice(item.totalAmount)}
                                            </td>
                                            <td className={TD_CLASS}>
                                                <OrderStatusBadge
                                                    status={item.status}
                                                    label={item.statusLabel}
                                                />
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
                                    onClick={() => openDetail(item.orderId)}
                                >
                                    <span className="flex items-start justify-between gap-2">
                                        <strong className="text-body">
                                            {item.itemSummary}
                                        </strong>
                                        <OrderStatusBadge
                                            status={item.status}
                                            label={item.statusLabel}
                                        />
                                    </span>
                                    <span className="text-label text-text-secondary">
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
                        주문을 누르면 상세가 열려요. 끝난 주문의 배송지와
                        연락처는 가려져요.
                    </p>
                </div>
            </PageBody>
            {orderId !== null && (
                <OrderDetailPanel
                    order={detail.order}
                    error={detail.error}
                    now={now}
                    onClose={closeDetail}
                />
            )}
        </>
    );
}
