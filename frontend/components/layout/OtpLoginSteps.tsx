"use client";

import { useState, type FormEvent, type ReactNode } from "react";
import { AuthCard } from "@/components/layout/AuthCard";
import { Button } from "@/components/common/Button";
import { Logo } from "@/components/common/Logo";
import { OtpCodeInput } from "@/components/common/OtpCodeInput";
import { OtpRecoveryCodes } from "@/components/common/OtpRecoveryCodes";
import { OtpSetupForm } from "@/components/common/OtpSetupForm";
import { TextField } from "@/components/common/TextField";
import { useOtpSubmit } from "@/hooks/useOtpSubmit";
import {
    confirmLoginOtp,
    recoverOtp,
    setupLoginOtp,
    verifyOtp,
} from "@/lib/api/auth";
import type { ApiError } from "@/lib/api/client";
import type { AuthUser, OtpSetup } from "@/types/auth";

/** 비밀번호를 통과한 뒤의 화면 상태. */
export type OtpLoginStep =
    | { kind: "code" }
    | { kind: "recovery" }
    | { kind: "setup"; setup: OtpSetup }
    | { kind: "codes"; codes: string[]; user: AuthUser };

interface OtpLoginStepsProps {
    roleLabel: string;
    initialStep: OtpLoginStep;
    /** 로그인이 끝났을 때. */
    onDone: (user: AuthUser) => Promise<void> | void;
    /** 잠김·시간 만료처럼 로그인 처음으로 돌아가야 할 때. 처리했으면 true. */
    onFatal: (error: ApiError) => boolean;
}

function Heading({
    roleLabel,
    title,
    children,
}: {
    roleLabel: string;
    title: string;
    children: ReactNode;
}) {
    return (
        <>
            <div className="flex items-center gap-2">
                <Logo />
                <span className="text-label text-text-secondary">
                    {roleLabel}
                </span>
            </div>
            <div className="flex flex-col gap-1">
                <h1 className="text-title-2 font-bold text-text-primary">
                    {title}
                </h1>
                <p className="text-body-sm text-text-secondary">{children}</p>
            </div>
        </>
    );
}

function LinkButton({
    onClick,
    children,
}: {
    onClick: () => void;
    children: ReactNode;
}) {
    return (
        <button
            type="button"
            onClick={onClick}
            className="inline-flex min-h-11 items-center justify-center self-center text-label text-text-secondary underline"
        >
            {children}
        </button>
    );
}

/** 로그인의 2차 인증 단계(코드 → 복구 코드 → 연결 → 복구 코드 보기). 새로고침하면 로그인 처음부터다. */
export function OtpLoginSteps({
    roleLabel,
    initialStep,
    onDone,
    onFatal,
}: OtpLoginStepsProps) {
    const [step, setStep] = useState(initialStep);

    if (step.kind === "codes") {
        return (
            <AuthCard wide>
                <Heading
                    roleLabel={roleLabel}
                    title="복구 코드를 저장해 주세요"
                >
                    휴대폰을 잃어버렸을 때 이 코드로 로그인해요. 코드마다 한
                    번만 쓸 수 있고, 지금만 볼 수 있어요.
                </Heading>
                <OtpRecoveryCodes
                    codes={step.codes}
                    onDone={() => onDone(step.user)}
                />
            </AuthCard>
        );
    }
    if (step.kind === "setup") {
        return (
            <AuthCard wide>
                <Heading roleLabel={roleLabel} title="인증 앱을 연결해 주세요">
                    <span className="md:hidden">
                        아래 버튼을 누르면 이 휴대폰의 인증 앱이 열려요.
                    </span>
                    <span className="hidden md:inline">
                        휴대폰의 인증 앱(Google Authenticator 등)으로 QR 코드를
                        찍어 주세요.
                    </span>
                </Heading>
                <OtpSetupForm
                    setup={step.setup}
                    onConfirm={async (code) => {
                        const result = await confirmLoginOtp(code);
                        if (result.user) {
                            setStep({
                                kind: "codes",
                                codes: result.recoveryCodes,
                                user: result.user,
                            });
                        }
                    }}
                    onFatal={onFatal}
                />
            </AuthCard>
        );
    }
    if (step.kind === "recovery") {
        return (
            <RecoveryStep
                roleLabel={roleLabel}
                onRecovered={async () => {
                    const setup = await setupLoginOtp();
                    setStep({ kind: "setup", setup });
                }}
                onBack={() => setStep({ kind: "code" })}
                onFatal={onFatal}
            />
        );
    }
    return (
        <CodeStep
            roleLabel={roleLabel}
            onDone={onDone}
            onRecovery={() => setStep({ kind: "recovery" })}
            onFatal={onFatal}
        />
    );
}

