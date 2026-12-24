import { Suspense } from "react";
import { CodesPage } from "./_components/CodesPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 공통 코드. "/admin/codes?group=" 경로. */
export default function Page() {
    return (
        // ?group=은 요청 시점에만 알 수 있어(useSearchParams) Suspense로 감싼다
        <Suspense fallback={null}>
            <CodesPage />
        </Suspense>
    );
}
