import { CampaignPage } from "./_components/CampaignPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 캠페인 작성·결과. "/admin/mail/campaigns/{id}" 경로.
 */
export default async function AdminMailCampaignPage({
    params,
}: {
    params: Promise<{ id: string }>;
}) {
    const { id } = await params;
    return <CampaignPage key={id} campaignId={Number(id)} />;
}
