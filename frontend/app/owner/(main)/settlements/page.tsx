import { OwnerOrdersStatusBar } from "@/components/layout/OwnerOrdersStatusBar";
import { SettlementsPage } from "./_components/SettlementsPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/**
 * 정산 내역. "/owner/settlements" 경로.
 */
export default function OwnerSettlementsRoute() {
    return (
        <>
            <SettlementsPage />
            {/* 모바일 위쪽 바 오른쪽 영업 상태 표시 + 빠른 변경 */}
            <OwnerOrdersStatusBar />
        </>
    );
}
