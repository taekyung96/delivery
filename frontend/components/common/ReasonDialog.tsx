"use client";

import { useState, type ReactNode } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { Spinner } from "@/components/common/Spinner";
import { TextAreaField } from "@/components/common/TextAreaField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useCodes } from "@/hooks/useCodes";

interface ReasonDialogProps {
    title: string;
    /** 사유 목록 위의 안내 문구 */
    description: ReactNode;
    codeGroup: string;
    /** 불러오기 안내에 쓰는 이름 (예: "거절 사유") */
    reasonName: string;
    legend: string;
    confirmLabel: string;
    /** 이 코드를 고르면 직접 적는 칸을 보여준다. */
    memoField?: {
        code: string;
        label: string;
        placeholder: string;
        maxLength: number;
    };
    onClose: () => void;
    /** memo는 직접 적는 칸이 보일 때만 값이 있다. */
    onConfirm: (reasonCode: string, memo: string | null) => Promise<void>;
    onFail: (err: unknown) => void;
}

/** 사유를 골라 거절·취소하는 대화상자. 열 때마다 새로 마운트한다. */
export function ReasonDialog({
    title,
    description,
    codeGroup,
    reasonName,
    legend,
    confirmLabel,
    memoField,
    onClose,
    onConfirm,
    onFail,
}: ReasonDialogProps) {
    const { run, pending } = useAsyncAction();
    const { codes: allCodes, loading } = useCodes(codeGroup);
    const codes = allCodes.filter((code) => code.use);
    const [picked, setPicked] = useState<string | null>(null);
    const [memo, setMemo] = useState("");
    const reasonCode = picked ?? codes[0]?.code;
    const showMemo = !!memoField && reasonCode === memoField.code;

    async function handleConfirm() {
        if (!reasonCode) {
            return;
        }
        try {
            await run(() =>
                onConfirm(reasonCode, showMemo ? memo.trim() || null : null),
            );
        } catch (err) {
            onFail(err);
        }
    }

    return (
        <Dialog open onClose={onClose} closeDisabled={pending} title={title}>
            <p className="text-body-sm text-text-secondary">{description}</p>
            <fieldset className="flex flex-col" disabled={pending}>
                <legend className="mb-1 text-label font-medium text-text-secondary">
                    {legend}
                </legend>
                {loading && (
                    <Spinner label={`${reasonName}를 불러오는 중이에요`} />
                )}
                {!loading && codes.length === 0 && (
                    <p role="alert" className="text-body-sm text-danger-text">
                        {reasonName}를 불러오지 못했어요. 닫고 다시 열어 주세요.
                    </p>
                )}
                {codes.map((code) => (
                    <label
                        key={code.code}
                        className="flex min-h-12 items-center gap-3 text-body"
                    >
                        <input
                            type="radio"
                            name="reason"
                            value={code.code}
                            checked={code.code === reasonCode}
                            onChange={() => setPicked(code.code)}
                            className="size-5 accent-primary"
                        />
                        {code.codeName}
                    </label>
                ))}
                {showMemo && (
                    <TextAreaField
                        label={memoField.label}
                        hideLabel
                        placeholder={memoField.placeholder}
                        maxLength={memoField.maxLength}
                        value={memo}
                        onChange={(event) => setMemo(event.target.value)}
                    />
                )}
            </fieldset>
            <div className="mt-2 grid grid-cols-2 gap-2">
                <Button
                    variant="secondary"
                    size="medium"
                    onClick={onClose}
                    disabled={pending}
                >
                    닫기
                </Button>
                <Button
                    variant="danger"
                    size="medium"
                    onClick={handleConfirm}
                    loading={pending}
                    disabled={!reasonCode}
                >
                    {confirmLabel}
                </Button>
            </div>
        </Dialog>
    );
}
