"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { TD_CLASS } from "@/components/common/tableClass";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import {
    deleteCampaign,
    fetchCampaign,
    previewCampaign,
    resendFailedRecipients,
} from "@/lib/api/adminMail";
import { messageOf } from "@/lib/api/client";
import { CAMPAIGN_STATUS } from "@/lib/constants/mailCampaign";
import { mailFailureLabel } from "@/lib/constants/mailFailure";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import type { MailCampaignDetail, MailRecipient } from "@/types/adminMail";
import { MailDetailFrame } from "../../../_components/MailDetailFrame";
import { MailPreviewDialog } from "../../../_components/MailPreviewDialog";
import { StatCards } from "../../../_components/StatCards";
import { RecipientList } from "../../_components/RecipientList";

const BACK = { href: "/admin/mail/campaigns", label: "캠페인 목록으로" };

/** 보내는 동안 결과를 다시 불러오는 간격. */
const REFRESH_MS = 3000;

function ResultBadge({ item }: { item: MailRecipient }) {
    if (item.status === "SENT") {
        return <Badge variant="success">보냄</Badge>;
    }
    if (item.status === "FAILED") {
        return <Badge variant="danger">실패</Badge>;
    }
    return (
        <Badge variant="neutral">
            {item.status === "SENDING" ? "보내는 중" : "대기"}
        </Badge>
    );
}

/** 보냈거나 보내는 중인 캠페인의 결과. */
export function CampaignResult({
    campaign,
    onChange,
}: {
    campaign: MailCampaignDetail;
    onChange: (next: MailCampaignDetail) => void;
}) {
    const { campaignId, status } = campaign;
    const router = useRouter();
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();
    const [previewOpen, setPreviewOpen] = useState(false);
    const [deleteOpen, setDeleteOpen] = useState(false);
    useToastBottomOffset(true);

    const onChangeRef = useRef(onChange);
    useEffect(() => {
        onChangeRef.current = onChange;
    });
    useEffect(() => {
        if (status !== "SENDING") {
            return;
        }
        let active = true;
        const timer = setInterval(() => {
            // 화면이 숨겨져 있으면 쉰다. 실패는 다음 차례에 다시 시도한다
            if (!document.hidden) {
                fetchCampaign(campaignId)
                    .then((next) => active && onChangeRef.current(next))
                    .catch(() => {});
            }
        }, REFRESH_MS);
        return () => {
            active = false;
            clearInterval(timer);
        };
    }, [campaignId, status]);

    async function handleResend() {
        try {
            await run(async () => {
                onChange(await resendFailedRecipients(campaignId));
            });
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "다시 보내지 못했어요"),
            });
        }
    }

    async function handleDelete() {
        await deleteCampaign(campaignId);
        showToast({ variant: "success", message: "캠페인을 삭제했어요" });
        router.replace(BACK.href);
    }

    const badge = CAMPAIGN_STATUS[status];
    const done = status === "DONE";
    const total =
        campaign.sentCount + campaign.failedCount + campaign.waitingCount;
    const resendButton = done && campaign.resendableCount > 0 && (
        <Button size="medium" loading={pending} onClick={handleResend}>
            실패한 {campaign.resendableCount}명에게 다시 보내기
        </Button>
    );
    const deleteButton = (label: string) =>
        done && (
            <Button
                variant="dangerOutline"
                size="medium"
                onClick={() => setDeleteOpen(true)}
            >
                {label}
            </Button>
        );

    return (
        <MailDetailFrame
            title={campaign.campaignName}
            back={BACK}
            badge={<Badge variant={badge.badge}>{badge.label}</Badge>}
            onMobilePreview={() => setPreviewOpen(true)}
            actions={
                <>
                    {deleteButton("삭제")}
                    <Button
                        variant="outline"
                        size="medium"
                        onClick={() => setPreviewOpen(true)}
                    >
                        보낸 메일 보기
                    </Button>
                    {resendButton}
                </>
            }
            mobileBottom={
                done && (
                    <>
                        {deleteButton("캠페인 삭제")}
                        {resendButton}
                    </>
                )
            }
        >
            {!done && (
                <p role="status" className="text-body-sm text-text-secondary">
                    보내고 있어요. 남은 사람 {campaign.waitingCount}명 · 화면은
                    자동으로 새로 고쳐져요.
                </p>
            )}
            <StatCards
                items={[
                    { label: "받는 사람", count: total },
                    { label: "보냄", count: campaign.sentCount },
                    {
                        label: "실패",
                        count: campaign.failedCount,
                        danger: true,
                    },
                ]}
            />
            <RecipientList
                campaignId={campaignId}
                // 인원이 바뀌면 목록도 다시 불러온다
                refreshKey={`${campaign.sentCount}-${campaign.failedCount}-${status}`}
                filters={[
                    { value: null, label: "전체", count: total },
                    {
                        value: "SENT",
                        label: "보냄",
                        count: campaign.sentCount,
                    },
                    {
                        value: "FAILED",
                        label: "실패",
                        count: campaign.failedCount,
                    },
                ]}
                heads={[
                    "받는 사람",
                    "이메일",
                    "결과",
                    "실패 이유",
                    "보낸 시각",
                ]}
                row={(item) => (
                    <>
                        <td className={`${TD_CLASS} font-bold`}>{item.name}</td>
                        <td className={`${TD_CLASS} text-text-secondary`}>
                            {item.email}
                        </td>
                        <td className={TD_CLASS}>
                            <ResultBadge item={item} />
                        </td>
                        <td className={`${TD_CLASS} text-text-secondary`}>
                            {mailFailureLabel(item.failureReason)}
                        </td>
                        <td
                            className={`${TD_CLASS} text-text-secondary tabular-nums`}
                        >
                            {item.sentAt
                                ? formatFullDateTime(item.sentAt)
                                : "—"}
                        </td>
                    </>
                )}
                card={(item) => (
                    <>
                        <span className="flex items-center justify-between gap-2">
                            <strong className="text-body">{item.name}</strong>
                            <ResultBadge item={item} />
                        </span>
                        <span className="text-label break-all text-text-secondary">
                            {item.email}
                        </span>
                        {item.sentAt && (
                            <span className="text-caption text-text-tertiary">
                                {formatFullDateTime(item.sentAt)}
                                {item.failureReason &&
                                    ` · ${mailFailureLabel(item.failureReason)}`}
                            </span>
                        )}
                    </>
                )}
            />
            <p className="text-caption text-text-tertiary">
                &quot;보냄&quot;은 메일 서버에 넘겼다는 뜻이에요. 상대가
                읽었는지는 알 수 없어요.
            </p>
            {previewOpen && (
                <MailPreviewDialog
                    requestKey={String(campaignId)}
                    load={() => previewCampaign(campaignId, {})}
                    onClose={() => setPreviewOpen(false)}
                />
            )}
            <ConfirmDialog
                open={deleteOpen}
                onClose={() => setDeleteOpen(false)}
                title={`${campaign.campaignName} 캠페인을 삭제할까요?`}
                confirmLabel="삭제하기"
                onConfirm={handleDelete}
                errorMessage="삭제하지 못했어요"
            >
                <p className="text-body-sm text-text-secondary">
                    캠페인 목록과 받는 사람 명단이 지워져요. 누구에게 보냈는지는
                    발송 이력에 남아요. 되돌릴 수 없어요.
                </p>
            </ConfirmDialog>
        </MailDetailFrame>
    );
}
