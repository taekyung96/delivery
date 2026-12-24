"use client";

import Link from "next/link";
import { useMemo, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { DetailState } from "@/components/common/DetailState";
import { InfoList } from "@/components/common/InfoList";
import { NoticeBox } from "@/components/common/NoticeBox";
import { OrderBadges } from "@/components/common/OrderBadges";
import { SectionCard } from "@/components/common/SectionCard";
import { useToast } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { OrderItemOptions } from "@/components/common/OrderItemOptions";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { fetchAdminOrder, retryRefund } from "@/lib/api/adminQuery";
import { messageOf } from "@/lib/api/client";
import { ERASED_BY_WITHDRAWAL } from "@/lib/constants/withdrawal";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderProgress } from "@/types/adminQuery";

/** 진행 기록 단계별 점 색. */
const DOT_CLASS: Record<OrderProgress["type"], string> = {
    RECEIVED: "bg-text-tertiary",
    ACCEPTED: "bg-primary",
    COMPLETED: "bg-success",
    CANCELED: "bg-danger-text",
};

const LINE_CLASS = "flex justify-between gap-4 text-body-sm";

/** 운영자 주문 상세. "/admin/orders/{orderId}" 경로. 실패한 환불을 다시 시도할 수 있다. */
export function OrderAdminDetailView({ orderId }: { orderId: number }) {
    const {
        data: order,
        error,
        reload,
    } = useLoad(
        String(orderId),
        () => fetchAdminOrder(orderId),
        "주문을 불러오지 못했어요",
    );

    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();

    async function handleRetryRefund() {
        try {
            const result = await run(() => retryRefund(orderId));
            if (!result) return;
            showToast(
                result.refunded
                    ? { variant: "success", message: "환불했어요" }
                    : { variant: "error", message: "아직 환불하지 못했어요" },
            );
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "환불을 요청하지 못했어요"),
            });
        }
        reload();
    }

    const refundFailure = order?.refundFailure;
    const refundFailed = Boolean(refundFailure);
    const orderNo = order?.orderNo;
    const status = order?.status;
    const statusLabel = order?.statusLabel;
    const testOrder = order?.testOrder ?? false;
    const title = useMemo(
        () =>
            orderNo && status && statusLabel ? (
                <>
                    {orderNo}
                    <OrderBadges
                        status={status}
                        statusLabel={statusLabel}
                        testOrder={testOrder}
                        refundFailed={refundFailed}
                    />
                </>
            ) : undefined,
        [orderNo, status, statusLabel, testOrder, refundFailed],
    );
    useMobileTopBar({ backHref: "/admin/orders", title });

    return (
        <>
            <PageHeader
                title={title}
                back={{
                    href: "/admin/orders",
                    label: "주문 조회로 돌아가기",
                }}
            />
            {!order ? (
                <DetailState
                    error={error}
                    errorTitle="주문을 불러오지 못했어요"
                    onRetry={reload}
                />
            ) : (
                <PageBody>
                    {/* 모바일은 한 줄로 진행 기록 → 주문 내용 → 주문 정보 → 결제, PC는 두 칸이다. 환불에 실패했으면 모바일에서 결제를 맨 위에 둔다 */}
                    <div className="flex flex-col gap-3 lg:grid lg:grid-cols-2 lg:items-start lg:gap-4">
                        <div className="contents lg:flex lg:flex-col lg:gap-4">
                            <SectionCard title="주문 내용" className="order-2">
                                {order.items.map((item, index) => (
                                    <div
                                        key={index}
                                        className="flex flex-col gap-1"
                                    >
                                        <p className={LINE_CLASS}>
                                            <span>
                                                {item.menuName}{" "}
                                                <span className="text-text-tertiary">
                                                    {item.quantity}개
                                                </span>
                                            </span>
                                            <span className="tabular-nums">
                                                {formatPrice(item.lineAmount)}
                                            </span>
                                        </p>
                                        <OrderItemOptions
                                            options={item.options}
                                        />
                                    </div>
                                ))}
                                <div className="h-px bg-border-default" />
                                <p className={LINE_CLASS}>
                                    <span>배달팁</span>
                                    <span className="tabular-nums">
                                        {formatPrice(order.deliveryFee)}
                                    </span>
                                </p>
                                <p className={`${LINE_CLASS} font-bold`}>
                                    <span>합계</span>
                                    <span className="tabular-nums">
                                        {formatPrice(order.totalAmount)}
                                    </span>
                                </p>
                            </SectionCard>
                            <SectionCard
                                title="결제"
                                className={
                                    refundFailure
                                        ? "order-first lg:order-4"
                                        : "order-4"
                                }
                            >
                                <InfoList
                                    rows={[
                                        [
                                            "결제 금액",
                                            formatPrice(order.totalAmount),
                                        ],
                                        [
                                            "결제 상태",
                                            order.testOrder
                                                ? "테스트 주문이라 결제가 없어요"
                                                : (order.paymentStatusLabel ??
                                                  "결제 기록이 없어요"),
                                        ],
                                        ...(order.paymentMethod
                                            ? [
                                                  [
                                                      "결제 수단",
                                                      order.paymentMethod,
                                                  ] as [string, string],
                                              ]
                                            : []),
                                        ...(order.refundedAt
                                            ? [
                                                  [
                                                      "환불 일시",
                                                      formatFullDateTime(
                                                          order.refundedAt,
                                                      ),
                                                  ] as [string, string],
                                              ]
                                            : []),
                                        ...(refundFailure
                                            ? ([
                                                  [
                                                      "마지막 시도",
                                                      formatFullDateTime(
                                                          refundFailure.attemptedAt,
                                                      ),
                                                  ],
                                                  [
                                                      "다음 시도",
                                                      formatFullDateTime(
                                                          refundFailure.nextAttemptAt,
                                                      ),
                                                  ],
                                                  [
                                                      "실패 이유",
                                                      <span key="reason">
                                                          {refundFailure.reason}{" "}
                                                          <span className="text-caption text-text-tertiary">
                                                              (
                                                              {
                                                                  refundFailure.code
                                                              }
                                                              )
                                                          </span>
                                                      </span>,
                                                  ],
                                              ] as [string, ReactNode][])
                                            : []),
                                    ]}
                                />
                                {refundFailure && (
                                    <NoticeBox
                                        variant="warn"
                                        title="아직 환불되지 않았어요"
                                        description="자동으로 다시 시도하고 있어요."
                                        stackAction
                                        action={
                                            <Button
                                                variant="warning"
                                                size="medium"
                                                loading={pending}
                                                onClick={handleRetryRefund}
                                            >
                                                환불 다시 시도
                                            </Button>
                                        }
                                    />
                                )}
                            </SectionCard>
                        </div>
                        <div className="contents lg:flex lg:flex-col lg:gap-4">
                            <SectionCard title="진행 기록" className="order-1">
                                {order.progress.length === 0 ? (
                                    <p className="text-body-sm text-text-secondary">
                                        아직 진행 기록이 없어요.
                                    </p>
                                ) : (
                                    <ol className="flex flex-col gap-3">
                                        {order.progress.map((step) => (
                                            <li
                                                key={step.type}
                                                className="flex gap-3 text-body-sm"
                                            >
                                                <span
                                                    aria-hidden="true"
                                                    className={`mt-1.5 size-2.5 shrink-0 rounded-full ${DOT_CLASS[step.type]}`}
                                                />
                                                <span className="flex min-w-0 flex-1 flex-col">
                                                    <strong>
                                                        {step.title}
                                                    </strong>
                                                    {step.detail && (
                                                        <span className="text-text-secondary">
                                                            {step.detail}
                                                        </span>
                                                    )}
                                                </span>
                                                <span className="shrink-0 text-label text-text-tertiary tabular-nums">
                                                    {formatFullDateTime(
                                                        step.at,
                                                    )}
                                                </span>
                                            </li>
                                        ))}
                                    </ol>
                                )}
                            </SectionCard>
                            <SectionCard title="주문 정보" className="order-3">
                                <InfoList
                                    rows={[
                                        [
                                            "가게",
                                            <Link
                                                key="store"
                                                href={`/admin/stores/${order.storeId}`}
                                                className="font-bold text-primary underline"
                                            >
                                                {order.storeName}
                                            </Link>,
                                        ],
                                        ["손님", order.customerName ?? "—"],
                                        [
                                            "연락처",
                                            order.phone ?? ERASED_BY_WITHDRAWAL,
                                        ],
                                        [
                                            "배송지",
                                            order.address ??
                                                ERASED_BY_WITHDRAWAL,
                                        ],
                                        [
                                            "요청사항",
                                            order.requestMemo || "없음",
                                        ],
                                    ]}
                                />
                                <p className="text-caption text-text-tertiary">
                                    손님 정보는 운영자에게도 가려서 보여 줘요.
                                </p>
                            </SectionCard>
                        </div>
                    </div>
                </PageBody>
            )}
        </>
    );
}
