"use client";

import { useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { InfoList } from "@/components/common/InfoList";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";
import type { OwnerPasswordSetupLinkResult } from "@/types/adminOwner";

interface InviteDialogProps {
    open: boolean;
    onClose: () => void;
    /** 대화상자가 닫힐 때마다 목록을 다시 불러오도록 알린다(등록됐을 수 있어서다). */
    onRegistered: () => void;
    title: string;
    doneTitle: string;
    /** 이름 칸을 이메일 칸보다 먼저 둔다. */
    nameFirst?: boolean;
    /** 이름·이메일 아래의 추가 입력칸. */
    children?: ReactNode;
    notice: string;
    sentText: string;
    /** 비어 있는 값이 있으면 알릴 문구를 돌려준다. */
    validate: (userName: string, email: string) => string | null;
    register: (
        userName: string,
        email: string,
    ) => Promise<OwnerPasswordSetupLinkResult>;
    resend: (userId: number) => Promise<OwnerPasswordSetupLinkResult>;
}

/**
 * 계정 등록 대화상자. 등록 → 메일 발송 결과(성공·실패)까지 한 대화상자 안에서 보여준다.
 * 실패하면 계정은 이미 만들어진 상태라 "링크 다시 보내기"로 재시도한다.
 * 닫을 때 입력값이 남지 않도록 쓰는 쪽에서 열 때만 마운트한다.
 */
export function InviteDialog({
    open,
    onClose,
    onRegistered,
    title,
    doneTitle,
    nameFirst = false,
    children,
    notice,
    sentText,
    validate,
    register,
    resend,
}: InviteDialogProps) {
    const [email, setEmail] = useState("");
    const [userName, setUserName] = useState("");
    const { run, pending } = useAsyncAction();
    const [error, setError] = useState<string | null>(null);
    const [result, setResult] = useState<OwnerPasswordSetupLinkResult | null>(
        null,
    );

    function handleClose() {
        onClose();
        onRegistered();
    }

    async function send(
        request: () => Promise<OwnerPasswordSetupLinkResult>,
        failMessage: string,
    ) {
        setError(null);
        try {
            const response = await run(request);
            if (response) {
                setResult(response);
            }
        } catch (err) {
            setError(messageOf(err, failMessage));
        }
    }

    function handleSubmit() {
        const invalid = validate(userName.trim(), email.trim());
        if (invalid) {
            setError(invalid);
            return;
        }
        send(
            () => register(userName.trim(), email.trim()),
            "등록하지 못했어요",
        );
    }

    const emailField = (
        <TextField
            key="email"
            label="이메일"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
        />
    );
    const nameField = (
        <TextField
            key="name"
            label="이름"
            value={userName}
            onChange={(event) => setUserName(event.target.value)}
        />
    );
    const errorText = error && (
        <p role="alert" className="text-caption text-danger-text">
            {error}
        </p>
    );
    const buttonClass = "flex-1 md:flex-initial";

    return (
        <Dialog
            open={open}
            onClose={handleClose}
            closeDisabled={pending}
            title={result ? doneTitle : title}
        >
            {!result ? (
                <>
                    {nameFirst
                        ? [nameField, emailField]
                        : [emailField, nameField]}
                    {children}
                    <p className="rounded-md bg-primary-surface px-4 py-3 text-label text-text-secondary">
                        {notice}
                    </p>
                    {errorText}
                    <div className="mt-1 flex gap-2 md:justify-end">
                        <Button
                            variant="secondary"
                            size="medium"
                            className={buttonClass}
                            onClick={handleClose}
                            disabled={pending}
                        >
                            취소
                        </Button>
                        <Button
                            size="medium"
                            className={buttonClass}
                            onClick={handleSubmit}
                            loading={pending}
                        >
                            등록하고 메일 보내기
                        </Button>
                    </div>
                </>
            ) : (
                <>
                    <InfoList
                        rows={[
                            ["이름", result.userName],
                            ["이메일", email.trim()],
                        ]}
                    />
                    {result.mailSent ? (
                        <p
                            role="status"
                            className="rounded-md bg-success-surface px-4 py-3 text-label text-success"
                        >
                            {sentText}
                        </p>
                    ) : (
                        <p
                            role="alert"
                            className="rounded-md bg-warning-surface px-4 py-3 text-label text-warning-text"
                        >
                            메일을 보내지 못했어요. 계정은 만들어졌으니 잠시 후
                            링크를 다시 보내 주세요.
                        </p>
                    )}
                    {errorText}
                    <div className="mt-1 flex gap-2 md:justify-end">
                        {result.mailSent ? (
                            <Button
                                size="medium"
                                className={buttonClass}
                                onClick={handleClose}
                                disabled={pending}
                            >
                                확인
                            </Button>
                        ) : (
                            <>
                                <Button
                                    variant="secondary"
                                    size="medium"
                                    className={buttonClass}
                                    onClick={handleClose}
                                    disabled={pending}
                                >
                                    닫기
                                </Button>
                                <Button
                                    size="medium"
                                    className={buttonClass}
                                    onClick={() =>
                                        send(
                                            () => resend(result.userId),
                                            "다시 보내지 못했어요",
                                        )
                                    }
                                    loading={pending}
                                >
                                    링크 다시 보내기
                                </Button>
                            </>
                        )}
                    </div>
                </>
            )}
        </Dialog>
    );
}
