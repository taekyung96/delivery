import type { Step } from "@/components/common/StatusSteps";
import { formatHourMinute } from "@/lib/utils/formatDateTime";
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
