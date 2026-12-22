import { Suspense } from "react";
import { OrderBoard } from "./_components/OrderBoard";
import { OwnerOrdersStatusBar } from "@/components/layout/OwnerOrdersStatusBar";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 주문 접수 화면. "/owner" 경로.
 */
export default function OwnerOrdersPage() {
    return (
        <>
            {/* ?orderId=는 요청 시점에만 알 수 있어(useSearchParams) 이 부분만 Suspense로 감싼다 */}
            <Suspense fallback={null}>
                <OrderBoard />
            </Suspense>
            {/* 모바일 위쪽 바 오른쪽 영업 상태 표시 + 빠른 변경(O5) */}
            <OwnerOrdersStatusBar />
        </>
    );
}
