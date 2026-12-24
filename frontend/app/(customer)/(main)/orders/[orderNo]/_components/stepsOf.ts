import type { Step } from "@/components/common/StatusSteps";
import {
    formatFullDate,
    formatFullDateTime,
    formatHourMinute,
} from "@/lib/utils/formatDateTime";
import type { CustomerOrder } from "@/types/order";

/** 주문 일시들로 진행 단계를 만든다. 결제되지 않은 주문은 빈 배열. */
export function stepsOf(order: CustomerOrder): Step[] {
    if (!order.paidAt) {
        return [];
    }
    const at = (time: string | null) =>
        time ? formatHourMinute(time) : undefined;
    const paid: Step = {
        label: "결제 완료",
        state: "done",
        note: at(order.paidAt),
    };
    const accepted: Step = {
        label: "주문 수락",
        state: order.acceptedAt ? "done" : "todo",
        note: at(order.acceptedAt),
    };
    if (order.status === "CANCELED") {
        return [
            paid,
            ...(order.acceptedAt ? [accepted] : []),
            {
                label: order.canceledBy === "OWNER" ? "가게 거절" : "주문 취소",
                state: "stopped",
                note: at(order.finishedAt),
            },
            ...refundStepsOf(order),
        ];
    }
    const completed = order.status === "COMPLETED";
    const cooking = order.status === "COOKING";
    return [
        paid,
        accepted,
        {
            label: "조리 중",
            state: completed ? "done" : cooking ? "current" : "todo",
            note: cooking ? "진행 중" : undefined,
        },
        {
            label: "조리 완료",
            state: completed ? "done" : "todo",
            note: completed ? at(order.finishedAt) : undefined,
        },
    ];
}

/** 환불 요청 → 환불 완료. 환불이 없는 주문은 빈 배열. */
function refundStepsOf(order: CustomerOrder): Step[] {
    const { refundStatus, refundedAt, finishedAt } = order;
    if (!refundStatus || !finishedAt) {
        return [];
    }
    // 취소한 날이 아닌 날에 환불이 끝났으면 날짜까지 보여준다
    const refunded =
        refundedAt &&
        (formatFullDate(refundedAt) === formatFullDate(finishedAt)
            ? formatHourMinute(refundedAt)
            : formatFullDateTime(refundedAt));
    return [
        {
            label: "환불 요청",
            state: "done",
            note: formatHourMinute(finishedAt),
        },
        {
            label: "환불 완료",
            state: refundStatus === "DONE" ? "done" : "current",
            note: refundStatus === "DONE" ? (refunded ?? undefined) : "처리 중",
        },
    ];
}
