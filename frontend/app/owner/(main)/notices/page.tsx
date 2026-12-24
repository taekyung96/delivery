import { OwnerOrdersStatusBar } from "@/components/layout/OwnerOrdersStatusBar";
import { OwnerNoticesPage } from "./_components/OwnerNoticesPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/** 사장님 공지·이벤트. "/owner/notices" 경로. */
export default function Page() {
    return (
        <>
            <OwnerNoticesPage />
            {/* 모바일 위쪽 바 오른쪽 영업 상태 표시 + 빠른 변경 */}
            <OwnerOrdersStatusBar />
        </>
    );
}
