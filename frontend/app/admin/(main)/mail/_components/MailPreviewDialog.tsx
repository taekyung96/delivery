"use client";

import { useEffect, useRef, useState } from "react";
import { Button } from "@/components/common/Button";
import { Spinner } from "@/components/common/Spinner";
import { TextField } from "@/components/common/TextField";
import { messageOf } from "@/lib/api/client";
import { formatKoreanTime } from "@/lib/utils/formatDateTime";
import type { MailPreview, MailVariable } from "@/types/adminMail";

/** 값을 고친 뒤 다시 요청하기까지 기다리는 시간. */
const DEBOUNCE_MS = 400;

interface MailPreviewDialogProps {
    /** 내용이 바뀌면 달라지는 값. 바뀔 때마다 다시 만든다. */
    requestKey: string;
    load: () => Promise<MailPreview>;
    /** 값을 바꿔 볼 치환문자. 없으면 입력칸을 그리지 않는다. */
    editable?: MailVariable[];
    values?: Record<string, string>;
    onValuesChange?: (values: Record<string, string>) => void;
    onClose: () => void;
    onTestSend?: () => void;
    sending?: boolean;
}

/** 저장 전 미리보기. PC는 가운데 창, 모바일은 전체 화면. */
export function MailPreviewDialog({
    requestKey,
    load,
    editable = [],
    values = {},
    onValuesChange,
    onClose,
    onTestSend,
    sending,
}: MailPreviewDialogProps) {
    const dialogRef = useRef<HTMLDialogElement>(null);
    const [preview, setPreview] = useState<MailPreview | null>(null);
    const [error, setError] = useState<string | null>(null);
    const [device, setDevice] = useState<"pc" | "mobile">("pc");
    const [valuesOpen, setValuesOpen] = useState(false);
    const [openedAt] = useState(() => formatKoreanTime(Date.now()));

    useEffect(() => {
        dialogRef.current?.showModal();
    }, []);

    useEffect(() => {
        let active = true;
        const timer = setTimeout(() => {
            load()
                .then((data) => {
                    if (active) {
                        setPreview(data);
                        setError(null);
                    }
                })
                .catch((err: unknown) => {
                    if (active) {
                        setError(messageOf(err, "미리보기를 만들지 못했어요"));
                    }
                });
        }, DEBOUNCE_MS);
        return () => {
            active = false;
            clearTimeout(timer);
        };
        // load는 매 렌더 새로 만들어지므로 requestKey로만 다시 부른다
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [requestKey]);

    return (
        <dialog
            ref={dialogRef}
            aria-label="메일 미리보기"
            onClose={onClose}
            className="m-auto h-dvh max-h-none w-full max-w-none flex-col bg-white p-0 text-text-primary backdrop:bg-overlay open:flex md:h-180 md:max-h-[90vh] md:w-270 md:max-w-[calc(100%-32px)] md:rounded-2xl"
        >
            <div className="flex h-14 shrink-0 items-center justify-between gap-2 border-b border-border-default pr-2 pl-4 md:h-16 md:pl-6">
                <h2 className="text-heading font-bold">메일 미리보기</h2>
                <button
                    type="button"
                    aria-label="닫기"
                    onClick={onClose}
                    className="flex size-11 items-center justify-center text-title-2"
                >
                    ×
                </button>
            </div>
            <div className="flex min-h-0 flex-1 flex-col gap-4 overflow-y-auto p-4 md:flex-row md:gap-0 md:overflow-hidden md:p-0">
                <div className="contents md:flex md:w-84 md:shrink-0 md:flex-col md:gap-4 md:overflow-y-auto md:border-r md:border-border-default md:p-6">
                    <div
                        role="radiogroup"
                        aria-label="보는 기기"
                        className="hidden gap-1 rounded-md bg-bg-muted p-1 md:flex"
                    >
                        {(["pc", "mobile"] as const).map((value) => (
                            <button
                                key={value}
                                type="button"
                                role="radio"
                                aria-checked={device === value}
                                onClick={() => setDevice(value)}
                                className={`h-10 compact:h-8 flex-1 rounded-sm text-label ${device === value ? "bg-white font-bold" : "text-text-secondary"}`}
                            >
                                {value === "pc" ? "PC" : "모바일"}
                            </button>
                        ))}
                    </div>
                    <div className="flex flex-col gap-2">
                        <span className="text-label font-medium text-text-secondary">
                            받은편지함에서 보이는 모습
                        </span>
                        <div className="flex gap-2 rounded-md border border-border-default p-3 text-caption">
                            <span
                                aria-hidden="true"
                                className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary text-body font-bold text-text-on-primary"
                            >
                                {preview?.fromName.charAt(0)}
                            </span>
                            <div className="min-w-0 flex-1">
                                <div className="flex justify-between gap-2">
                                    <strong className="text-label">
                                        {preview?.fromName}
                                    </strong>
                                    <span className="text-text-tertiary">
                                        {openedAt}
                                    </span>
                                </div>
                                <div className="truncate font-bold">
                                    {preview?.subject}
                                </div>
                                <div className="truncate text-text-tertiary">
                                    {preview?.summary}
                                </div>
                            </div>
                        </div>
                    </div>
                    {editable.length > 0 && (
                        <div className="order-2 flex flex-col gap-3 md:order-none">
                            <Button
                                variant="outline"
                                size="medium"
                                aria-expanded={valuesOpen}
                                onClick={() => setValuesOpen((open) => !open)}
                                className="md:hidden"
                            >
                                치환문자에 넣어 볼 값
                            </Button>
                            <span className="hidden text-label font-medium text-text-secondary md:block">
                                치환문자에 넣어 볼 값
                            </span>
                            <div
                                className={`${valuesOpen ? "flex" : "hidden"} flex-col gap-3 md:flex`}
                            >
                                {editable.map((variable) => (
                                    <TextField
                                        key={variable.key}
                                        label={variable.label}
                                        maxLength={100}
                                        value={
                                            values[variable.key] ??
                                            variable.sample
                                        }
                                        onChange={(event) =>
                                            onValuesChange?.({
                                                ...values,
                                                [variable.key]:
                                                    event.target.value,
                                            })
                                        }
                                    />
                                ))}
                            </div>
                        </div>
                    )}
                    <div className="order-3 flex flex-col gap-3 md:order-none md:mt-auto">
                        <p className="text-caption text-text-tertiary">
                            네이버·지메일 등 메일 앱마다 조금 다르게 보일 수
                            있어요.
                            {onTestSend &&
                                " 저장하기 전에 테스트 메일로 확인해 주세요."}
                        </p>
                        {onTestSend && (
                            <Button
                                variant="outline"
                                size="medium"
                                loading={sending}
                                onClick={onTestSend}
                            >
                                나에게 테스트 발송
                            </Button>
                        )}
                    </div>
                </div>
                <div className="order-1 flex shrink-0 flex-col md:order-none md:min-w-0 md:flex-1 md:shrink md:overflow-y-auto md:bg-bg-muted md:p-6">
                    {error && (
                        <p
                            role="alert"
                            className="mb-2 text-body-sm text-danger-text"
                        >
                            {error}
                        </p>
                    )}
                    {!preview && !error && (
                        <div
                            role="status"
                            aria-label="미리보기를 만드는 중이에요"
                            className="flex flex-1 items-center justify-center p-6"
                        >
                            <Spinner size="lg" tone="primary" />
                        </div>
                    )}
                    {preview && (
                        <div
                            className={`mx-auto flex min-h-120 w-full flex-1 flex-col overflow-hidden rounded-md border border-border-default bg-white ${device === "mobile" ? "md:w-94" : ""}`}
                        >
                            <div className="border-b border-border-default px-5 py-4">
                                <strong className="block text-subheading">
                                    {preview.subject}
                                </strong>
                                <span className="text-caption text-text-tertiary">
                                    {preview.fromName} · 나에게 · {openedAt}
                                </span>
                            </div>
                            {/* sandbox="" — 본문의 스크립트·이동을 모두 막는다 */}
                            <iframe
                                title="메일 본문"
                                sandbox=""
                                srcDoc={preview.html}
                                className="w-full flex-1"
                            />
                        </div>
                    )}
                </div>
            </div>
        </dialog>
    );
}
