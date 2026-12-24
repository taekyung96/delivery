import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../_components/CustomerOnly";
import { OrderStatusView } from "./_components/OrderStatusView";

/** 주문 상태. "/orders/{orderNo}" 경로. */
export default function OrderStatusPage({
    params,
}: {
    params: Promise<{ orderNo: string }>;
}) {
    return (
        // orderNo는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ orderNo: string }> }) {
    const { orderNo } = await params;
    return (
        <CustomerOnly>
            <OrderStatusView key={orderNo} orderNo={orderNo} />
        </CustomerOnly>
    );
}
