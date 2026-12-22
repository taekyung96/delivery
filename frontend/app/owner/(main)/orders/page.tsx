import { Suspense } from "react";
import { OrderHistoryPage } from "./_components/OrderHistoryPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 지난 주문. "/owner/orders" 경로. */
export default function OwnerOrderHistoryPage() {
    return (
        // ?orderId=는 요청 시점에만 알 수 있어(useSearchParams) Suspense로 감싼다
        <Suspense fallback={null}>
            <OrderHistoryPage />
        </Suspense>
    );
}
