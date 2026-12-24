"use client";

import Link from "next/link";
import { buttonClass } from "@/components/common/Button";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadError } from "@/components/common/LoadError";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { OrderStatusBadge } from "@/components/common/OrderStatusBadge";
import { PictureFrame } from "@/components/common/PictureFrame";
import { CustomerTabs } from "@/components/layout/CustomerTabs";
import { useLoad } from "@/hooks/useLoad";
import { fetchMyOrders } from "@/lib/api/customerOrder";
import { fetchWritableOrders } from "@/lib/api/review";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";

const IN_PROGRESS = ["PAYMENT_PENDING", "PAID", "COOKING"];

/** 내 주문 목록. */
export function OrderHistoryView() {
    const { data, error, reload } = useLoad(
        "my-orders",
        fetchMyOrders,
        "주문 내역을 불러오지 못했어요",
    );
    // 불러오지 못하면 리뷰 버튼만 빠진다. 내 리뷰에서도 쓸 수 있다
    const { data: writable } = useLoad(
        "writable-orders",
        fetchWritableOrders,
        "리뷰를 쓸 수 있는 주문을 불러오지 못했어요",
    );

    return (
        <>
            <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
                <h1 className="px-6 pt-6 pb-4 text-title-2 font-bold">
                    주문 내역
                </h1>
                {error ? (
                    <LoadError onRetry={reload} />
                ) : !data ? (
                    <div className="px-6">
                        <ListSkeleton label="주문 내역을 불러오는 중이에요" />
                    </div>
                ) : data.length === 0 ? (
                    <EmptyState
                        plain
                        title="아직 주문이 없어요"
                        description="첫 주문을 해 보세요"
                        action={
                            <Link
                                href="/"
                                className={buttonClass("secondary", "medium")}
                            >
                                가게 보러 가기
                            </Link>
                        }
                    />
                ) : (
                    <ul className="flex flex-col gap-3 px-6 pb-6">
                        {data.map((order) => (
                            <li
                                key={order.orderNo}
                                className="flex flex-col gap-3 rounded-xl border border-border-default p-5"
                            >
                                <div className="flex items-center justify-between gap-2">
                                    <span className="text-caption text-text-tertiary">
                                        {formatFullDateTime(order.orderedAt)}
                                    </span>
                                    <OrderStatusBadge
                                        status={order.status}
                                        // 코드의 PAID 이름은 사장님 기준(새 주문)이다
                                        label={
                                            order.status === "PAID"
                                                ? "주문 확인 중"
                                                : order.statusLabel
                                        }
                                        refundPending={
                                            order.refundStatus === "PENDING"
                                        }
                                    />
                                </div>
                                <div className="flex items-center gap-3">
                                    <PictureFrame
                                        src={order.storeImageUrl}
                                        alt=""
                                        placeholderLabel=""
                                        shape="square"
                                        className="size-12 shrink-0"
                                    />
                                    <div className="flex min-w-0 flex-col">
                                        <span className="text-body font-bold">
                                            {order.storeName}
                                        </span>
                                        <span className="text-label text-text-secondary">
                                            {order.itemSummary} ·{" "}
                                            {formatPrice(order.totalAmount)}
                                        </span>
                                    </div>
                                </div>
                                <div className="flex gap-2">
                                    <Link
                                        href={`/orders/${order.orderNo}`}
                                        className={`flex-1 ${buttonClass("secondary", "medium")}`}
                                    >
                                        {order.refundStatus
                                            ? "환불 내역 보기"
                                            : IN_PROGRESS.includes(order.status)
                                              ? "주문 상태 보기"
                                              : "주문 상세"}
                                    </Link>
                                    {writable?.some(
                                        (item) =>
                                            item.orderNo === order.orderNo,
                                    ) && (
                                        <Link
                                            href={`/my/reviews/new/${order.orderNo}`}
                                            className={`flex-1 ${buttonClass("outline", "medium")}`}
                                        >
                                            리뷰 쓰기
                                        </Link>
                                    )}
                                </div>
                            </li>
                        ))}
                    </ul>
                )}
            </main>
            <CustomerTabs active="orders" />
        </>
    );
}
