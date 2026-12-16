"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { TextField } from "@/components/common/TextField";
import { login, logout } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import type { MemberRole } from "@/types/auth";

interface EmailLoginFormProps {
    /** 로고 옆에 보여줄 역할 이름 (예: "사장님") */
    roleLabel: string;
    title: string;
    expectedRole: MemberRole;
    /** 로그인 성공 후 이동할 화면 */
    successPath: string;
    /** 다른 역할 계정으로 로그인했을 때 보여 줄 문구 */
    wrongRoleMessage: string;
    /** 있으면 "비밀번호를 잊으셨나요?" 링크를 보여주고, 누르면 이 안내 문구를 펼친다 */
    forgotPasswordHelp?: string;
}

/**
 * 사장님·운영자 이메일 로그인 폼. 다른 역할 계정으로 로그인하면 바로 로그아웃하고 안내한다.
 * 모든 오류 문구(로그인 실패·다른 역할·네트워크 오류)는 비밀번호 입력창 아래에 보여 준다.
 */
export function EmailLoginForm({
    roleLabel,
    title,
    expectedRole,
    successPath,
    wrongRoleMessage,
    forgotPasswordHelp,
}: EmailLoginFormProps) {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);
    const [showForgotHelp, setShowForgotHelp] = useState(false);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setSubmitting(true);
        setError(null);
        try {
            const member = await login({ email, password });
            if (member.role !== expectedRole) {
                try {
                    await logout();
                } catch {
                    // 무시: 로그아웃이 실패해도 아래 안내 문구는 그대로 보여 준다
                }
                setPassword("");
                setError(wrongRoleMessage);
                return;
            }
            // cacheComponents가 보존하는 입력값을 지우도록 로그인 경계를 넘을 때는 하드 이동한다
            window.location.replace(successPath);
        } catch (e) {
            setError(
                e instanceof ApiError
                    ? e.message
                    : "로그인하지 못했어요. 잠시 후 다시 시도해 주세요",
            );
        } finally {
            setSubmitting(false);
        }
    }

    return (
        <main className="flex flex-1 items-center justify-center bg-bg-subtle p-6">
            <form
                onSubmit={handleSubmit}
                noValidate
                className="flex w-full max-w-100 flex-col gap-4 rounded-3xl border border-border-default bg-white p-6 sm:p-10"
            >
                <div className="mb-2 flex flex-col gap-1">
                    <div className="flex items-center gap-2">
                        <Logo />
                        <span className="text-label text-text-secondary">
                            {roleLabel}
                        </span>
                    </div>
                    <h1 className="text-title-2 font-bold text-text-primary">
                        {title}
                    </h1>
                </div>
                <TextField
                    label="이메일"
                    type="email"
                    autoComplete="username"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    required
                />
                <TextField
                    label="비밀번호"
                    type="password"
                    autoComplete="current-password"
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    error={error ?? undefined}
                    required
                />
                <Button
                    type="submit"
                    className="mt-2"
                    disabled={submitting || !email || !password}
                >
                    {submitting ? "로그인 중" : "로그인"}
                </Button>
                {forgotPasswordHelp && (
                    <>
                        <button
                            type="button"
                            onClick={() => setShowForgotHelp((prev) => !prev)}
                            className="inline-flex min-h-11 items-center justify-center self-center text-label text-text-secondary underline-offset-2 hover:underline"
                        >
                            비밀번호를 잊으셨나요?
                        </button>
                        {showForgotHelp && (
                            <p
                                role="status"
                                className="text-center text-label text-text-secondary"
                            >
                                {forgotPasswordHelp}
                            </p>
                        )}
                    </>
                )}
            </form>
        </main>
    );
}
