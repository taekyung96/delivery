/** backend OrderStatus와 짝을 이룬다. */
export type OrderStatus =
    | "PAYMENT_PENDING"
    | "PAID"
    | "COOKING"
    | "COMPLETED"
    | "FAILED"
    | "CANCELED";

/** 주문 카드 1건. backend OrderSummaryResponseVo와 짝을 이룬다. */
export interface OrderSummary {
    orderId: number;
    orderNo: string;
    status: OrderStatus;
    statusLabel: string;
    itemSummary: string;
    totalAmount: number;
    address: string;
    requestMemo: string | null;
    paidAt: string;
    acceptedAt: string | null;
    finishedAt: string | null;
    expectedCookMinutes: number | null;
}

/** 주문 메뉴 1줄. */
export interface OrderItem {
    menuName: string;
    quantity: number;
    lineAmount: number;
    options: OrderItemOption[];
}

/** 주문 시점의 옵션. extraAmount는 메뉴 1개 기준이다. */
export interface OrderItemOption {
    optionGroupName: string;
    optionName: string;
    extraAmount: number;
}

/** 주문 상세. backend OrderDetailResponseVo와 짝을 이룬다. */
export interface OrderDetail extends OrderSummary {
    items: OrderItem[];
    menuAmount: number;
    deliveryFee: number;
    phone: string;
    cancelReasonLabel: string | null;
}

/** 주문 접수 보드. backend OrderBoardResponseVo와 짝을 이룬다. */
export interface OrderBoard {
    newOrders: OrderSummary[];
    cookingOrders: OrderSummary[];
    doneOrders: OrderSummary[];
    defaultCookMinutes: number;
    hasAnyOrder: boolean;
}
