"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { ApiError } from "@/lib/api/client";
import { registerOwner, reissuePasswordSetupLink } from "@/lib/api/adminOwner";
import type { OwnerPasswordSetupLinkResult } from "@/types/adminOwner";

interface OwnerRegisterDialogProps {
    open: boolean;
    onClose: () => void;
    /** 대화상자가 닫힐 때마다 목록을 다시 불러오도록 알린다(등록됐을 수 있어서다). */
    onRegistered: () => void;
}

type View = "form" | "sent" | "failed";

function messageOf(err: unknown, fallback: string): string {
    return err instanceof ApiError ? err.message : fallback;
}

/**
 * 사장님 등록 대화상자 (D4·D9). 등록 → 메일 발송 결과(성공·실패)까지 한 대화상자 안에서 보여준다.
 * 실패하면 계정은 이미 만들어진 상태라 "링크 다시 보내기"로 재시도한다.
 */
export function OwnerRegisterDialog({
    open,
    onClose,
    onRegistered,
}: OwnerRegisterDialogProps) {
    const [view, setView] = useState<View>("form");
    const [email, setEmail] = useState("");
    const [userName, setUserName] = useState("");
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [result, setResult] = useState<OwnerPasswordSetupLinkResult | null>(
        null,
    );
    const [registeredEmail, setRegisteredEmail] = useState("");

    function handleClose() {
        onClose();
        // 바텀시트·대화상자는 닫힘 애니메이션이 없어 바로 초기화해도 보기엔 문제없다
        setView("form");
        setEmail("");
        setUserName("");
        setError(null);
        setResult(null);
        setRegisteredEmail("");
        onRegistered();
    }

    async function handleSubmit() {
        if (!email.trim() || !userName.trim()) {
            setError("이메일과 이름을 모두 입력해 주세요");
            return;
        }
        setSubmitting(true);
        setError(null);
        try {
            const response = await registerOwner({
                email: email.trim(),
                userName: userName.trim(),
            });
            setResult(response);
            setRegisteredEmail(email.trim());
            setView(response.mailSent ? "sent" : "failed");
        } catch (err) {
            setError(messageOf(err, "등록하지 못했어요"));
        } finally {
            setSubmitting(false);
        }
    }

    async function handleResend() {
        if (!result) {
            return;
        }
        setSubmitting(true);
        setError(null);
        try {
            const response = await reissuePasswordSetupLink(result.userId);
            setResult(response);
            setView(response.mailSent ? "sent" : "failed");
        } catch (err) {
            setError(messageOf(err, "다시 보내지 못했어요"));
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <Dialog
            open={open}
            onClose={handleClose}
            closeDisabled={submitting}
            title={view === "form" ? "사장님 등록" : "사장님을 등록했어요"}
        >
            {view === "form" && (
                <>
                    <TextField
                        label="이메일"
                        type="email"
                        value={email}
                        onChange={(event) => setEmail(event.target.value)}
                    />
                    <TextField
                        label="이름"
                        value={userName}
                        onChange={(event) => setUserName(event.target.value)}
                    />
                    <p className="rounded-md bg-primary-surface px-4 py-3 text-label text-text-secondary">
                        등록하면 이 이메일로 비밀번호 설정 링크를 보내요. 링크는
                        1시간 동안 한 번만 쓸 수 있어요.
                    </p>
                    {error && (
                        <p
                            role="alert"
                            className="text-caption text-danger-text"
                        >
                            {error}
                        </p>
                    )}
                    <div className="mt-1 flex gap-2">
                        <Button
                            variant="secondary"
                            size="large"
                            className="flex-1 md:flex-initial"
                            onClick={handleClose}
                            disabled={submitting}
                        >
                            취소
                        </Button>
                        <Button
                            variant="primary"
                            size="large"
                            className="flex-1 md:flex-initial"
                            onClick={handleSubmit}
                            disabled={submitting}
                        >
                            {submitting
                                ? "등록하는 중"
                                : "등록하고 메일 보내기"}
                        </Button>
                    </div>
                </>
            )}
            {view !== "form" && result && (
                <>
                    <dl className="grid grid-cols-[88px_1fr] gap-x-3 gap-y-2 text-body-sm">
                        <dt className="text-text-tertiary">이름</dt>
                        <dd className="text-text-primary">{result.userName}</dd>
                        <dt className="text-text-tertiary">이메일</dt>
                        <dd className="text-text-primary">{registeredEmail}</dd>
                    </dl>
                    {view === "sent" ? (
                        <p
                            role="status"
                            className="rounded-md bg-success-surface px-4 py-3 text-label text-success"
                        >
                            비밀번호 설정 메일을 보냈어요. 사장님이 1시간 안에
                            링크로 비밀번호를 정하면 로그인할 수 있어요.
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
                    {error && (
                        <p
                            role="alert"
                            className="text-caption text-danger-text"
                        >
                            {error}
                        </p>
                    )}
                    <div className="mt-1 flex gap-2">
                        {view === "sent" ? (
                            <Button
                                variant="primary"
                                size="large"
                                className="flex-1 md:flex-initial"
                                onClick={handleClose}
                                disabled={submitting}
                            >
                                확인
                            </Button>
                        ) : (
                            <>
                                <Button
                                    variant="secondary"
                                    size="large"
                                    className="flex-1 md:flex-initial"
                                    onClick={handleClose}
                                    disabled={submitting}
                                >
                                    닫기
                                </Button>
                                <Button
                                    variant="primary"
                                    size="large"
                                    className="flex-1 md:flex-initial"
                                    onClick={handleResend}
                                    disabled={submitting}
                                >
                                    {submitting
                                        ? "보내는 중"
                                        : "링크 다시 보내기"}
                                </Button>
                            </>
                        )}
                    </div>
                </>
            )}
        </Dialog>
    );
}
