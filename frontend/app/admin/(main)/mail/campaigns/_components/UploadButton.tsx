"use client";

import { Spinner } from "@/components/common/Spinner";

/** 명단 파일(xlsx·CSV)을 고르는 버튼. */
export function UploadButton({
    id,
    label,
    pending,
    onPick,
}: {
    id: string;
    label: string;
    pending: boolean;
    onPick: (file: File) => void;
}) {
    return (
        <>
            <input
                id={id}
                type="file"
                accept=".xlsx,.csv"
                className="peer sr-only"
                disabled={pending}
                onChange={(event) => {
                    const file = event.target.files?.[0];
                    // 같은 파일을 다시 골라도 onChange가 또 일어나도록 매번 비워 둔다
                    event.target.value = "";
                    if (file) {
                        onPick(file);
                    }
                }}
            />
            <label
                htmlFor={id}
                aria-disabled={pending}
                className="inline-flex h-12 compact:h-10 compact:px-4 compact:text-label shrink-0 cursor-pointer items-center justify-center gap-2 rounded-md border border-border-strong bg-white px-5 text-body-sm font-bold text-text-primary peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary aria-disabled:pointer-events-none aria-disabled:opacity-50"
            >
                {pending && <Spinner size="sm" />}
                {label}
            </label>
        </>
    );
}
