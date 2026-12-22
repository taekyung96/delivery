import { Suspense } from "react";
import { MobileOrderDetail } from "../../_components/MobileOrderDetail";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/**
 * 주문 상세 화면(모바일 전용 경로). "/owner/orders/{orderId}". 768px 이상이면 "/owner" 옆 패널로 보낸다.
 */
export default function OwnerOrderDetailPage({
    params,
}: {
    params: Promise<{ orderId: string }>;
}) {
    return (
        // orderId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <OrderDetailRoute params={params} />
        </Suspense>
    );
}

async function OrderDetailRoute({
    params,
}: {
    params: Promise<{ orderId: string }>;
}) {
    const { orderId } = await params;
    return <MobileOrderDetail orderId={Number(orderId)} />;
}