function CodeStep({
    roleLabel,
    onDone,
    onRecovery,
    onFatal,
}: {
    roleLabel: string;
    onDone: OtpLoginStepsProps["onDone"];
    onRecovery: () => void;
    onFatal: OtpLoginStepsProps["onFatal"];
}) {
    const { value, setValue, error, pending, submit } = useOtpSubmit(
        "코드",
        async (code) => {
            const { user } = await verifyOtp(code);
            if (user) {
                await onDone(user);
            }
        },
        onFatal,
    );

    function handleSubmit(event: FormEvent) {
        event.preventDefault();
        void submit(value);
    }

    return (
        <AuthCard>
            <form onSubmit={handleSubmit} noValidate className="contents">
                <Heading
                    roleLabel={roleLabel}
                    title="6자리 코드를 입력해 주세요"
                >
                    휴대폰의 인증 앱을 열어 Delivery에 나온 숫자를 입력해요.
                </Heading>
                <OtpCodeInput
                    value={value}
                    onChange={setValue}
                    onComplete={submit}
                    pending={pending}
                    error={error}
                    hint="인증 앱에 나온 숫자는 30초마다 바뀌어요"
                />
                <Button
                    type="submit"
                    loading={pending}
                    disabled={value.length < 6}
                >
                    확인
                </Button>
                <LinkButton onClick={onRecovery}>
                    휴대폰을 쓸 수 없나요?
                </LinkButton>
            </form>
        </AuthCard>
    );
}

function RecoveryStep({
    roleLabel,
    onRecovered,
    onBack,
    onFatal,
}: {
    roleLabel: string;
    onRecovered: () => Promise<void>;
    onBack: () => void;
    onFatal: OtpLoginStepsProps["onFatal"];
}) {
    const { value, setValue, error, pending, submit } = useOtpSubmit(
        "복구 코드",
        async (recoveryCode) => {
            await recoverOtp(recoveryCode);
            await onRecovered();
        },
        onFatal,
    );

    function handleSubmit(event: FormEvent) {
        event.preventDefault();
        void submit(value);
    }

    return (
        <AuthCard>
            <form onSubmit={handleSubmit} noValidate className="contents">
                <Heading
                    roleLabel={roleLabel}
                    title="복구 코드를 입력해 주세요"
                >
                    인증 앱을 연결할 때 저장한 코드 중 하나를 입력해요.
                </Heading>
                <TextField
                    label="복구 코드"
                    autoComplete="off"
                    autoCapitalize="characters"
                    spellCheck={false}
                    maxLength={30}
                    autoFocus
                    value={value}
                    onChange={(event) => setValue(event.target.value)}
                    error={error}
                />
                <p className="text-caption text-text-tertiary">
                    쓴 코드는 다시 쓸 수 없어요. 로그인하면 새 휴대폰에 인증
                    앱을 다시 연결해요.
                </p>
                <Button
                    type="submit"
                    loading={pending}
                    disabled={!value.trim()}
                >
                    확인
                </Button>
                <LinkButton onClick={onBack}>인증 앱 코드로 로그인</LinkButton>
            </form>
        </AuthCard>
    );
}
