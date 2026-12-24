"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { changeMyName } from "@/lib/api/my";
import { messageOf } from "@/lib/api/client";

const MIN_LENGTH = 2;
const MAX_LENGTH = 20;

/** 닉네임 변경 창. 열 때마다 새로 마운트한다. */
export function NicknameDialog({
    initialName,
    onClose,
    onSaved,
}: {
    initialName: string;
    onClose: () => void;
    onSaved: () => void;
}) {
    const [name, setName] = useState(initialName);
    const [error, setError] = useState<string>();
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();
    // 서버처럼 이모지도 1자로 센다
    const length = [...name.trim()].length;

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        if (length < MIN_LENGTH || length > MAX_LENGTH) {
            setError(`닉네임은 ${MIN_LENGTH}~${MAX_LENGTH}자로 적어 주세요`);
            return;
        }
        try {
            await run(async () => {
                await changeMyName(name.trim());
                showToast({
                    variant: "success",
                    message: "닉네임을 바꿨어요",
                });
                onSaved();
                onClose();
            });
        } catch (err) {
            setError(messageOf(err, "닉네임을 바꾸지 못했어요"));
        }
    }

    return (
        <Dialog
            open
            onClose={onClose}
            closeDisabled={pending}
            title="닉네임 변경"
        >
            <form
                noValidate
                onSubmit={handleSubmit}
                className="flex flex-col gap-2"
            >
                <TextField
                    label="닉네임"
                    value={name}
                    error={error}
                    autoComplete="nickname"
                    data-autofocus
                    onChange={(event) => {
                        setName(event.target.value);
                        setError(undefined);
                    }}
                />
                <p className="flex justify-between text-caption text-text-tertiary">
                    <span>
                        {MIN_LENGTH}~{MAX_LENGTH}자로 적어 주세요. 리뷰에는 첫
                        글자만 보여요.
                    </span>
                    <span>
                        {length}/{MAX_LENGTH}
                    </span>
                </p>
                <Button
                    type="submit"
                    size="medium"
                    className="mt-3"
                    loading={pending}
                >
                    저장
                </Button>
            </form>
        </Dialog>
    );
}
