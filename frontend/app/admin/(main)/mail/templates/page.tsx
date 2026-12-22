import { TemplatesPage } from "./_components/TemplatesPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 메일 템플릿 목록. "/admin/mail/templates" 경로.
 */
export default function AdminMailTemplatesPage() {
    return <TemplatesPage />;
}
