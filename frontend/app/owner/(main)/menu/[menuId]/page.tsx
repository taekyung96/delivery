import { MenuEditPage } from "../_components/MenuEditPage";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
export const instant = false;

/**
 * 메뉴 수정 화면(모바일 전용 경로, D8). "/owner/menu/{menuId}". 768px 이상이면 "/owner/menu" 패널로 보낸다.
 */
export default async function OwnerMenuEditPage({
    params,
}: {
    params: Promise<{ menuId: string }>;
}) {
    const { menuId } = await params;
    return <MenuEditPage mode="edit" menuId={Number(menuId)} />;
}
