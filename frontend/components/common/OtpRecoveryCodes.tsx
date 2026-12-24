"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { downloadBlob } from "@/lib/utils/downloadBlob";

interface OtpRecoveryCodesProps {
    codes: string[];
    /** 저장했다고 체크한 뒤 "완료"를 누르면 부른다. */
    onDone: () => Promise<void> | void;
}

/** 복구 코드 10개를 한 번 보여 준다. 저장했다고 체크하기 전에는 넘어갈 수 없다. */
export function OtpRecoveryCodes({ codes, onDone }: OtpRecoveryCodesProps) {
    const [saved, setSaved] = useState(false);
    const [copied, setCopied] = useState(false);
    const { run, pending } = useAsyncAction();
    const text = codes.join("\n");

    async function copy() {
        try {
            await navigator.clipboard.writeText(text);
            setCopied(true);
        } catch {
            // 복사가 막힌 환경에서는 "파일로 받기"를 쓴다
            setCopied(false);
        }
    }

    return (
        <div className="flex flex-col gap-4">
            <ul className="grid grid-cols-2 gap-x-4 gap-y-1.5 rounded-md bg-bg-muted p-4">
                {codes.map((code) => (
                    <li
                        key={code}
                        className="text-center text-body font-bold tracking-wide text-text-primary tabular-nums"
                    >
                        {code}
                    </li>
                ))}
            </ul>
            <div className="flex gap-2">
                <Button
                    variant="outline"
                    size="medium"
                    className="flex-1"
                    onClick={copy}
                >
                    {copied ? "복사했어요" : "복사하기"}
                </Button>
                <Button
                    variant="outline"
                    size="medium"
                    className="flex-1"
                    onClick={() =>
                        downloadBlob(
                            new Blob([text], { type: "text/plain" }),
                            "delivery-recovery-codes.txt",
                        )
                    }
                >
                    파일로 받기
                </Button>
            </div>
            <label className="flex min-h-11 items-center gap-2.5 text-body-sm font-medium text-text-primary">
                <input
                    type="checkbox"
                    checked={saved}
                    onChange={(event) => setSaved(event.target.checked)}
                    className="size-6 shrink-0 accent-primary"
                />
                복구 코드를 안전한 곳에 저장했어요
            </label>
            <Button
                loading={pending}
                disabled={!saved}
                onClick={() => run(async () => onDone())}
            >
                완료
            </Button>
        </div>
    );
}
