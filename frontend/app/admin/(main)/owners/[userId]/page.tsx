import { OwnerDetailView } from "./_components/OwnerDetailView";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 사장님 상세 화면. "/admin/owners/{userId}" 경로.
 */
export default async function AdminOwnerDetailPage({
    params,
}: {
    params: Promise<{ userId: string }>;
}) {
    const { userId } = await params;
    return <OwnerDetailView userId={Number(userId)} />;
}
