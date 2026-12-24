"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PageLoading } from "@/components/common/PageLoading";
import { RichTextEditor } from "@/components/common/RichTextEditor";
import { TextField } from "@/components/common/TextField";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { VariableLineEditor } from "@/components/common/VariableLineEditor";
import { UnsavedGuard } from "@/components/common/UnsavedGuard";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import {
    createMailTemplate,
    deleteMailTemplate,
    fetchMailTemplate,
    previewMail,
    saveMailTemplate,
    testSendMail,
} from "@/lib/api/adminMail";
import { ApiError, messageOf } from "@/lib/api/client";
import type {
    MailTemplateDetail,
    MailTemplateDraft,
    MailVariable,
} from "@/types/adminMail";
import { MailDetailFrame } from "../../../_components/MailDetailFrame";
import { MailPreviewDialog } from "../../../_components/MailPreviewDialog";
import { VariablePanel } from "./VariablePanel";

const BACK = { href: "/admin/mail/templates", label: "템플릿 목록으로" };

/** 저장 전 새 캠페인용 템플릿. */
const NEW_TEMPLATE: MailTemplateDetail = {
    templateCode: "",
    templateName: "",
    subject: "",
    updatedAt: "",
    type: "CAMPAIGN",
    bodyHtml: "<p></p>",
    version: 0,
    variables: [
        {
            key: "userName",
            label: "이름",
            sample: "김민준",
            subjectAllowed: true,
            required: true,
            defaultValue: null,
        },
    ],
    nextVariableNo: 1,
};

/** 템플릿을 불러와 수정 화면을 그린다. templateCode가 null이면 새로 만든다. */
export function TemplateEditPage({
    templateCode,
}: {
    templateCode: string | null;
}) {
    const { data, loadCount, loading, error, reload } = useLoad(
        templateCode ?? "",
        () =>
            templateCode
                ? fetchMailTemplate(templateCode)
                : Promise.resolve(NEW_TEMPLATE),
        "템플릿을 불러오지 못했어요",
    );

    if (error) {
        return (
            <>
                <PageHeader title="메일 템플릿" back={BACK} />
                <PageBody>
                    <p role="alert" className="text-body-sm text-danger-text">
                        {error}
                    </p>
                </PageBody>
            </>
        );
    }
    if (loading || !data) {
        return <PageLoading message="템플릿을 불러오고 있어요" />;
    }
    return <TemplateForm key={loadCount} template={data} onReload={reload} />;
}

/** 서버에 보낼 치환문자(기본 제공 이름은 뺀다). */
function toInputs(variables: MailVariable[]) {
    return variables
        .filter((v) => v.key !== "userName")
        .map(({ key, label, sample, required, defaultValue }) => ({
            key,
            label,
            sample,
            required,
            defaultValue,
        }));
}

