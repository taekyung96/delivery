import type { MenuItem } from "@/types/menu";
import type { OrderItem, OrderStatus } from "@/types/order";

/** 목록 한 페이지. backend PageResponseVo와 짝을 이룬다. */
export interface PageResult<T, C> {
    items: T[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: C;
}

export type LoginType = "EMAIL" | "KAKAO" | "NAVER" | "GOOGLE";
export type UserRole = "CUSTOMER" | "OWNER" | "ADMIN";
export type LoginResult = "SUCCESS" | "FAIL";

/** 로그인 이력 1건. 가입하지 않은 이메일이면 이름·이메일·역할이 null이다. */
export interface LoginHistoryItem {
    historyId: number;
    loginAt: string;
    userName: string | null;
    maskedEmail: string | null;
    userRole: UserRole | null;
    loginType: LoginType;
    success: boolean;
    failureReason: string | null;
    maskedIp: string;
}

export interface LoginHistoryCounts {
    all: number;
    success: number;
    fail: number;
}

/** 운영자 주문 목록·사장님 지난 주문의 1건. */
export interface OrderListItem {
    orderId: number;
    orderNo: string;
    storeName: string;
    itemSummary: string;
    totalAmount: number;
    status: OrderStatus;
    statusLabel: string;
    testOrder: boolean;
    orderedAt: string;
}

export type OrderAdminFilter = "PAID" | "COOKING" | "COMPLETED" | "CLOSED";

export interface OrderAdminCounts {
    all: number;
    paid: number;
    cooking: number;
    completed: number;
    closed: number;
}

export type OrderHistoryFilter = "COMPLETED" | "CLOSED";

/** 지난 주문 목록. sales는 기간 안의 조리 완료(테스트 주문 제외) 합계다. */
export interface OrderHistoryResult extends PageResult<
    OrderListItem,
    { all: number; completed: number; closed: number }
> {
    sales: { count: number; amount: number };
}

export interface OrderProgress {
    type: "RECEIVED" | "ACCEPTED" | "COMPLETED" | "CANCELED";
    title: string;
    detail: string | null;
    at: string;
}

/** 운영자 주문 상세. 연락처·주소는 가려서 받는다. */
export interface OrderAdminDetail {
    orderId: number;
    orderNo: string;
    status: OrderStatus;
    statusLabel: string;
    testOrder: boolean;
    storeId: number;
    storeName: string;
    customerName: string | null;
    phone: string;
    address: string;
    requestMemo: string | null;
    items: OrderItem[];
    deliveryFee: number;
    totalAmount: number;
    progress: OrderProgress[];
}

export type StoreAdminFilter = "OPEN" | "CLOSED";

export interface StoreAdminListItem {
    storeId: number;
    storeName: string;
    categoryCodes: string[];
    ownerUserId: number;
    ownerName: string;
    open: boolean;
    menuCount: number;
    createdAt: string;
}

export interface StoreAdminCounts {
    all: number;
    open: number;
    closed: number;
}

export interface StoreAdminDetail {
    storeId: number;
    storeName: string;
    categoryCodes: string[];
    open: boolean;
    imageUrl: string | null;
    minOrderAmount: number;
    deliveryFee: number;
    ownerUserId: number;
    ownerName: string | null;
    createdAt: string;
    menus: MenuItem[];
    recentOrders: OrderListItem[];
}
