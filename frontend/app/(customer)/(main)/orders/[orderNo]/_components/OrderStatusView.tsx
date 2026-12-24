"use client";

import Link from "next/link";
import { useEffect } from "react";
import { buttonClass } from "@/components/common/Button";
import { InfoCard, InfoRow } from "@/components/common/InfoCard";
import { LoadError } from "@/components/common/LoadError";
import { OrderLines } from "@/components/common/OrderLines";
import { PageLoading } from "@/components/common/PageLoading";
import { StatusSteps } from "@/components/common/StatusSteps";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchMyOrder } from "@/lib/api/customerOrder";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { headingOf } from "./orderText";
import { stepsOf } from "./stepsOf";

const POLL_MS = 15_000;
const IN_PROGRESS = ["PAYMENT_PENDING", "PAID", "COOKING"];

/** 주문 진행 상태와 주문 내역. 진행 중일 때만 주기적으로 다시 읽는다. */
export function OrderStatusView({ orderNo }: { orderNo: string }) {
    const {
        data: order,
        error,
        reload,
    } = useLoad(
        `my-order:${orderNo}`,
        () => fetchMyOrder(orderNo),
        "주문을 불러오지 못했어요",
    );
    const inProgress = !!order && IN_PROGRESS.includes(order.status);

    useEffect(() => {
        if (!inProgress) {
            return;
        }
        // 화면이 가려져 있으면 쉬고, 다시 보이면 바로 읽는다
        function refresh() {
            if (!document.hidden) {
                reload();
            }
        }
        const timer = setInterval(refresh, POLL_MS);
        document.addEventListener("visibilitychange", refresh);
        return () => {
            clearInterval(timer);
            document.removeEventListener("visibilitychange", refresh);
        };
        // reload는 매 렌더 새로 만들어지지만 하는 일이 같다
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [inProgress]);

    const steps = order ? stepsOf(order) : [];
    const [title, description] = order ? headingOf(order) : ["", ""];

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title="주문 상태" backHref="/orders" />
            {!order ? (
                error ? (
                    <LoadError onRetry={reload} />
                ) : (
                    <PageLoading message="불러오는 중이에요" />
                )
            ) : (
                <div className="flex flex-1 flex-col gap-3 px-6 pt-4 pb-6">
                    <div className="flex flex-col gap-2 pb-3">
                        <span className="text-label text-text-secondary">
                            {order.storeName}
                        </span>
                        <h2 role="status" className="text-title-1 font-bold">
                            {title}
                        </h2>
                        <p className="text-body text-text-secondary">
                            {description}
                        </p>
                    </div>
                    {order.cancelReasonLabel && (
                        <div className="flex flex-col gap-1 rounded-xl bg-warning-surface px-5 py-4">
                            <span className="text-caption font-medium text-warning-text">
                                {order.canceledBy === "OWNER"
                                    ? "가게가 남긴 사유"
                                    : "취소 사유"}
                            </span>
                            <span className="text-body-sm font-medium text-warning-strong-text">
                                {order.cancelReasonLabel}
                            </span>
                        </div>
                    )}
                    {steps.length > 0 && <StatusSteps steps={steps} />}
                    <InfoCard variant="outline">
                        <h3 className="text-body font-bold">주문 내역</h3>
                        <OrderLines items={order.items} />
                        <InfoRow
                            label="배달팁"
                            value={formatPrice(order.deliveryFee)}
                        />
                        <InfoRow
                            total
                            label="결제 금액"
                            value={formatPrice(order.totalAmount)}
                        />
                    </InfoCard>
                    <InfoCard variant="outline">
                        <InfoRow
                            label="주문 일시"
                            value={formatFullDateTime(
                                order.paidAt ?? order.createdAt,
                            )}
                        />
                        <InfoRow label="배송지" value={order.address} />
                        <InfoRow label="연락처" value={order.phone} />
                        {order.requestMemo && (
                            <InfoRow
                                label="요청사항"
                                value={order.requestMemo}
                            />
                        )}
                    </InfoCard>
                    <div className="mt-auto pt-3">
                        {order.status === "COOKING" && (
                            <p className="text-center text-caption text-text-tertiary">
                                조리가 시작되어 주문을 취소할 수 없어요
                            </p>
                        )}
                        {order.status === "CANCELED" && (
                            <Link
                                href="/"
                                className={`${buttonClass()} w-full`}
                            >
                                다른 가게 둘러보기
                            </Link>
                        )}
                    </div>
                </div>
            )}
        </main>
    );
}
