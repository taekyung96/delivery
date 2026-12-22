"use client";

import { useEffect, useState, type FormEvent } from "react";
import { AuthCard } from "@/components/layout/AuthCard";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { PasswordRuleChecklist } from "@/components/common/PasswordRuleChecklist";
import { PageLoading } from "@/components/common/PageLoading";
import { SuccessIcon } from "@/components/common/SuccessIcon";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { completePasswordSetup, fetchPasswordSetupInfo } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { formatHourMinute } from "@/lib/utils/formatDateTime";
import { satisfiesPasswordComplexity } from "@/lib/utils/passwordPolicy";
import type { PasswordSetupInfo } from "@/types/auth";

interface PasswordSetupFormProps {
    /** 쿼리스트링 ?token=… 값. 없으면 바로 만료 화면을 보여준다. */
    token: string;
    /** 만든 계정의 역할. 로고 옆 이름·안내 문구·로그인 주소가 달라진다. */
    audience: "owner" | "admin";
}

const AUDIENCE = {
    owner: {
        roleLabel: "사장님",
        loginPath: LOGIN_PATH.OWNER,
        askAgain: "운영자에게",
    },
    admin: {
        roleLabel: "운영자",
        loginPath: LOGIN_PATH.ADMIN,
        askAgain: "마스터 운영자에게",
    },
};

type Stage = "loading" | "expired" | "form" | "done";

/**
 * 비밀번호 설정 화면 (O8). 운영자가 보낸 설정 링크(1회용, 1시간)로 들어와 처음 비밀번호를 정한다.
 * 링크가 없거나 만료·사용·잘못됐으면 만료 화면(O8-2)을 보여준다. 로그인 여부와 무관한 공개 화면이다.
 */
export function PasswordSetupForm({ token, audience }: PasswordSetupFormProps) {
    const { roleLabel, loginPath, askAgain } = AUDIENCE[audience];
    // 토큰이 아예 없으면 이펙트에서 곧바로 상태를 바꾸는 대신 초기값 자체를 만료로 둔다
    const [stage, setStage] = useState<Stage>(token ? "loading" : "expired");
    const [info, setInfo] = useState<PasswordSetupInfo | null>(null);
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [serverError, setServerError] = useState<string | null>(null);
    const { run, pending } = useAsyncAction();

    useEffect(() => {
        let active = true;
        if (!token) {
            return;
        }
        fetchPasswordSetupInfo(token)
            .then((result) => {
                if (active) {
                    setInfo(result);
                    setStage("form");
                }
            })
            .catch(() => {
                if (active) {
                    setStage("expired");
                }
            });
        return () => {
            active = false;
        };
    }, [token]);

    const complexityOk = satisfiesPasswordComplexity(newPassword);
    const confirmMatches =
        confirmPassword.length > 0 && confirmPassword === newPassword;
    const canSubmit = complexityOk && confirmMatches;

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setServerError(null);
        try {
            const result = await run(() =>
                completePasswordSetup({ token, newPassword }),
            );
            if (!result) {
                return;
            }
            setStage("done");
        } catch (e) {
            if (e instanceof ApiError && e.code === "INVALID_SETUP_TOKEN") {
                setStage("expired");
                return;
            }
            setServerError(
                e instanceof ApiError
                    ? e.message
                    : "비밀번호를 정하지 못했어요. 잠시 후 다시 시도해 주세요",
            );
        }
    }

    if (stage === "loading") {
        return (
            <AuthCard>
                <PageLoading message="확인하고 있어요" />
            </AuthCard>
        );
    }

    if (stage === "expired") {
        return (
            <AuthCard>
                <div className="mb-2 flex flex-col gap-1">
                    <div className="flex items-center gap-2">
                        <Logo />
                        <span className="text-label text-text-secondary">
                            {roleLabel}
                        </span>
                    </div>
                    <h1 className="text-title-2 font-bold text-text-primary">
                        링크가 만료됐어요
                    </h1>
                    <p className="text-body-sm text-text-secondary">
                        비밀번호 설정 링크는 받은 뒤 1시간 동안 한 번만 쓸 수
                        있어요. {askAgain} 링크를 다시 보내 달라고 요청해
                        주세요.
                    </p>
                </div>
                <Button
                    variant="outline"
                    className="mt-2"
                    onClick={() => window.location.replace(loginPath)}
                >
                    로그인 화면으로
                </Button>
            </AuthCard>
        );
    }

    if (stage === "done") {
        return (
            <AuthCard>
                <div className="mb-2 flex items-center gap-2">
                    <Logo />
                    <span className="text-label text-text-secondary">
                        {roleLabel}
                    </span>
                </div>
                <SuccessIcon />
                <div className="flex flex-col gap-2">
                    <h1 className="text-title-2 font-bold text-text-primary">
                        비밀번호를 정했어요
                    </h1>
                    <p className="text-body-sm text-text-secondary">
                        이제 이메일과 새 비밀번호로 로그인할 수 있어요.
                    </p>
                </div>
                <Button
                    className="mt-2"
                    onClick={() => window.location.replace(loginPath)}
                >
                    로그인하러 가기
                </Button>
            </AuthCard>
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
                        비밀번호를 정해 주세요
                    </h1>
                    <p className="text-body-sm text-text-secondary">
                        {info?.userName}, {roleLabel} 계정이 만들어졌어요.
                        로그인에 쓸 비밀번호를 정해 주세요.
                    </p>
                </div>
                <div className="flex flex-col gap-2">
                    <TextField
                        label="새 비밀번호"
                        type="password"
                        autoComplete="new-password"
                        value={newPassword}
                        onChange={(e) => setNewPassword(e.target.value)}
                        error={serverError ?? undefined}
                        required
                    />
                    <PasswordRuleChecklist
                        rules={[
                            {
                                label: "영문 대·소문자, 숫자, 특수문자 중 3종 8자 이상 (2종이면 10자 이상)",
                                satisfied: complexityOk,
                            },
                        ]}
                    />
                </div>
                <div className="flex flex-col gap-2">
                    <TextField
                        label="새 비밀번호 확인"
                        type="password"
                        autoComplete="new-password"
                        value={confirmPassword}
                        onChange={(e) => setConfirmPassword(e.target.value)}
                        required
                    />
                    <PasswordRuleChecklist
                        rules={[
                            {
                                label: "새 비밀번호와 같아요",
                                satisfied: confirmMatches,
                            },
                        ]}
                    />
                </div>
                <Button
                    type="submit"
                    className="mt-2"
                    loading={pending}
                    disabled={!canSubmit}
                >
                    비밀번호 정하기
                </Button>
                <p className="text-center text-caption text-text-tertiary">
                    이 링크는 {info ? formatHourMinute(info.expiresAt) : ""}
                    까지(1시간) 한 번만 쓸 수 있어요
                </p>
            </form>
        </AuthCard>
    );
}
