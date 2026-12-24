"use client";

import { useCallback, useMemo } from "react";
import { Button } from "@/components/common/Button";
import { Spinner } from "@/components/common/Spinner";
import { useToast } from "@/components/common/Toast";
import { useMobileTopBar } from "@/components/layout/MobileTopBarContext";
import { PageHeader } from "@/components/layout/PageHeader";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { apiBlob, messageOf } from "@/lib/api/client";
import { downloadBlob } from "@/lib/utils/downloadBlob";

interface ExcelPageHeaderProps {
    title: string;
    /** 화면의 조회 조건을 담은 엑셀 API 경로. 받을 내용이 없으면 null이고 버튼을 잠근다. */
    filePath: string | null;
    fileName: string;
}

function DownloadIcon({ className }: { className: string }) {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            className={className}
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d="M12 4v11M7.5 10.5L12 15l4.5-4.5M5 20h14" />
        </svg>
    );
}

/** 엑셀 다운로드 버튼이 있는 머리 줄. 모바일은 위쪽 바의 아이콘으로 보여 준다. */
export function ExcelPageHeader({
    title,
    filePath,
    fileName,
}: ExcelPageHeaderProps) {
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();

    const handleDownload = useCallback(
        () =>
            run(async () => {
                if (!filePath) {
                    return;
                }
                try {
                    downloadBlob(await apiBlob(filePath), fileName);
                    showToast({
                        variant: "success",
                        message: "엑셀 파일을 받았어요. 받은 기록이 남아요",
                    });
                } catch (err) {
                    showToast({
                        variant: "error",
                        message: messageOf(err, "엑셀 파일을 받지 못했어요"),
                    });
                }
            }),
        [run, filePath, fileName, showToast],
    );

    const mobileAction = useMemo(
        () => (
            <button
                type="button"
                aria-label="엑셀 다운로드"
                aria-busy={pending}
                disabled={!filePath || pending}
                onClick={handleDownload}
                className="flex size-11 shrink-0 items-center justify-center text-text-primary disabled:text-text-placeholder"
            >
                {pending ? (
                    <Spinner size="sm" />
                ) : (
                    <DownloadIcon className="size-6" />
                )}
            </button>
        ),
        [filePath, pending, handleDownload],
    );
    useMobileTopBar({ action: mobileAction });

    return (
        <PageHeader
            title={title}
            actions={
                <Button
                    variant="secondary"
                    size="medium"
                    loading={pending}
                    disabled={!filePath}
                    onClick={handleDownload}
                >
                    {!pending && <DownloadIcon className="size-5" />}
                    엑셀 다운로드
                </Button>
            }
        />
    );
}
