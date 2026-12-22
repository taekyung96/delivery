import { TemplateEditPage } from "../[templateCode]/_components/TemplateEditPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 캠페인용 템플릿 만들기. "/admin/mail/templates/new" 경로.
 */
export default function AdminMailTemplateNewPage() {
    return <TemplateEditPage templateCode={null} />;
}
