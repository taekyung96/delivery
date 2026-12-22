/** 사장님 매출·정산 API 응답. 금액·증감·비율·상태는 서버가 계산한다. */

export interface SalesHome {
    today: string;
    todaySales: {
        amount: number;
        count: number;
        average: number | null;
        changeRate: number | null;
    };
    month: { amount: number; changeRate: number | null };
    nextSettlement: { amount: number; payDate: string };
}

export interface SalesSummary {
    amount: number;
    count: number;
    average: number | null;
    rejectedCount: number;
}

export interface SalesDay extends SalesSummary {
    date: string;
    settlementDay: boolean;
    /** 조회 기간의 최고 매출 대비 단계. 0(매출 없음)~3 */
    level: 0 | 1 | 2 | 3;
}

export interface SalesMenu {
    menuId: number;
    menuName: string;
    quantity: number;
    amount: number;
    /** 1위 금액 대비 % */
    ratio: number;
}

export interface SalesReport {
    /** 서버 기준 서울 날짜 */
    today: string;
    from: string;
    to: string;
    summary: SalesSummary;
    previous: SalesSummary;
    change: {
        amount: number | null;
        count: number | null;
        average: number | null;
        rejectedCount: number | null;
    };
    days: SalesDay[];
    /** 하루 조회일 때만 0~23시 */
    hours: { hour: number; amount: number; count: number }[];
    menus: SalesMenu[];
}

export type SettlementStatus = "CALCULATING" | "SCHEDULED" | "SETTLED";

export interface SettlementWeek {
    from: string;
    to: string;
    orderCount: number;
    salesAmount: number;
    brokerageFee: number;
    paymentFee: number;
    feeAmount: number;
    settlementAmount: number;
    payDate: string;
    status: SettlementStatus;
    statusLabel: string;
}

export interface Settlements {
    next: SettlementWeek;
    rules: { brokerageFeePercent: number; paymentFeePercent: number };
    settlements: SettlementWeek[];
}
