import { Suspense } from "react";
import { MenuPageView } from "./_components/MenuPageView";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 메뉴 관리 화면. "/owner/menu" 경로.
 */
export default function OwnerMenuPage() {
    return (
        // ?menuId=는 요청 시점에만 알 수 있어(useSearchParams) 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <MenuPageView />
        </Suspense>
    );
}
