import { RecipientsPage } from "./_components/RecipientsPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 올린 명단 확인. "/admin/mail/campaigns/{id}/recipients" 경로.
 */
export default async function AdminMailRecipientsPage({
    params,
}: {
    params: Promise<{ id: string }>;
}) {
    const { id } = await params;
    return <RecipientsPage key={id} campaignId={Number(id)} />;
}
