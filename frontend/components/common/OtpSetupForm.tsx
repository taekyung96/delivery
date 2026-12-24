"use client";

import { useState, type FormEvent } from "react";
import { QRCodeSVG } from "qrcode.react";
import { Button } from "@/components/common/Button";
import { OtpCodeInput } from "@/components/common/OtpCodeInput";
import { useOtpSubmit } from "@/hooks/useOtpSubmit";
import type { ApiError } from "@/lib/api/client";
import type { OtpSetup } from "@/types/auth";

interface OtpSetupFormProps {
    setup: OtpSetup;
    /** 6자리 코드로 연결을 마친다. 실패하면 ApiError를 던진다. */
    onConfirm: (code: string) => Promise<void>;
    onFatal?: (error: ApiError) => boolean;
}

/**
 * 인증 앱 연결. PC·태블릿은 QR 코드, 모바일은 "인증 앱 열기"를 먼저 보여 준다.
 * QR은 브라우저 안에서 그린다(비밀키를 외부로 보내지 않는다).
 */
export function OtpSetupForm({ setup, onConfirm, onFatal }: OtpSetupFormProps) {
    const { value, setValue, error, pending, submit } = useOtpSubmit(
        "코드",
        onConfirm,
        onFatal,
    );
    const [copied, setCopied] = useState(false);
    const groupedKey = setup.secretKey.match(/.{1,4}/g)?.join(" ");

    function handleSubmit(event: FormEvent) {
        event.preventDefault();
        void submit(value);
    }

    async function copyKey() {
        try {
            await navigator.clipboard.writeText(setup.secretKey);
            setCopied(true);
        } catch {
            // 복사가 막힌 환경에서는 화면의 키를 보고 입력한다
            setCopied(false);
        }
    }

    return (
        <form
            onSubmit={handleSubmit}
            noValidate
            className="flex flex-col gap-4"
        >
            <div className="hidden items-center gap-4 md:flex">
                <QRCodeSVG
                    value={setup.otpauthUri}
                    size={150}
                    marginSize={2}
                    fgColor="var(--color-text-primary)"
                    title="인증 앱 연결용 QR 코드"
                    className="shrink-0 rounded-md border border-border-default"
                />
                <p className="text-label text-text-secondary">
                    QR 코드를 찍을 수 없으면 아래 키를 앱에 직접 입력해요.
                </p>
            </div>
            <a
                href={setup.otpauthUri}
                className="inline-flex h-13 items-center justify-center rounded-md border border-border-strong text-body font-bold text-text-primary md:hidden"
            >
                인증 앱 열기
            </a>
            <p className="text-label text-text-secondary md:hidden">
                앱이 열리지 않으면 키를 복사해서 앱에 직접 입력해 주세요.
            </p>
            <div className="flex items-center gap-2 rounded-md bg-bg-muted px-3.5 py-2.5">
                <div className="flex min-w-0 flex-1 flex-col">
                    <span className="text-caption text-text-tertiary">
                        직접 입력할 키
                    </span>
                    <strong className="text-label break-words text-text-primary">
                        {groupedKey}
                    </strong>
                </div>
                <button
                    type="button"
                    onClick={copyKey}
                    className="min-h-11 shrink-0 px-2 text-label font-bold whitespace-nowrap text-primary"
                >
                    {copied ? "복사했어요" : "복사"}
                </button>
            </div>
            <div className="flex flex-col gap-2">
                <span
                    aria-hidden="true"
                    className="text-label font-medium text-text-secondary"
                >
                    앱에 나온 6자리 숫자
                </span>
                <OtpCodeInput
                    value={value}
                    onChange={setValue}
                    onComplete={submit}
                    pending={pending}
                    error={error}
                />
            </div>
            <Button type="submit" loading={pending} disabled={value.length < 6}>
                연결하기
            </Button>
        </form>
    );
}
