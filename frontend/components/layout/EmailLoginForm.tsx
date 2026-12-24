"use client";

import {
    useEffect,
    useState,
    useSyncExternalStore,
    type FormEvent,
} from "react";
import { AdminIpBlocked } from "@/components/layout/AdminIpBlocked";
import { AuthCard } from "@/components/layout/AuthCard";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import {
    OtpLoginSteps,
    type OtpLoginStep,
} from "@/components/layout/OtpLoginSteps";
import { NoticeBox } from "@/components/common/NoticeBox";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { login, logout, setupLoginOtp } from "@/lib/api/auth";
import { ApiError, blockedIpOf } from "@/lib/api/client";
import { passwordPathFor } from "@/lib/constants/authRoutes";
import { formatHourMinute } from "@/lib/utils/formatDateTime";
import {
    formatIdleDuration,
    readIdleNotice,
    returnPathOf,
    type IdleNotice,
} from "@/lib/utils/idleLogout";
import { forgetClosedNotices } from "@/lib/utils/noticeHidden";
import type { AuthUser, UserRole } from "@/types/auth";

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

/** 주소와 저장값은 화면이 떠 있는 동안 바뀌지 않아 구독하지 않는다. */
const subscribeNothing = () => () => {};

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
    const [otpStep, setOtpStep] = useState<OtpLoginStep | null>(null);
    const [lockedByCode, setLockedByCode] = useState(false);
    const [otpExpired, setOtpExpired] = useState(false);
    const [blockedIp, setBlockedIp] = useState<string | null>(null);
    // 자동 로그아웃(?reason=idle)은 운영자만 있다
    const idleText = useSyncExternalStore(
        subscribeNothing,
        () => (expectedRole === "ADMIN" ? readIdleNotice() : null),
        () => null,
    );
    const idle = idleText ? (JSON.parse(idleText) as IdleNotice) : null;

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

    /** 로그인이 끝난 뒤의 역할 확인과 화면 이동. */
    async function finishLogin(user: AuthUser) {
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
            : idle
              ? returnPathOf(idle, successPath)
              : successPath;
        window.location.replace(destination);
    }

    function showLock(e: ApiError) {
        const until = e.details?.lockedUntil;
        setLockedUntil(
            typeof until === "string" ? new Date(until) : new Date(),
        );
        setPassword("");
    }

    /** 2차 인증 중 잠기거나 시간이 지나면 로그인 처음으로 돌아간다. */
    function handleOtpFatal(e: ApiError): boolean {
        if (e.code === "LOGIN_LOCKED") {
            setLockedByCode(true);
            showLock(e);
        } else if (e.code === "OTP_SESSION_EXPIRED") {
            setOtpExpired(true);
        } else if (e.code === "IP_NOT_ALLOWED") {
            setBlockedIp(blockedIpOf(e.details));
        } else {
            return false;
        }
        setOtpStep(null);
        return true;
    }

    async function submitPassword() {
        const response = await login({ email, password });
        if (!response.otpStep) {
            if (response.user) {
                await finishLogin(response.user);
            }
            return;
        }
        setPassword("");
        // 2차 인증은 운영자만 받는다 — 다른 로그인 화면에서는 코드 단계로 넘어가지 않는다
        if (expectedRole !== "ADMIN") {
            setError(wrongRoleMessage);
            return;
        }
        setOtpStep(
            response.otpStep === "SETUP"
                ? { kind: "setup", setup: await setupLoginOtp() }
                : { kind: "code" },
        );
    }

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setError(null);
        setSuspended(false);
        setLockedByCode(false);
        setOtpExpired(false);
        try {
            await run(submitPassword);
        } catch (e) {
            if (e instanceof ApiError) {
                if (e.code === "LOGIN_LOCKED") {
                    showLock(e);
                    return;
                }
                if (e.code === "IP_NOT_ALLOWED") {
                    setBlockedIp(blockedIpOf(e.details));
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

    // 다시 확인하면 로그인부터 한다
    if (blockedIp !== null) {
        return (
            <AdminIpBlocked
                clientIp={blockedIp}
                onRetry={() => setBlockedIp(null)}
            />
        );
    }
    if (otpStep) {
        return (
            <OtpLoginSteps
                roleLabel={roleLabel}
                initialStep={otpStep}
                onDone={finishLogin}
                onFatal={handleOtpFatal}
            />
        );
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
                {idle && (
                    <NoticeBox
                        variant="info"
                        title={`${idle.minutes ? `${formatIdleDuration(idle.minutes)} 동안` : "오랫동안"} 사용하지 않아 로그아웃했어요`}
                        description="다시 로그인하면 보던 화면으로 돌아가요."
                    />
                )}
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
                        description={`${lockedByCode ? "비밀번호나 인증 코드를" : "비밀번호를"} 5번 잘못 입력해서 30분 동안 로그인할 수 없어요. ${formatHourMinute(lockedUntil.toISOString())} 이후에 다시 시도해 주세요.`}
                    />
                )}
                {otpExpired && (
                    <NoticeBox
                        variant="warn"
                        title="시간이 지났어요"
                        description="2차 인증을 마치지 못했어요. 다시 로그인해 주세요."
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
