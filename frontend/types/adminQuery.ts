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

/** 운영자 주문 목록의 1건. */
export interface OrderAdminListItem extends OrderListItem {
    /** 환불에 실패해 다시 시도하는 중 */
    refundFailed: boolean;
}

export type OrderAdminFilter =
    "PAID" | "COOKING" | "COMPLETED" | "CLOSED" | "REFUND_FAILED";

export interface OrderAdminCounts {
    all: number;
    paid: number;
    cooking: number;
    completed: number;
    closed: number;
    /** 기간과 상관없이 센 건수 */
    refundFailed: number;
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

/** 끝나지 않은 환불의 마지막 실패. code는 토스 에러 코드다. */
export interface RefundFailure {
    code: string;
    reason: string;
    attemptedAt: string;
    nextAttemptAt: string;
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
    phone: string | null;
    address: string | null;
    requestMemo: string | null;
    items: OrderItem[];
    deliveryFee: number;
    totalAmount: number;
    /** 결제가 없는 주문은 null */
    paymentStatusLabel: string | null;
    paymentMethod: string | null;
    refundedAt: string | null;
    /** 환불에 실패해 다시 시도하는 중일 때만 있다 */
    refundFailure: RefundFailure | null;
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

export type AuditType = "ACCOUNT" | "MAIL" | "NOTICE" | "ORDER" | "SETTING";

/** 작업 기록 1건. 적을 내용이 없으면 detail은 null이다. */
export interface AuditItem {
    auditLogId: number;
    createdAt: string;
    adminName: string;
    action: string;
    actionLabel: string;
    targetName: string;
    detail: string | null;
    maskedIp: string;
}

export interface AuditCounts {
    all: number;
    account: number;
    mail: number;
    notice: number;
    order: number;
    setting: number;
}

export type SystemSettingKey =
    "MAIL_DAILY_LIMIT" | "ADMIN_OTP_ENABLED" | "ADMIN_IDLE_MINUTES";

/** 시스템 설정 1건. 처음 값 그대로면 updatedAt·updatedByName이 null이다. */
export interface SystemSetting {
    settingKey: SystemSettingKey;
    settingName: string;
    settingDescription: string;
    settingValue: string;
    updatedAt: string | null;
    updatedByName: string | null;
}
