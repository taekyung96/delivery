"use client";

import { useState, type FormEvent } from "react";
import { AuthCard } from "@/components/layout/AuthCard";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { LogoutButton } from "@/components/layout/LogoutButton";
import { NoticeBox } from "@/components/common/NoticeBox";
import { PasswordRuleChecklist } from "@/components/common/PasswordRuleChecklist";
import { PageLoading } from "@/components/common/PageLoading";
import { SuccessIcon } from "@/components/common/SuccessIcon";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useRoleGuard } from "@/hooks/useRoleGuard";
import { changePassword } from "@/lib/api/auth";
import { ApiError } from "@/lib/api/client";
import { satisfiesPasswordComplexity } from "@/lib/utils/passwordPolicy";
import type { UserRole } from "@/types/auth";

interface PasswordChangeFormProps {
    roleLabel: string;
    expectedRole: UserRole;
    loginPath: string;
    /** "계속하기"를 누르면 이동할 첫 화면 */
    continuePath: string;
}

interface FieldErrors {
    current?: string;
    new?: string;
}

/**
 * 사장님·운영자 공통 비밀번호 변경 화면 (O7). 90일 경과(EXPIRED)·첫 로그인(INITIAL) 강제 변경과
 * 자발적 변경(사유 없음) 모두 이 화면을 쓴다. `(main)` 레이아웃 밖이라 사이드바가 없다.
 *
 * 비밀번호를 먼저 바꿔야 하는 계정이어도 이 화면 자체는 접근을 막으면 안 되므로, 로그인·역할만 확인하는
 * `useRoleGuard`를 그대로 쓴다(`usePasswordChangeGuard`는 `(main)` 레이아웃 전용).
 */
export function PasswordChangeForm({
    roleLabel,
    expectedRole,
    loginPath,
    continuePath,
}: PasswordChangeFormProps) {
    const { user } = useRoleGuard(expectedRole, loginPath);
    const [currentPassword, setCurrentPassword] = useState("");
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const { run, pending } = useAsyncAction();
    const [done, setDone] = useState(false);

    if (!user) {
        return <PageLoading message="로그인 상태를 확인하고 있어요" />;
    }

    if (done) {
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
                        비밀번호를 바꿨어요
                    </h1>
                    <p className="text-body-sm text-text-secondary">
                        다른 기기와 브라우저에서 로그인된 곳은 모두
                        로그아웃됐어요. 다음에는 새 비밀번호로 로그인해 주세요.
                    </p>
                </div>
                <Button
                    className="mt-2"
                    onClick={() => window.location.replace(continuePath)}
                >
                    계속하기
                </Button>
            </AuthCard>
        );
    }

    const complexityOk = satisfiesPasswordComplexity(newPassword);
    const differsFromCurrent =
        newPassword.length > 0 && newPassword !== currentPassword;
    const confirmMatches =
        confirmPassword.length > 0 && confirmPassword === newPassword;
    const canSubmit =
        complexityOk &&
        differsFromCurrent &&
        confirmMatches &&
        currentPassword.length > 0;

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        setFieldErrors({});
        try {
            const user = await run(() =>
                changePassword({ currentPassword, newPassword }),
            );
            if (!user) {
                return;
            }
            setDone(true);
        } catch (e) {
            if (e instanceof ApiError) {
                // 현재 비밀번호 불일치만 그 입력칸 아래에, 나머지(재사용·흔한 비밀번호·이메일 포함 등 서버 전용
                // 규칙 위반)는 서버 문구를 그대로 새 비밀번호 칸 아래에 보여준다
                if (e.code === "CURRENT_PASSWORD_MISMATCH") {
                    setFieldErrors({ current: e.message });
                } else {
                    setFieldErrors({ new: e.message });
                }
            } else {
                setFieldErrors({
                    new: "비밀번호를 바꾸지 못했어요. 잠시 후 다시 시도해 주세요",
                });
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
                        비밀번호를 바꿔 주세요
                    </h1>
                    {!user.passwordChangeReason && (
                        <p className="text-body-sm text-text-secondary">
                            바꾸면 다른 기기에서는 모두 로그아웃돼요.
                        </p>
                    )}
                </div>
                {user.passwordChangeReason === "EXPIRED" && (
                    <NoticeBox
                        variant="info"
                        title="비밀번호를 바꾼 지 90일이 지났어요"
                        description="새 비밀번호로 바꿔야 계속 쓸 수 있어요."
                    />
                )}
                {user.passwordChangeReason === "INITIAL" && (
                    <NoticeBox
                        variant="info"
                        title="처음 로그인했어요"
                        description="운영자가 정해 준 비밀번호를 내 비밀번호로 바꿔 주세요."
                    />
                )}
                <TextField
                    label="현재 비밀번호"
                    type="password"
                    autoComplete="current-password"
                    value={currentPassword}
                    onChange={(e) => setCurrentPassword(e.target.value)}
                    error={fieldErrors.current}
                    required
                />
                <div className="flex flex-col gap-2">
                    <TextField
                        label="새 비밀번호"
                        type="password"
                        autoComplete="new-password"
                        value={newPassword}
                        onChange={(e) => setNewPassword(e.target.value)}
                        error={fieldErrors.new}
                        required
                    />
                    <PasswordRuleChecklist
                        rules={[
                            {
                                label: "영문 대·소문자, 숫자, 특수문자 중 3종 8자 이상 (2종이면 10자 이상)",
                                satisfied: complexityOk,
                            },
                            {
                                label: "현재 비밀번호와 달라요",
                                satisfied: differsFromCurrent,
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
                    비밀번호 바꾸기
                </Button>
                <div className="flex justify-center">
                    {user.passwordChangeReason ? (
                        <LogoutButton variant="link" loginPath={loginPath} />
                    ) : (
                        <a
                            href={continuePath}
                            className="inline-flex min-h-11 items-center px-3 text-label text-text-secondary underline"
                        >
                            나중에 바꾸기
                        </a>
                    )}
                </div>
            </form>
        </AuthCard>
    );
}
