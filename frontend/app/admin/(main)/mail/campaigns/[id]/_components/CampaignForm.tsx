"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { RichTextEditor } from "@/components/common/RichTextEditor";
import { TextField, FIELD_CLASS } from "@/components/common/TextField";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { VariableLineEditor } from "@/components/common/VariableLineEditor";
import { UnsavedGuard } from "@/components/common/UnsavedGuard";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import {
    deleteCampaign,
    downloadRecipientForm,
    fetchMailTemplates,
    previewCampaign,
    saveCampaign,
    sendCampaign,
    uploadRecipients,
} from "@/lib/api/adminMail";
import { messageOf } from "@/lib/api/client";
import { OWNER_FILTER_LABEL } from "@/lib/constants/mailCampaign";
import { downloadBlob } from "@/lib/utils/downloadBlob";
import type {
    MailCampaignDetail,
    OwnerFilter,
    RecipientSource,
} from "@/types/adminMail";
import { MailDetailFrame } from "../../../_components/MailDetailFrame";
import { MailPreviewDialog } from "../../../_components/MailPreviewDialog";
import { TemplateSelect } from "../../_components/TemplateSelect";
import { UploadButton } from "../../_components/UploadButton";

const BACK = { href: "/admin/mail/campaigns", label: "캠페인 목록으로" };

const SOURCES: { value: RecipientSource; label: string }[] = [
    { value: "OWNER", label: "사장님 회원" },
    { value: "UPLOAD", label: "명단 올리기" },
];

interface CampaignFormProps {
    campaign: MailCampaignDetail;
    onChange: (next: MailCampaignDetail) => void;
    onReload: () => void;
}