function TemplateForm({
    template,
    onReload,
}: {
    template: MailTemplateDetail;
    onReload: () => void;
}) {
    const isNew = template.templateCode === "";
    const code = isNew ? null : template.templateCode;
    const campaign = template.type === "CAMPAIGN";
    const router = useRouter();
    const { showToast } = useToast();
    const [name, setName] = useState(template.templateName);
    const [variables, setVariables] = useState(template.variables);
    const [subject, setSubject] = useState<string | null>(null);
    const [bodyHtml, setBodyHtml] = useState<string | null>(null);
    // 에디터가 처음 알려 준 값(정리된 모양)을 "저장된 내용"의 기준으로 삼는다
    const [saved, setSaved] = useState<{
        subject?: string;
        bodyHtml?: string;
        name: string;
        variables: string;
    }>(() => ({
        name: template.templateName,
        variables: JSON.stringify(toInputs(template.variables)),
    }));
    const [version, setVersion] = useState(template.version);
    const [conflict, setConflict] = useState(false);
    const [previewOpen, setPreviewOpen] = useState(false);
    const [deleteOpen, setDeleteOpen] = useState(false);
    const [values, setValues] = useState<Record<string, string>>({});
    const save = useAsyncAction();
    const test = useAsyncAction();

    const inputs = toInputs(variables);
    // 치환문자가 바뀌면 에디터를 새로 만들어 목록과 조각 이름을 맞춘다
    const signature = JSON.stringify(inputs);
    const draft: MailTemplateDraft | null =
        subject !== null && bodyHtml !== null
            ? {
                  subject,
                  bodyHtml,
                  ...(campaign && {
                      templateName: name,
                      variables: inputs,
                  }),
              }
            : null;
    const dirty =
        draft !== null &&
        (subject !== saved.subject ||
            bodyHtml !== saved.bodyHtml ||
            name !== saved.name ||
            signature !== saved.variables);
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

    async function handleSave() {
        if (!draft) {
            return;
        }
        // 지운 치환문자가 글에 남아 있으면 이름으로 알려 준다
        const removed = template.variables.find(
            (old) =>
                !variables.some((v) => v.key === old.key) &&
                `${draft.subject}${draft.bodyHtml}`.includes(`{${old.key}}`),
        );
        if (removed) {
            showToast({
                variant: "error",
                message: `지운 치환문자 "${removed.label}"를 아직 쓰고 있어요`,
            });
            return;
        }
        try {
            const result = await save.run(() =>
                code
                    ? saveMailTemplate(code, { ...draft, version })
                    : createMailTemplate(draft),
            );
            if (!result) {
                return;
            }
            setVersion(result.version);
            setSaved({
                subject: draft.subject,
                bodyHtml: draft.bodyHtml,
                name,
                variables: signature,
            });
            showToast({ variant: "success", message: "템플릿을 저장했어요" });
            if (!code) {
                router.replace(`${BACK.href}/${result.templateCode}`);
            }
        } catch (err) {
            if (
                err instanceof ApiError &&
                err.code === "MAIL_TEMPLATE_CHANGED"
            ) {
                setConflict(true);
            }
            showToast({
                variant: "error",
                message: messageOf(err, "저장하지 못했어요"),
            });
        }
    }

    async function handleTestSend() {
        if (!draft) {
            return;
        }
        try {
            const result = await test.run(() =>
                testSendMail(code, { ...draft, values }),
            );
            if (!result) {
                return;
            }
            showToast(
                result.sent
                    ? {
                          variant: "success",
                          message: "내 메일로 테스트 메일을 보냈어요",
                      }
                    : {
                          variant: "error",
                          message:
                              "보내지 못했어요. 발송 이력에서 이유를 확인해 주세요",
                      },
            );
        } catch (err) {
            showToast({
                variant: "error",
                message: messageOf(err, "보내지 못했어요"),
            });
        }
    }

    async function handleDelete() {
        await deleteMailTemplate(template.templateCode);
        showToast({ variant: "success", message: "템플릿을 삭제했어요" });
        router.replace(BACK.href);
    }

    const testButton = (label: string) => (
        <Button
            variant="outline"
            size="medium"
            disabled={!draft}
            loading={test.pending}
            onClick={handleTestSend}
        >
            {label}
        </Button>
    );
    const saveButton = (
        <Button
            size="medium"
            disabled={!draft}
            loading={save.pending}
            onClick={handleSave}
        >
            저장
        </Button>
    );
    const canDelete = campaign && !isNew;
    const deleteButton = (label: string) => (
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
            title={template.templateName || "템플릿 만들기"}
            back={BACK}
            onMobilePreview={() => setPreviewOpen(true)}
            actions={
                <>
                    {canDelete && deleteButton("삭제")}
                    <Button
                        variant="outline"
                        size="medium"
                        disabled={!draft}
                        onClick={() => setPreviewOpen(true)}
                    >
                        미리보기
                    </Button>
                    {testButton("나에게 테스트 발송")}
                    {saveButton}
                </>
            }
            mobileBottom={
                <>
                    {canDelete && deleteButton("템플릿 삭제")}
                    <div className="grid grid-cols-2 gap-2">
                        {testButton("테스트 발송")}
                        {saveButton}
                    </div>
                </>
            }
        >
            {conflict && (
                <NoticeBox
                    variant="warn"
                    title="다른 운영자가 먼저 고쳤어요"
                    description="다시 불러오면 지금 고친 내용은 사라져요."
                    action={
                        <Button
                            variant="warning"
                            size="medium"
                            onClick={onReload}
                        >
                            다시 불러오기
                        </Button>
                    }
                />
            )}
            <div
                className={
                    campaign
                        ? "flex flex-col gap-4 lg:flex-row lg:items-start"
                        : "mx-auto flex w-full max-w-200 flex-col gap-4"
                }
            >
                {campaign && (
                    <section
                        aria-label="템플릿 정보"
                        className="flex flex-col gap-3 rounded-xl border border-border-default p-4 md:p-5 lg:w-85 lg:shrink-0"
                    >
                        <h2 className="text-subheading font-bold">
                            템플릿 정보
                        </h2>
                        <TextField
                            label="템플릿 이름"
                            maxLength={100}
                            value={name}
                            onChange={(event) => setName(event.target.value)}
                        />
                        <VariablePanel
                            variables={variables}
                            nextNo={template.nextVariableNo}
                            onChange={setVariables}
                        />
                    </section>
                )}
                <div className="flex min-w-0 flex-1 flex-col gap-4">
                    <VariableLineEditor
                        key={`subject-${signature}`}
                        label="제목"
                        initialText={subject ?? template.subject}
                        variables={variables.filter((v) => v.subjectAllowed)}
                        onChange={handleSubject}
                    />
                    <RichTextEditor
                        key={`body-${signature}`}
                        label="본문"
                        initialHtml={bodyHtml ?? template.bodyHtml}
                        variables={variables}
                        onChange={handleBody}
                    />
                    <p className="text-caption text-text-tertiary">
                        파란 조각이 치환문자예요. 보낼 때 실제 값으로 바뀌어요.
                        글을 쓰다가 {"{"} 를 입력해도 목록이 열려요.
                    </p>
                </div>
            </div>
            {previewOpen && draft && (
                <MailPreviewDialog
                    requestKey={JSON.stringify([draft, values])}
                    load={() => previewMail(code, { ...draft, values })}
                    editable={variables.filter((v) => v.subjectAllowed)}
                    values={values}
                    onValuesChange={setValues}
                    onClose={() => setPreviewOpen(false)}
                    onTestSend={handleTestSend}
                    sending={test.pending}
                />
            )}
            <ConfirmDialog
                open={deleteOpen}
                onClose={() => setDeleteOpen(false)}
                title={`${template.templateName} 템플릿을 삭제할까요?`}
                confirmLabel="삭제하기"
                onConfirm={handleDelete}
                errorMessage="삭제하지 못했어요"
            >
                <p className="text-body-sm text-text-secondary">
                    새 캠페인에서 고를 수 없게 돼요. 이미 만든 캠페인과 발송
                    이력은 그대로 남아요.
                </p>
            </ConfirmDialog>
            <UnsavedGuard dirty={dirty} />
        </MailDetailFrame>
    );
}
