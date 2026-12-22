"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { changeSystemSetting } from "@/lib/api/adminQuery";
import { messageOf } from "@/lib/api/client";
import type { SystemSettingKey } from "@/types/adminQuery";

/** 숫자 설정마다 다른 값. 범위는 서버의 SystemSettingKey와 같고 실제 검사는 서버가 한다. */
export interface NumberSetting {
    key: SystemSettingKey;
    min: number;
    max: number;
    label: string;
    hint?: string;
    savedMessage: string;
    failedMessage: string;
}

interface NumberSettingDialogProps {
    setting: NumberSetting;
    title: string;
    value: string;
    onClose: () => void;
    onSaved: () => void;
}

/** 숫자 설정을 바꾸는 창. 열 때마다 새로 만들어 현재 값으로 시작한다. */
export function NumberSettingDialog({
    setting,
    title,
    value,
    onClose,
    onSaved,
}: NumberSettingDialogProps) {
    const [input, setInput] = useState(value);
    const [error, setError] = useState<string>();
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function handleSubmit(event: FormEvent) {
        event.preventDefault();
        const number = Number(input);
        if (
            !/^\d+$/.test(input) ||
            number < setting.min ||
            number > setting.max
        ) {
            setError(
                `${setting.min.toLocaleString("ko-KR")}부터 ${setting.max.toLocaleString("ko-KR")} 사이의 숫자를 입력해 주세요`,
            );
            return;
        }
        try {
            await run(async () => {
                await changeSystemSetting(setting.key, input);
                showToast({
                    variant: "success",
                    message: setting.savedMessage,
                });
                onSaved();
            });
        } catch (err) {
            setError(messageOf(err, setting.failedMessage));
        }
    }

    return (
        <Dialog open onClose={onClose} closeDisabled={pending} title={title}>
            <form
                noValidate
                onSubmit={handleSubmit}
                className="flex flex-col gap-4"
            >
                <TextField
                    label={setting.label}
                    inputMode="numeric"
                    value={input}
                    error={error}
                    onChange={(event) => {
                        setInput(event.target.value);
                        setError(undefined);
                    }}
                />
                {setting.hint && (
                    <p className="text-caption text-text-tertiary">
                        {setting.hint}
                    </p>
                )}
                <div className="flex gap-2 md:justify-end">
                    <Button
                        variant="secondary"
                        size="medium"
                        className="flex-1 md:flex-initial"
                        onClick={onClose}
                        disabled={pending}
                    >
                        취소
                    </Button>
                    <Button
                        type="submit"
                        size="medium"
                        className="flex-1 md:flex-initial"
                        loading={pending}
                    >
                        저장
                    </Button>
                </div>
            </form>
        </Dialog>
    );
}
