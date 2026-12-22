"use client";

import { useMemo, useState } from "react";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PageLoading } from "@/components/common/PageLoading";
import { RichTextEditor } from "@/components/common/RichTextEditor";
import { useToast, useToastBottomOffset } from "@/components/common/Toast";
import { VariableLineEditor } from "@/components/common/VariableLineEditor";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useLoad } from "@/hooks/useLoad";
import { useUnsavedGuard } from "@/hooks/useUnsavedGuard";
import {
    fetchMailTemplate,
    saveMailTemplate,
    testSendMail,
} from "@/lib/api/adminMail";
import { ApiError, messageOf } from "@/lib/api/client";
import type { MailDraft, MailTemplateDetail } from "@/types/adminMail";
import { MailPreviewDialog } from "./MailPreviewDialog";

const BACK = { href: "/admin/mail/templates", label: "템플릿 목록으로" };

/** 템플릿을 불러와 수정 화면을 그린다. 다시 불러오면 편집 상태를 새로 만든다. */
export function TemplateEditPage({ templateCode }: { templateCode: string }) {
    const { data, loadCount, loading, error, reload } = useLoad(
        templateCode,
        () => fetchMailTemplate(templateCode),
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

function TemplateForm({
    template,
    onReload,
}: {
    template: MailTemplateDetail;
    onReload: () => void;
}) {
    const { templateCode, templateName, variables } = template;
    const { showToast } = useToast();
    const [subject, setSubject] = useState<string | null>(null);
    const [bodyHtml, setBodyHtml] = useState<string | null>(null);
    // 에디터가 처음 알려 준 값(정리된 모양)을 "저장된 내용"의 기준으로 삼는다
    const [saved, setSaved] = useState<Partial<MailDraft>>({});
    const [version, setVersion] = useState(template.version);
    const [conflict, setConflict] = useState(false);
    const [previewOpen, setPreviewOpen] = useState(false);
    const [values, setValues] = useState<Record<string, string>>(() =>
        Object.fromEntries(
            variables
                .filter((v) => v.subjectAllowed)
                .map((v) => [v.key, v.sample]),
        ),
    );
    const save = useAsyncAction();
    const test = useAsyncAction();

    const draft =
        subject !== null && bodyHtml !== null ? { subject, bodyHtml } : null;
    const dirty =
        draft !== null &&
        (draft.subject !== saved.subject || draft.bodyHtml !== saved.bodyHtml);
    useUnsavedGuard(dirty);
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
        try {
            const result = await save.run(() =>
                saveMailTemplate(templateCode, { ...draft, version }),
            );
            if (!result) {
                return;
            }
            setVersion(result.version);
            setSaved(draft);
            showToast({ variant: "success", message: "템플릿을 저장했어요" });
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
                testSendMail(templateCode, { ...draft, values }),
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

    // 매 렌더 새 객체면 위쪽 바 갱신이 무한 반복된다
    const previewAction = useMemo(
        () => (
            <button
                type="button"
                onClick={() => setPreviewOpen(true)}
                className="flex h-11 shrink-0 items-center rounded-md px-4 text-label font-bold text-primary"
            >
                미리보기
            </button>
        ),
        [],
    );
    useMobileTopBar({
        title: templateName,
        backHref: BACK.href,
        action: previewAction,
    });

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

    return (
        <>
            <PageHeader
                title={templateName}
                back={BACK}
                actions={
                    <div className="flex gap-2">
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
                    </div>
                }
            />
            <PageBody>
                <div className="mx-auto flex w-full max-w-200 flex-col gap-4 pb-20 md:pb-0">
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
                    <VariableLineEditor
                        label="제목"
                        initialText={template.subject}
                        variables={variables.filter((v) => v.subjectAllowed)}
                        onChange={handleSubject}
                    />
                    <RichTextEditor
                        label="본문"
                        initialHtml={template.bodyHtml}
                        variables={variables}
                        onChange={handleBody}
                    />
                    <p className="text-caption text-text-tertiary">
                        파란 조각이 치환문자예요. 보낼 때 실제 값으로 바뀌어요.
                        글을 쓰다가 {"{"} 를 입력해도 목록이 열려요.
                    </p>
                </div>
            </PageBody>
            <div className="fixed inset-x-0 bottom-0 z-10 grid grid-cols-2 gap-2 border-t border-border-default bg-white p-4 md:hidden">
                {testButton("테스트 발송")}
                {saveButton}
            </div>
            {previewOpen && draft && (
                <MailPreviewDialog
                    templateCode={templateCode}
                    draft={draft}
                    variables={variables}
                    values={values}
                    onValuesChange={setValues}
                    onClose={() => setPreviewOpen(false)}
                    onTestSend={handleTestSend}
                    sending={test.pending}
                />
            )}
        </>
    );
}
