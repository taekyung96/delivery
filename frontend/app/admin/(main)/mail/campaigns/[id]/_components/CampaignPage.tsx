"use client";

import { useState } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchCampaign } from "@/lib/api/adminMail";
import type { MailCampaignDetail } from "@/types/adminMail";
import { CampaignForm } from "./CampaignForm";
import { CampaignResult } from "./CampaignResult";

const BACK = { href: "/admin/mail/campaigns", label: "캠페인 목록으로" };

/** 캠페인을 불러와 작성 중이면 작성 화면, 아니면 결과 화면을 그린다. */
export function CampaignPage({ campaignId }: { campaignId: number }) {
    const { data, loadCount, loading, error, reload } = useLoad(
        String(campaignId),
        () => fetchCampaign(campaignId),
        "캠페인을 불러오지 못했어요",
    );
    // 저장·발송 응답이나 자동 갱신으로 받은 값. 다시 불러오면 버린다
    const [changed, setChanged] = useState<{
        loadCount: number;
        detail: MailCampaignDetail;
    } | null>(null);
    const detail = changed?.loadCount === loadCount ? changed.detail : data;
    const update = (next: MailCampaignDetail) =>
        setChanged({ loadCount, detail: next });

    if (error) {
        return (
            <>
                <PageHeader title="캠페인" back={BACK} />
                <PageBody>
                    <p role="alert" className="text-body-sm text-danger-text">
                        {error}
                    </p>
                </PageBody>
            </>
        );
    }
    if (loading || !detail) {
        return <PageLoading message="캠페인을 불러오고 있어요" />;
    }
    return detail.status === "DRAFT" ? (
        // 저장하거나 템플릿을 바꾸면 버전이 올라 입력 상태를 새로 만든다
        <CampaignForm
            key={`${loadCount}-${detail.version}-${detail.templateCode}`}
            campaign={detail}
            onChange={update}
            onReload={reload}
        />
    ) : (
        <CampaignResult campaign={detail} onChange={update} />
    );
}
