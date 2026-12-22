"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Badge } from "@/components/common/Badge";
import { Button } from "@/components/common/Button";
import { PageLoading } from "@/components/common/PageLoading";
import { TD_CLASS } from "@/components/common/tableClass";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import {
    downloadExcludedRecipients,
    fetchCampaign,
    uploadRecipients,
} from "@/lib/api/adminMail";
import { messageOf } from "@/lib/api/client";
import { downloadBlob } from "@/lib/utils/downloadBlob";
import type { MailRecipient, MailVariable } from "@/types/adminMail";
import { MailDetailFrame } from "../../../../_components/MailDetailFrame";
import { StatCards } from "../../../../_components/StatCards";
import { RecipientList } from "../../../_components/RecipientList";
import { UploadButton } from "../../../_components/UploadButton";

/** 치환 값 칸에 보일 글자. 문제가 있으면 problem이 true. */
function valueText(item: MailRecipient, variable: MailVariable) {
    const value = item.values[variable.key] ?? "";
    if (item.excludeVariableKey === variable.key) {
        return {
            problem: true,
            text: value
                ? `${value} (${item.excludeLabel})`
                : "비어 있음 (필수 값이에요)",
        };
    }
    const fallback = !variable.required && value === variable.defaultValue;
    return { problem: false, text: fallback ? `${value} (기본값)` : value };
}

function StatusBadge({ item }: { item: MailRecipient }) {
    if (item.status !== "EXCLUDED") {
        return <Badge variant="success">보냄 예정</Badge>;
    }
    return (
        <Badge variant="danger">
            {item.excludeReason === "DUPLICATE_EMAIL" ? "중복 제외" : "제외"}
        </Badge>
    );
}

/** 올린 명단 확인. 확인이 필요한 줄을 먼저 보여 준다. */
export function RecipientsPage({ campaignId }: { campaignId: number }) {
    const back = {
        href: `/admin/mail/campaigns/${campaignId}`,
        label: "캠페인으로",
    };
    const router = useRouter();
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();
    const { data: campaign, error } = useLoad(
        String(campaignId),
        () => fetchCampaign(campaignId),
        "명단을 불러오지 못했어요",
    );
    const [uploaded, setUploaded] = useState<{
        count: number;
        detail: NonNullable<typeof campaign>;
    } | null>(null);
    useToastBottomOffset(true);
    const detail = uploaded?.detail ?? campaign;

    if (!detail) {
        return error ? (
            <MailDetailFrame title="명단 확인" back={back}>
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            </MailDetailFrame>
        ) : (
            <PageLoading message="명단을 불러오고 있어요" />
        );
    }
    const { variables, readyCount, excludedCount } = detail;
    const total = readyCount + excludedCount;

    async function perform(action: () => Promise<void>, errorMessage: string) {
        try {
            await run(action);
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, errorMessage),
            });
        }
    }

    const handleUpload = (file: File) =>
        perform(async () => {
            const next = await uploadRecipients(campaignId, file);
            setUploaded((prev) => ({
                count: (prev?.count ?? 0) + 1,
                detail: next,
            }));
            showToast({ variant: "success", message: "명단을 올렸어요" });
        }, "명단을 올리지 못했어요");

    const handleDownload = () =>
        perform(async () => {
            downloadBlob(
                await downloadExcludedRecipients(campaignId),
                "확인 필요한 명단.xlsx",
            );
        }, "내려받지 못했어요");

    const downloadButton = excludedCount > 0 && (
        <Button variant="outline" size="medium" onClick={handleDownload}>
            확인 필요한 {excludedCount}명 내려받기
        </Button>
    );
    const useButton = (
        <Button size="medium" onClick={() => router.push(back.href)}>
            이 명단 쓰기
        </Button>
    );

    return (
        <MailDetailFrame
            title="명단 확인"
            back={back}
            actions={
                <>
                    {downloadButton}
                    <UploadButton
                        id="recipients-again"
                        label="고친 파일 다시 올리기"
                        pending={pending}
                        onPick={handleUpload}
                    />
                    {useButton}
                </>
            }
            mobileBottom={
                <div className="grid grid-cols-2 gap-2">
                    <UploadButton
                        id="recipients-again-mobile"
                        label="다시 올리기"
                        pending={pending}
                        onPick={handleUpload}
                    />
                    {useButton}
                </div>
            }
        >
            <StatCards
                items={[
                    { label: "올린 명단", count: total },
                    { label: "보낼 수 있음", count: readyCount },
                    {
                        label: "확인 필요",
                        count: excludedCount,
                        danger: true,
                    },
                ]}
            />
            {/* 모바일 아래 버튼 칸이 좁아 내려받기는 본문에 둔다 */}
            <div className="flex flex-col md:hidden">{downloadButton}</div>
            <RecipientList
                key={uploaded?.count ?? 0}
                campaignId={campaignId}
                filters={[
                    { value: null, label: "전체", count: total },
                    {
                        value: "EXCLUDED",
                        label: "확인 필요",
                        count: excludedCount,
                    },
                    {
                        value: "READY",
                        label: "보낼 수 있음",
                        count: readyCount,
                    },
                ]}
                heads={[
                    "줄",
                    "이메일",
                    ...variables.map((v) => v.label),
                    "상태",
                ]}
                row={(item) => (
                    <>
                        <td className={`${TD_CLASS} tabular-nums`}>
                            {item.rowNo}
                        </td>
                        {/* 긴 주소·오류 문구는 줄을 바꿔 표가 넘치지 않게 한다 */}
                        <td
                            className={`${TD_CLASS} break-all whitespace-normal!`}
                        >
                            {item.excludeReason === "INVALID_EMAIL" ? (
                                <span className="text-danger-text">
                                    {item.email} ({item.excludeLabel})
                                </span>
                            ) : (
                                item.email
                            )}
                        </td>
                        {variables.map((variable) => {
                            const cell = valueText(item, variable);
                            return (
                                <td
                                    key={variable.key}
                                    className={`${TD_CLASS} ${cell.problem ? "whitespace-normal! text-danger-text" : ""}`}
                                >
                                    {cell.text}
                                </td>
                            );
                        })}
                        <td className={TD_CLASS}>
                            <StatusBadge item={item} />
                        </td>
                    </>
                )}
                card={(item) => {
                    const problem =
                        item.excludeReason === "INVALID_EMAIL"
                            ? `${item.email} (${item.excludeLabel})`
                            : item.email;
                    return (
                        <>
                            <span className="flex items-center justify-between gap-2">
                                <strong className="text-body">
                                    {item.name || "(이름 없음)"}
                                </strong>
                                <StatusBadge item={item} />
                            </span>
                            <span
                                className={`text-label break-all ${item.excludeReason === "INVALID_EMAIL" ? "text-danger-text" : "text-text-secondary"}`}
                            >
                                {problem}
                            </span>
                            <span className="text-caption break-all text-text-tertiary">
                                {[
                                    `${item.rowNo}번째 줄`,
                                    ...variables
                                        .filter((v) => v.key !== "userName")
                                        .map((v) => {
                                            const cell = valueText(item, v);
                                            return cell.problem
                                                ? `${v.label} ${cell.text}`
                                                : cell.text;
                                        }),
                                ].join(" · ")}
                            </span>
                        </>
                    );
                }}
            />
            <p className="text-caption text-text-tertiary">
                엑셀(.xlsx)과 CSV 파일을 한 번에 1,000명까지 올릴 수 있어요.
                파일은 저장하지 않고, 이메일은 암호화해서 보관해요.
            </p>
        </MailDetailFrame>
    );
}
