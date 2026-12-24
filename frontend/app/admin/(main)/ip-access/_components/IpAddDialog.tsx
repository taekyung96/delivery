"use client";

import { useState, type FormEvent } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { addAllowedIp } from "@/lib/api/adminIpAccess";
import { messageOf } from "@/lib/api/client";

/** 숫자와 점만 있는데 네 칸이 아니면 덜 입력한 IPv4다. 나머지 형식은 서버가 검사한다. */
function ipError(ip: string): string | undefined {
    if (!ip) {
        return "IP 주소를 입력해 주세요";
    }
    return /^[\d.]+$/.test(ip) && !/^\d+(\.\d+){3}$/.test(ip)
        ? "IP 주소를 끝까지 입력해 주세요"
        : undefined;
}

/** 허용 IP를 추가하는 창. 열 때마다 새로 마운트한다. */
export function IpAddDialog({
    initialIp,
    onClose,
    onAdded,
}: {
    initialIp: string;
    onClose: () => void;
    onAdded: () => void;
}) {
    const [ip, setIp] = useState(initialIp);
    const [memo, setMemo] = useState("");
    const [errors, setErrors] = useState<{ ip?: string; memo?: string }>({});
    const { run, pending } = useAsyncAction();

    async function handleSubmit(event: FormEvent) {
        event.preventDefault();
        const next = {
            ip: ipError(ip.trim()),
            memo: memo.trim() ? undefined : "메모를 입력해 주세요",
        };
        setErrors(next);
        if (next.ip || next.memo) {
            return;
        }
        try {
            await run(async () => {
                await addAllowedIp(ip.trim(), memo.trim());
                onAdded();
            });
        } catch (err) {
            setErrors({ ip: messageOf(err, "IP를 추가하지 못했어요") });
        }
    }

    return (
        <Dialog open onClose={onClose} closeDisabled={pending} title="IP 추가">
            <form
                noValidate
                onSubmit={handleSubmit}
                className="flex flex-col gap-4"
            >
                <TextField
                    label="IP 주소"
                    placeholder="예: 203.0.113.7"
                    value={ip}
                    error={errors.ip}
                    maxLength={50}
                    onChange={(event) => setIp(event.target.value)}
                    data-autofocus={initialIp ? undefined : true}
                />
                <TextField
                    label="메모"
                    placeholder="예: 사무실"
                    value={memo}
                    error={errors.memo}
                    maxLength={30}
                    onChange={(event) => setMemo(event.target.value)}
                    data-autofocus={initialIp ? true : undefined}
                />
                <p className="text-caption break-keep text-text-tertiary">
                    끝에 /24를 붙이면 앞 세 자리가 같은 IP 256개를 한 번에
                    허용해요.
                </p>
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
                        추가
                    </Button>
                </div>
            </form>
        </Dialog>
    );
}