/** 작성 중 캠페인: 보낼 대상과 메일 내용을 고치고 보낸다. */
export function CampaignForm({
    campaign,
    onChange,
    onReload,
}: CampaignFormProps) {
    const { campaignId, variables, recipientSource, readyCount } = campaign;
    const router = useRouter();
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();
    const templates = useLoad(
        "",
        fetchMailTemplates,
        "템플릿을 불러오지 못했어요",
    );
    const [name, setName] = useState(campaign.campaignName);
    const [common, setCommon] = useState(campaign.commonValues);
    const [subject, setSubject] = useState<string | null>(null);
    const [bodyHtml, setBodyHtml] = useState<string | null>(null);
    // 에디터가 처음 알려 준 값(정리된 모양)을 "저장된 내용"의 기준으로 삼는다
    const [saved, setSaved] = useState<{ subject?: string; bodyHtml?: string }>(
        {},
    );
    const [previewOpen, setPreviewOpen] = useState(false);
    const [deleteOpen, setDeleteOpen] = useState(false);
    /** 보내기 확인 창에 보여 줄 내용. 없으면 닫힘. */
    /** 바꾸기 전에 확인받는 템플릿. */
    const [nextTemplate, setNextTemplate] = useState<string | null>(null);
    const [confirm, setConfirm] = useState<{
        campaign: MailCampaignDetail;
        subject: string;
    } | null>(null);

    const ready = subject !== null && bodyHtml !== null;
    const dirty =
        ready &&
        (subject !== saved.subject ||
            bodyHtml !== saved.bodyHtml ||
            name !== campaign.campaignName ||
            JSON.stringify(common) !== JSON.stringify(campaign.commonValues));
    useToastBottomOffset(true);

    function handleSubject(next: string) {
        setSubject(next);
        setSaved((prev) =>
            prev.subject === undefined ? { ...prev, subject: next } : prev,
        );
    }

    function handleBody(next: string) {
        setBodyHtml(next);
        setSaved((prev) =>
            prev.bodyHtml === undefined ? { ...prev, bodyHtml: next } : prev,
        );
    }

    /** 지금 입력한 내용을 저장한다. patch는 고른 즉시 저장하는 항목. */
    function save(patch: {
        templateCode?: string;
        recipientSource?: RecipientSource;
        ownerFilter?: OwnerFilter;
    }) {
        return saveCampaign(campaignId, {
            campaignName: name,
            templateCode: campaign.templateCode,
            subject: subject ?? campaign.subject,
            bodyHtml: bodyHtml ?? campaign.bodyHtml,
            recipientSource,
            ownerFilter: campaign.ownerFilter,
            commonValues: common,
            version: campaign.version,
            ...patch,
        });
    }

    /** 요청 하나를 실행하고 실패하면 알린다. 실행 중이면 무시한다. */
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

    const handleSave = () =>
        perform(async () => {
            onChange(await save({}));
            showToast({ variant: "success", message: "임시 저장했어요" });
        }, "저장하지 못했어요");

    const choose = (patch: Parameters<typeof save>[0]) =>
        perform(async () => onChange(await save(patch)), "바꾸지 못했어요");

    function handleTemplate(templateCode: string) {
        if (dirty || campaign.uploadFileName !== null) {
            setNextTemplate(templateCode);
        } else {
            void choose({ templateCode });
        }
    }

    const handleUpload = (file: File) =>
        perform(async () => {
            // 고친 내용을 먼저 저장해야 올린 뒤에 남는다
            if (dirty) {
                onChange(await save({}));
            }
            onChange(await uploadRecipients(campaignId, file));
            showToast({ variant: "success", message: "명단을 올렸어요" });
        }, "명단을 올리지 못했어요");

    const handleForm = () =>
        perform(async () => {
            downloadBlob(
                await downloadRecipientForm(campaign.templateCode),
                "명단 양식.xlsx",
            );
        }, "양식을 내려받지 못했어요");

    const openConfirm = () =>
        perform(async () => {
            const latest = dirty ? await save({}) : campaign;
            if (latest.readyCount === 0) {
                onChange(latest);
                showToast({
                    variant: "error",
                    message: "보낼 수 있는 사람이 없어요",
                });
                return;
            }
            const preview = await previewCampaign(campaignId, {});
            setConfirm({ campaign: latest, subject: preview.subject });
        }, "보낼 수 없어요");

    async function handleSend() {
        if (!confirm) {
            return;
        }
        try {
            const sent = await sendCampaign(campaignId, {
                version: confirm.campaign.version,
                recipientCount: confirm.campaign.readyCount,
            });
            showToast({ variant: "success", message: "보내기 시작했어요" });
            onChange(sent);
        } catch (err) {
            // 그사이 내용이나 인원이 바뀌었을 수 있어 다시 불러온다
            onReload();
            throw err;
        }
    }

    async function handleDelete() {
        await deleteCampaign(campaignId);
        showToast({ variant: "success", message: "캠페인을 삭제했어요" });
        router.replace(BACK.href);
    }

    const sendCount = confirm?.campaign.readyCount ?? readyCount;
    const deleteButton = (label: string) => (
        <Button
            variant="dangerOutline"
            size="medium"
            onClick={() => setDeleteOpen(true)}
        >
            {label}
        </Button>
    );
    const saveButton = (
        <Button
            variant="outline"
            size="medium"
            disabled={!ready}
            loading={pending}
            onClick={handleSave}
        >
            임시 저장
        </Button>
    );
    const sendButton = (
        <Button
            size="medium"
            disabled={
                !ready || pending || !recipientSource || (!dirty && !readyCount)
            }
            onClick={openConfirm}
        >
            {readyCount > 0 ? `${readyCount}명에게 보내기` : "보내기"}
        </Button>
    );
    const commonVariables = variables.filter(
        (v) => v.key !== "userName" && v.key !== "storeName",
    );

    return (
        <MailDetailFrame
            title={campaign.campaignName}
            back={BACK}
            onMobilePreview={() => setPreviewOpen(true)}
            actions={
                <>
                    {deleteButton("삭제")}
                    <Button
                        variant="outline"
                        size="medium"
                        disabled={!ready}
                        onClick={() => setPreviewOpen(true)}
                    >
                        미리보기
                    </Button>
                    {saveButton}
                    {sendButton}
                </>
            }
            mobileBottom={
                <>
                    {deleteButton("캠페인 삭제")}
                    <div className="grid grid-cols-2 gap-2">
                        {saveButton}
                        {sendButton}
                    </div>
                </>
            }
        >
            <div className="flex flex-col gap-4 lg:flex-row lg:items-start">
                <section
                    aria-label="보낼 대상"
                    className="flex flex-col gap-3 rounded-xl border border-border-default p-4 md:p-5 lg:w-85 lg:shrink-0"
                >
                    <h2 className="text-subheading font-bold">보낼 대상</h2>
                    <TextField
                        label="캠페인 이름 (받는 사람에게 보이지 않아요)"
                        maxLength={100}
                        value={name}
                        onChange={(event) => setName(event.target.value)}
                    />
                    <TemplateSelect
                        templates={
                            templates.data?.filter(
                                (t) => t.type === "CAMPAIGN",
                            ) ?? []
                        }
                        value={campaign.templateCode}
                        currentName={campaign.templateName}
                        onChange={handleTemplate}
                    />
                    <span className="text-label font-medium text-text-secondary">
                        받는 사람
                    </span>
                    <div
                        role="radiogroup"
                        aria-label="받는 사람 정하기"
                        className="flex gap-1 rounded-md bg-bg-muted p-1"
                    >
                        {SOURCES.map((source) => (
                            <button
                                key={source.value}
                                type="button"
                                role="radio"
                                aria-checked={recipientSource === source.value}
                                disabled={!ready || pending}
                                onClick={() =>
                                    choose({ recipientSource: source.value })
                                }
                                className={`h-10 compact:h-8 flex-1 rounded-sm text-label ${recipientSource === source.value ? "bg-white font-bold" : "text-text-secondary"}`}
                            >
                                {source.label}
                            </button>
                        ))}
                    </div>
                    {recipientSource === "OWNER" && (
                        <>
                            <select
                                aria-label="보낼 사장님 범위"
                                value={campaign.ownerFilter ?? "ALL"}
                                onChange={(event) =>
                                    choose({
                                        ownerFilter: event.target
                                            .value as OwnerFilter,
                                    })
                                }
                                className={`${FIELD_CLASS} border-border-default`}
                            >
                                {Object.entries(OWNER_FILTER_LABEL).map(
                                    ([value, label]) => (
                                        <option key={value} value={value}>
                                            {label}
                                        </option>
                                    ),
                                )}
                            </select>
                            {commonVariables.map((variable) => (
                                <TextField
                                    key={variable.key}
                                    label={`${variable.label} (모두에게 같은 값)`}
                                    placeholder={
                                        variable.defaultValue ??
                                        `예: ${variable.sample}`
                                    }
                                    maxLength={100}
                                    value={common[variable.key] ?? ""}
                                    onChange={(event) =>
                                        setCommon({
                                            ...common,
                                            [variable.key]: event.target.value,
                                        })
                                    }
                                />
                            ))}
                            <p className="text-body-sm">
                                보낼 수 있음 <strong>{readyCount}명</strong>
                                {campaign.excludedCount > 0 &&
                                    ` · 값이 없어 제외 ${campaign.excludedCount}명`}
                            </p>
                        </>
                    )}
                    {recipientSource === "UPLOAD" && (
                        <>
                            <button
                                type="button"
                                onClick={handleForm}
                                className="flex min-h-12 flex-col rounded-md bg-bg-subtle px-3 py-2 text-left"
                            >
                                <span className="text-label font-bold">
                                    1. 엑셀 양식 내려받기
                                </span>
                                <span className="text-caption break-all text-text-tertiary">
                                    {[
                                        "이메일",
                                        ...variables.map((v) => v.label),
                                    ].join(" · ")}
                                </span>
                            </button>
                            <div className="flex items-center justify-between gap-2">
                                <span className="min-w-0 flex-1">
                                    <span className="block text-label font-bold">
                                        2. 채운 파일 올리기
                                    </span>
                                    <span className="block truncate text-caption text-text-tertiary">
                                        {campaign.uploadFileName ??
                                            ".xlsx 또는 .csv"}
                                    </span>
                                </span>
                                <UploadButton
                                    id="campaign-recipients"
                                    label={
                                        campaign.uploadFileName
                                            ? "바꾸기"
                                            : "올리기"
                                    }
                                    pending={pending}
                                    onPick={handleUpload}
                                />
                            </div>
                            {campaign.uploadFileName && (
                                <div className="flex flex-col gap-1">
                                    <p className="text-body-sm">
                                        보낼 수 있음{" "}
                                        <strong>{readyCount}명</strong> · 확인
                                        필요{" "}
                                        <strong className="text-danger-text">
                                            {campaign.excludedCount}명
                                        </strong>
                                    </p>
                                    <Link
                                        href={`${BACK.href}/${campaignId}/recipients`}
                                        className="flex min-h-11 items-center text-label font-bold text-primary"
                                    >
                                        명단 확인하기
                                    </Link>
                                </div>
                            )}
                        </>
                    )}
                </section>
                <section
                    aria-label="메일 내용"
                    className="flex min-w-0 flex-1 flex-col gap-4"
                >
                    <VariableLineEditor
                        label="제목"
                        initialText={campaign.subject}
                        variables={variables}
                        onChange={handleSubject}
                    />
                    <RichTextEditor
                        label="본문"
                        initialHtml={campaign.bodyHtml}
                        variables={variables}
                        onChange={handleBody}
                    />
                    <p className="text-caption text-text-tertiary">
                        여기서 고친 내용은 이 캠페인에만 적용돼요. 템플릿은
                        바뀌지 않아요.
                    </p>
                </section>
            </div>
            {previewOpen && ready && (
                <MailPreviewDialog
                    requestKey={JSON.stringify([subject, bodyHtml, common])}
                    load={() =>
                        previewCampaign(campaignId, {
                            subject,
                            bodyHtml,
                            commonValues: common,
                        })
                    }
                    onClose={() => setPreviewOpen(false)}
                />
            )}
            <ConfirmDialog
                open={confirm !== null}
                onClose={() => setConfirm(null)}
                title={`${sendCount}명에게 메일을 보낼까요?`}
                confirmLabel="보내기"
                variant="primary"
                onConfirm={handleSend}
                errorMessage="보내지 못했어요"
            >
                <dl className="flex flex-col gap-2 text-body-sm">
                    {[
                        [
                            "받는 사람",
                            recipientSource === "UPLOAD"
                                ? campaign.uploadFileName
                                : OWNER_FILTER_LABEL[
                                      campaign.ownerFilter ?? "ALL"
                                  ],
                        ],
                        ["제목", `${confirm?.subject} (첫 번째 사람 기준)`],
                        [
                            "제외",
                            confirm?.campaign.excludedCount
                                ? `확인이 필요한 ${confirm.campaign.excludedCount}명은 보내지 않아요`
                                : "없음",
                        ],
                    ].map(([term, value]) => (
                        <div key={term} className="flex gap-3">
                            <dt className="w-16 shrink-0 text-text-tertiary">
                                {term}
                            </dt>
                            <dd className="min-w-0 break-all">{value}</dd>
                        </div>
                    ))}
                </dl>
                <p className="text-body-sm text-text-secondary">
                    보내기 시작하면 취소하거나 내용을 고칠 수 없어요.
                </p>
            </ConfirmDialog>
            <ConfirmDialog
                open={deleteOpen}
                onClose={() => setDeleteOpen(false)}
                title={`${campaign.campaignName} 캠페인을 삭제할까요?`}
                confirmLabel="삭제하기"
                onConfirm={handleDelete}
                errorMessage="삭제하지 못했어요"
            >
                <p className="text-body-sm text-text-secondary">
                    작성한 내용
                    {campaign.uploadedCount > 0
                        ? `과 올린 명단 ${campaign.uploadedCount}명이 함께`
                        : "이"}{" "}
                    지워져요. 되돌릴 수 없어요.
                </p>
            </ConfirmDialog>
            <ConfirmDialog
                open={nextTemplate !== null}
                onClose={() => setNextTemplate(null)}
                title="템플릿을 바꿀까요?"
                confirmLabel="바꾸기"
                onConfirm={async () => {
                    await choose({ templateCode: nextTemplate! });
                    setNextTemplate(null);
                }}
                errorMessage="바꾸지 못했어요"
            >
                <p className="text-body-sm text-text-secondary">
                    고친 내용과 올린 명단이 사라져요.
                </p>
            </ConfirmDialog>
            <UnsavedGuard dirty={dirty} />
        </MailDetailFrame>
    );
}
