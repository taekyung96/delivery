import { TemplateEditPage } from "./_components/TemplateEditPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 메일 템플릿 수정. "/admin/mail/templates/{templateCode}" 경로.
 */
export default async function AdminMailTemplateEditPage({
    params,
}: {
    params: Promise<{ templateCode: string }>;
}) {
    const { templateCode } = await params;
    return <TemplateEditPage key={templateCode} templateCode={templateCode} />;
}
