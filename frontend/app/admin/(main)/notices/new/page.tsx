import { NewNoticePage } from "../_components/NoticeEditPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 새 공지. "/admin/notices/new" 경로. */
export default function Page() {
    return <NewNoticePage />;
}
