import { Suspense } from "react";
import { OrderAdminDetailView } from "./_components/OrderAdminDetailView";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 주문 상세. "/admin/orders/{orderId}" 경로. */
export default function Page({
    params,
}: {
    params: Promise<{ orderId: string }>;
}) {
    return (
        // orderId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ orderId: string }> }) {
    const { orderId } = await params;
    return <OrderAdminDetailView key={orderId} orderId={Number(orderId)} />;
}
