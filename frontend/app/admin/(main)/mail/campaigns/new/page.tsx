import { NewCampaignPage } from "./_components/NewCampaignPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/**
 * 캠페인 만들기. "/admin/mail/campaigns/new" 경로.
 */
export default function AdminMailCampaignNewPage() {
    return <NewCampaignPage />;
}
