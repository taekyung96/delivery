import { NoticesPage } from "./_components/NoticesPage";

// 로그인 확인 전에는 레이아웃이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 공지·이벤트 목록. "/admin/notices" 경로. */
export default function Page() {
    return <NoticesPage />;
}
