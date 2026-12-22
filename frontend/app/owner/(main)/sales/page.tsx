import { Suspense } from "react";
import { OwnerOrdersStatusBar } from "@/components/layout/OwnerOrdersStatusBar";
import { SalesPage } from "./_components/SalesPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/**
 * 매출 현황. "/owner/sales" 경로.
 */
export default function OwnerSalesRoute() {
    return (
        <>
            {/* ?from=&to=는 요청 시점에만 알 수 있어(useSearchParams) Suspense로 감싼다 */}
            <Suspense fallback={null}>
                <SalesPage />
            </Suspense>
            {/* 모바일 위쪽 바 오른쪽 영업 상태 표시 + 빠른 변경 */}
            <OwnerOrdersStatusBar />
        </>
    );
}
