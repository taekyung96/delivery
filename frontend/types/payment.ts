/** backend PaymentStatus와 짝을 이룬다. */
export type PaymentStatus =
    "CONFIRMING" | "DONE" | "FAILED" | "CANCEL_PENDING" | "CANCELED";

/** backend PaymentConfirmRequestVo와 짝을 이룬다. */
export interface PaymentConfirmRequest {
    paymentKey: string;
    orderNo: string;
    amount: number;
}

/** backend PaymentResultResponseVo와 짝을 이룬다. */
export interface PaymentResult {
    status: PaymentStatus;
    orderNo: string;
    storeName: string;
    itemSummary: string;
    totalAmount: number;
    paymentMethod: string | null;
    failureMessage: string | null;
}
