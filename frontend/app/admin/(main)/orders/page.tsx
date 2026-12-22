import { Suspense } from "react";
import { OrdersRoute } from "./_components/OrdersPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 주문 조회. "/admin/orders" 경로. "?q="가 있으면 그 검색어로 시작한다. */
export default function AdminOrdersPage() {
    return (
        // ?q=는 요청 시점에만 알 수 있어(useSearchParams) Suspense로 감싼다
        <Suspense fallback={null}>
            <OrdersRoute />
        </Suspense>
    );
}
