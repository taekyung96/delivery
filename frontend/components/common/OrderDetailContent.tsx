import type { ReactNode } from "react";
import { OrderItemOptions } from "@/components/common/OrderItemOptions";
import { ERASED_BY_WITHDRAWAL } from "@/lib/constants/withdrawal";
import {
    formatFullDate,
    formatFullDateTime,
    formatHourMinute,
    minutesBetween,
} from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderDetail } from "@/types/order";

/** 접수부터 지금(또는 끝)까지의 시각 줄. */
function timeline(order: OrderDetail, now: number): string {
    // 오늘 주문은 시각만, 지난 날의 주문은 연도까지 보여준다
    const format =
        formatFullDate(order.paidAt) ===
        formatFullDate(new Date(now).toISOString())
            ? formatHourMinute
            : formatFullDateTime;
    const parts = [`${format(order.paidAt)} 접수`];
    if (order.acceptedAt) {
        parts.push(`${format(order.acceptedAt)} 수락`);
    }
    if (order.status === "PAID") {
        const waited = minutesBetween(order.paidAt, now);
        parts.push(waited < 1 ? "방금 전" : `${waited}분 전`);
    }
    if (order.status === "COOKING" && order.acceptedAt) {
        parts.push(`조리 ${minutesBetween(order.acceptedAt, now)}분째`);
    }
    if (order.finishedAt) {
        const finished = `${format(order.finishedAt)} ${order.statusLabel}`;
        parts.push(
            order.status === "COMPLETED" && order.acceptedAt
                ? `${finished} (조리 ${minutesBetween(order.acceptedAt, new Date(order.finishedAt).getTime())}분)`
                : finished,
        );
    }
    return parts.join(" · ");
}

function Row({
    label,
    value,
    strong,
}: {
    label: string;
    value: ReactNode;
    strong?: boolean;
}) {
    return (
        <div
            className={`flex justify-between gap-4 text-body-sm ${strong ? "font-bold" : ""}`}
        >
            <span
                className={`shrink-0 ${strong ? "text-text-primary" : "text-text-secondary"}`}
            >
                {label}
            </span>
            <span className="min-w-0 text-right tabular-nums">{value}</span>
        </div>
    );
}

interface OrderDetailContentProps {
    order: OrderDetail;
    now: number;
    /** 모바일 전체 화면에서는 구역을 테두리 카드로 감싼다. */
    card?: boolean;
}

/** 주문 상세 본문. 옆 패널과 모바일 상세 화면이 함께 쓴다. */
export function OrderDetailContent({
    order,
    now,
    card = false,
}: OrderDetailContentProps) {
    const sectionClass = `flex flex-col gap-2 ${card ? "rounded-xl border border-border-default p-4" : ""}`;
    const inProgress = order.status === "PAID" || order.status === "COOKING";
    return (
        <div className={`flex flex-col ${card ? "gap-3" : "gap-5"}`}>
            <p className="flex flex-col text-caption tabular-nums text-text-tertiary">
                <span
                    className={
                        card
                            ? "text-body-sm font-bold text-text-primary"
                            : undefined
                    }
                >
                    {order.orderNo}
                </span>
                <span>{timeline(order, now)}</span>
            </p>
            {order.cancelReasonLabel && (
                <div className="flex justify-between gap-4 rounded-md bg-danger-surface px-4 py-3 text-body-sm text-danger-strong-text">
                    <span>
                        {order.canceledBy === "CUSTOMER"
                            ? "취소 사유"
                            : "거절 사유"}
                    </span>
                    <strong>{order.cancelReasonLabel}</strong>
                </div>
            )}
            <section className={sectionClass}>
                <h3 className="text-body font-bold">주문 메뉴</h3>
                {order.items.map((item, index) => (
                    <div
                        key={index}
                        className="flex flex-col gap-1 border-b border-bg-muted py-2"
                    >
                        <p className="flex justify-between gap-4 text-body-sm">
                            <strong className="min-w-0">
                                {item.menuName}{" "}
                                <span className="text-primary">
                                    {item.quantity}개
                                </span>
                            </strong>
                            <span className="shrink-0 tabular-nums">
                                {formatPrice(item.lineAmount)}
                            </span>
                        </p>
                        <OrderItemOptions options={item.options} />
                    </div>
                ))}
                <Row label="메뉴 합계" value={formatPrice(order.menuAmount)} />
                <Row label="배달팁" value={formatPrice(order.deliveryFee)} />
                <Row
                    label="결제 금액"
                    value={formatPrice(order.totalAmount)}
                    strong
                />
            </section>
            <section className={sectionClass}>
                <h3 className="text-body font-bold">배달 정보</h3>
                <Row
                    label="주소"
                    value={order.address ?? ERASED_BY_WITHDRAWAL}
                />
                <Row
                    label="연락처"
                    value={order.phone ?? ERASED_BY_WITHDRAWAL}
                />
                <Row label="요청사항" value={order.requestMemo || "없음"} />
                <p className="text-caption text-text-tertiary">
                    {inProgress
                        ? "주소는 조리 완료 전까지만 보여요. 연락처는 가려서 보여요."
                        : "끝난 주문은 주소와 연락처를 가려서 보여요."}
                </p>
            </section>
        </div>
    );
}
