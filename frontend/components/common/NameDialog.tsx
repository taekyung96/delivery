"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { ApiError, messageOf } from "@/lib/api/client";

/** 서버 검증과 같은 규칙. */
const CODE_PATTERN = /^[A-Z][A-Z0-9_]{0,29}$/;

interface NameDialogProps {
    title: string;
    /** 코드 값 입력칸을 둔다. 코드 값은 추가할 때만 정한다. */
    withCode?: boolean;
    initialName?: string;
    submitLabel: string;
    maxLength?: number;
    /** 입력칸 아래 안내 문구. */
    hint?: string;
    onClose: () => void;
    /** 실패하면 던진 오류 문구를 입력칸 아래에 보여 준다. */
    onSubmit: (codeName: string, code: string) => Promise<void>;
}

/** 이름을 정하거나 바꾸는 대화상자. 코드 항목 추가에도 쓴다. 열 때마다 새로 마운트한다. */
export function NameDialog({
    title,
    withCode = false,
    initialName = "",
    submitLabel,
    onClose,
    onSubmit,
    maxLength = 50,
    hint,
}: NameDialogProps) {
    const [name, setName] = useState(initialName);
    const [code, setCode] = useState("");
    const [errors, setErrors] = useState<{ name?: string; code?: string }>({});
    const { run, pending } = useAsyncAction();

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const trimmed = name.trim();
        const next = {
            name: trimmed
                ? undefined
                : `이름은 1~${maxLength}자로 입력해 주세요`,
            code:
                !withCode || CODE_PATTERN.test(code)
                    ? undefined
                    : "영문 대문자로 시작하고 대문자·숫자·밑줄(_)만 쓸 수 있어요",
        };
        setErrors(next);
        if (next.name || next.code) {
            return;
        }
        try {
            await run(async () => {
                await onSubmit(trimmed, code);
                onClose();
            });
        } catch (err) {
            const message = messageOf(err, "저장하지 못했어요");
            setErrors(
                err instanceof ApiError && err.code === "CODE_DUPLICATED"
                    ? { code: message }
                    : { name: message },
            );
        }
    }

    return (
        <Dialog open onClose={onClose} closeDisabled={pending} title={title}>
            <form
                onSubmit={handleSubmit}
                noValidate
                className="flex flex-col gap-4"
            >
                <TextField
                    label="이름"
                    value={name}
                    onChange={(event) => setName(event.target.value)}
                    error={errors.name}
                    maxLength={maxLength}
                    data-autofocus
                />
                {hint && (
                    <p className="text-caption break-keep text-text-tertiary">
                        {hint}
                    </p>
                )}
                {withCode && (
                    <>
                        <TextField
                            label="코드 값"
                            value={code}
                            onChange={(event) => setCode(event.target.value)}
                            error={errors.code}
                            maxLength={30}
                        />
                        <p className="text-caption break-keep text-text-tertiary">
                            영문 대문자·숫자·밑줄(_)로 30자까지 써요. 추가한
                            뒤에는 바꿀 수 없어요.
                        </p>
                    </>
                )}
                <div className="flex justify-end gap-2">
                    <Button
                        variant="secondary"
                        size="medium"
                        onClick={onClose}
                        disabled={pending}
                    >
                        취소
                    </Button>
                    <Button type="submit" size="medium" loading={pending}>
                        {submitLabel}
                    </Button>
                </div>
            </form>
        </Dialog>
    );
}
