import type { CustomerOrder } from "@/types/order";

/** 주문 상태 화면의 큰 제목과 설명. */
export function headingOf(order: CustomerOrder): [string, string] {
    switch (order.status) {
        case "PAYMENT_PENDING":
            return ["결제를 확인하고 있어요", "잠시만 기다려 주세요"];
        case "PAID":
            return ["주문을 확인하고 있어요", "가게가 수락하면 알려드릴게요"];
        case "COOKING":
            return ["음식을 만들고 있어요", "조리가 끝나면 바로 알려드릴게요"];
        case "COMPLETED":
            return ["조리가 끝났어요", "맛있게 드세요"];
        case "FAILED":
            return ["결제가 완료되지 않았어요", "다시 주문해 주세요"];
        case "CANCELED":
            return ["주문이 취소됐어요", canceledText(order)];
    }
}

/** 누가 취소했는지와 환불 안내. */
function canceledText({ canceledBy, refundStatus }: CustomerOrder): string {
    const cause =
        canceledBy === "OWNER"
            ? "가게 사정으로 주문을 받지 못했어요."
            : canceledBy === "CUSTOMER"
              ? "주문을 취소했어요."
              : "취소된 주문이에요.";
    if (!refundStatus) {
        return cause;
    }
    return `${cause} 결제한 금액은 전액 ${refundStatus === "DONE" ? "환불됐어요" : "환불돼요"}.`;
}
