"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { changeSystemSetting } from "@/lib/api/adminQuery";
import { messageOf } from "@/lib/api/client";

/** 서버의 SystemSettingKey.MAIL_DAILY_LIMIT 범위와 같다. 실제 검사는 서버가 한다. */
const MIN = 1;
const MAX = 2000;

interface MailLimitDialogProps {
    title: string;
    value: string;
    onClose: () => void;
    onSaved: () => void;
}

/** 하루 메일 발송 한도를 바꾸는 창. 열 때마다 새로 만들어 현재 값으로 시작한다. */
export function MailLimitDialog({
    title,
    value,
    onClose,
    onSaved,
}: MailLimitDialogProps) {
    const [input, setInput] = useState(value);
    const [error, setError] = useState<string>();
    const { run, pending } = useAsyncAction();
    const { showToast } = useToast();

    async function handleSubmit(event: FormEvent) {
        event.preventDefault();
        const number = Number(input);
        if (!/^\d+$/.test(input) || number < MIN || number > MAX) {
            setError("1부터 2,000 사이의 숫자를 입력해 주세요");
            return;
        }
        try {
            await run(async () => {
                await changeSystemSetting("MAIL_DAILY_LIMIT", input);
                showToast({ variant: "success", message: "한도를 바꿨어요" });
                onSaved();
            });
        } catch (err) {
            setError(messageOf(err, "한도를 바꾸지 못했어요"));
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
                    label="하루에 보낼 수 있는 수 (1~2,000)"
                    inputMode="numeric"
                    value={input}
                    error={error}
                    onChange={(event) => {
                        setInput(event.target.value);
                        setError(undefined);
                    }}
                />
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
