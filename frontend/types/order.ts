import type { OrderListItem } from "@/types/adminQuery";
import type { StoreDetail } from "@/types/store";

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
    /** 손님이 탈퇴하면 지워져 null이다. */
    address: string | null;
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
    /** 손님이 탈퇴하면 지워져 null이다. */
    phone: string | null;
    cancelReasonLabel: string | null;
    canceledBy: CanceledBy | null;
}

/** 주문 접수 보드. backend OrderBoardResponseVo와 짝을 이룬다. */
export interface OrderBoard {
    newOrders: OrderSummary[];
    cookingOrders: OrderSummary[];
    doneOrders: OrderSummary[];
    defaultCookMinutes: number;
    hasAnyOrder: boolean;
}

/** 장바구니 1줄. 이름과 금액은 담지 않는다. backend OrderCartItemRequestVo와 짝을 이룬다. */
export interface CartItem {
    menuId: number;
    menuOptionIds: number[];
    quantity: number;
}

/** 장바구니. 한 번에 한 가게만 담는다. */
export interface Cart {
    storeId: number;
    items: CartItem[];
}

/** 금액 미리보기의 1줄. 주문할 수 있으면 unavailableReason이 null이다. */
export interface OrderQuoteItem {
    menuId: number;
    menuName: string | null;
    imageUrl: string | null;
    options: OrderItemOption[];
    quantity: number;
    lineAmount: number;
    unavailableReason: string | null;
}

/** backend OrderQuoteResponseVo와 짝을 이룬다. items는 요청한 줄과 같은 순서다. */
export interface OrderQuote {
    store: StoreDetail;
    items: OrderQuoteItem[];
    menuAmount: number;
    deliveryFee: number;
    totalAmount: number;
    shortageAmount: number;
    orderable: boolean;
}

/** 배달 정보 입력값. */
export interface DeliveryInfo {
    deliveryAddress: string;
    deliveryAddressDetail: string;
    receiverPhone: string;
    requestMemo: string;
}

/** backend OrderCreateRequestVo와 짝을 이룬다. */
export interface OrderCreateRequest extends Cart, DeliveryInfo {
    expectedTotalAmount: number;
}

/** backend OrderCreateResponseVo와 짝을 이룬다. */
export interface OrderCreated {
    orderNo: string;
    orderName: string;
    totalAmount: number;
}

/** backend CanceledBy와 짝을 이룬다. */
export type CanceledBy = "OWNER" | "CUSTOMER" | "SYSTEM";

/** 환불 상태. 환불이 없으면 null로 온다. */
export type RefundStatus = "PENDING" | "DONE";

/** 손님 주문 목록의 1건. backend OrderCustomerListItemResponseVo와 짝을 이룬다. */
export interface CustomerOrderListItem extends OrderListItem {
    refundStatus: RefundStatus | null;
    storeImageUrl: string | null;
}

/** 주문 취소 요청. backend OrderCancelRequestVo와 짝을 이룬다. */
export interface OrderCancelRequest {
    reasonCode: string;
    memo: string | null;
}

/** 손님 주문 상세. 주소와 연락처는 가려서 온다. backend OrderCustomerDetailResponseVo와 짝을 이룬다. */
export interface CustomerOrder {
    orderNo: string;
    storeId: number;
    storeName: string;
    status: OrderStatus;
    statusLabel: string;
    canceledBy: CanceledBy | null;
    cancelReasonLabel: string | null;
    items: OrderItem[];
    menuAmount: number;
    deliveryFee: number;
    totalAmount: number;
    address: string;
    phone: string;
    requestMemo: string | null;
    expectedCookMinutes: number | null;
    createdAt: string;
    paidAt: string | null;
    acceptedAt: string | null;
    finishedAt: string | null;
    refundStatus: RefundStatus | null;
    refundedAt: string | null;
    paymentMethod: string | null;
}
