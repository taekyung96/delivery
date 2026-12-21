import { Suspense } from "react";
import { MenuEditPage } from "../_components/MenuEditPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/**
 * 메뉴 수정 화면(모바일 전용 경로, D8). "/owner/menu/{menuId}". 768px 이상이면 "/owner/menu" 패널로 보낸다.
 */
export default function OwnerMenuEditRoutePage({
    params,
}: {
    params: Promise<{ menuId: string }>;
}) {
    return (
        // menuId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        // (owner/password/setup/page.tsx·(customer)/login/page.tsx와 같은 패턴)
        <Suspense fallback={null}>
            <MenuEditRoute params={params} />
        </Suspense>
    );
}

async function MenuEditRoute({
    params,
}: {
    params: Promise<{ menuId: string }>;
}) {
    const { menuId } = await params;
    return <MenuEditPage mode="edit" menuId={Number(menuId)} />;
}
