"use client";

import { useEffect, useState, type FormEvent } from "react";
import { AuthCard } from "@/components/layout/AuthCard";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { NoticeBox } from "@/components/common/NoticeBox";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { login, logout } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { passwordPathFor } from "@/lib/constants/authRoutes";
import { formatHourMinute } from "@/lib/utils/formatDateTime";
import { forgetClosedNotices } from "@/lib/utils/noticeHidden";
import type { UserRole } from "@/types/auth";

interface EmailLoginFormProps {
    /** 로고 옆에 보여줄 역할 이름 (예: "사장님") */
    roleLabel: string;
    title: string;
    expectedRole: UserRole;
    /** 로그인 성공 후 이동할 화면 */
    successPath: string;
    /** 다른 역할 계정으로 로그인했을 때 보여 줄 문구 */
    wrongRoleMessage: string;
    /** 있으면 "비밀번호를 잊으셨나요?" 링크를 보여주고, 누르면 이 안내 문구를 펼친다 */
    forgotPasswordHelp?: string;
}

/**
 * 사장님·운영자 이메일 로그인 폼. 다른 역할 계정으로 로그인하면 바로 로그아웃하고 안내한다.
 * 3번째 실패부터 남은 횟수, 5번째 실패로 잠기면 잠금 해제 시각, 정지된 계정이면 정지 안내를 보여준다(D2, O1-2, O1-3).
 * 로그인 직후 비밀번호 변경이 필요하면(passwordChangeReason) 첫 화면 대신 비밀번호 화면으로 보낸다(S2·S3).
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
    const [lockedUntil, setLockedUntil] = useState<Date | null>(null);
    const [suspended, setSuspended] = useState(false);
    const { run, pending } = useAsyncAction();
    const [showForgotHelp, setShowForgotHelp] = useState(false);

    // 잠금 해제 시각이 지나면 다시 시도해 보지 않아도 자동으로 입력·버튼을 활성화한다.
    // 이미 지난 시각이어도 setTimeout(0)으로 다음 틱에 풀어, 이펙트 본문에서 곧바로 상태를 바꾸지 않는다
    useEffect(() => {
        if (!lockedUntil) {
            return;
        }
        const remaining = Math.max(0, lockedUntil.getTime() - Date.now());
        const timer = setTimeout(() => setLockedUntil(null), remaining);
        return () => clearTimeout(timer);
    }, [lockedUntil]);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setError(null);
        setSuspended(false);
        try {
            const user = await run(() => login({ email, password }));
            if (!user) {
                return;
            }
            // 닫은 공지는 다음 로그인 때 다시 띄운다
            forgetClosedNotices();
            if (user.userRole !== expectedRole) {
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
            const destination = user.passwordChangeReason
                ? passwordPathFor(successPath)
                : successPath;
            window.location.replace(destination);
        } catch (e) {
            if (e instanceof ApiError) {
                if (e.code === "LOGIN_LOCKED") {
                    const until = e.details?.lockedUntil;
                    setLockedUntil(
                        typeof until === "string"
                            ? new Date(until)
                            : new Date(),
                    );
                    setPassword("");
                    return;
                }
                if (e.code === "ACCOUNT_SUSPENDED") {
                    setSuspended(true);
                    return;
                }
                if (e.code === "LOGIN_FAILED") {
                    const failureCount = e.details?.failureCount;
                    setError(
                        typeof failureCount === "number"
                            ? `비밀번호가 ${failureCount}번 틀렸어요. 5번 틀리면 30분 동안 로그인할 수 없어요`
                            : e.message,
                    );
                    return;
                }
                setError(e.message);
            } else {
                setError("로그인하지 못했어요. 잠시 후 다시 시도해 주세요");
            }
        }
    }

    return (
        <AuthCard>
            <form onSubmit={handleSubmit} noValidate className="contents">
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
                    error={
                        lockedUntil || suspended
                            ? undefined
                            : (error ?? undefined)
                    }
                    disabled={!!lockedUntil}
                    className="disabled:bg-bg-subtle"
                    required
                />
                {lockedUntil && (
                    <NoticeBox
                        variant="warn"
                        title="로그인이 잠시 잠겼어요"
                        description={`비밀번호를 5번 잘못 입력해서 30분 동안 로그인할 수 없어요. ${formatHourMinute(lockedUntil.toISOString())} 이후에 다시 시도해 주세요.`}
                    />
                )}
                {suspended && (
                    <NoticeBox
                        variant="warn"
                        title="이용이 정지된 계정이에요"
                        description="이 계정으로는 로그인할 수 없어요. 자세한 내용은 운영자에게 문의해 주세요."
                    />
                )}
                <Button
                    type="submit"
                    className="mt-2"
                    loading={pending}
                    disabled={!email || !password || !!lockedUntil}
                >
                    로그인
                </Button>
                {forgotPasswordHelp && (
                    <>
                        <button
                            type="button"
                            onClick={() => setShowForgotHelp((prev) => !prev)}
                            className="inline-flex min-h-11 items-center justify-center self-center text-label text-text-secondary underline"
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
        </AuthCard>
    );
}
