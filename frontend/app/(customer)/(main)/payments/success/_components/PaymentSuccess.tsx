"use client";

import { useEffect, useState } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../../_components/CustomerOnly";
import type { PaymentConfirmRequest } from "@/types/payment";
import { PaymentConfirm } from "./PaymentConfirm";

/** 토스가 붙여 준 주소를 읽어 승인한다. 결제 키가 없으면 주문 화면으로 옮긴다. */
export function PaymentSuccess() {
    const [request, setRequest] = useState<PaymentConfirmRequest | null>(null);

    useEffect(() => {
        const params = new URLSearchParams(window.location.search);
        const orderNo = params.get("orderId");
        const paymentKey = params.get("paymentKey");
        const amount = params.get("amount");
        if (orderNo && paymentKey && amount) {
            // eslint-disable-next-line react-hooks/set-state-in-effect -- 주소는 브라우저에서만 읽을 수 있다
            setRequest({ orderNo, paymentKey, amount: Number(amount) });
        } else {
            window.location.replace(
                orderNo ? `/orders/${encodeURIComponent(orderNo)}` : "/orders",
            );
        }
    }, []);

    if (!request) {
        return <PageLoading message="불러오는 중이에요" />;
    }
    return (
        <CustomerOnly>
            <PaymentConfirm key={request.orderNo} request={request} />
        </CustomerOnly>
    );
}
