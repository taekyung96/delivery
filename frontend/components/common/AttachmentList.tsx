"use client";

import { FileRow } from "@/components/common/FileRow";
import { useToast } from "@/components/common/Toast";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";
import { downloadBlob } from "@/lib/utils/downloadBlob";

interface AttachmentListProps {
    files: { attachFileId?: number; fileName: string; fileSize: number }[];
    /** 파일을 받아 오는 요청. 없으면(미리보기) 눌러도 아무 일도 없다. */
    load?: (attachFileId: number) => Promise<Blob>;
}

/** 공지 내용 아래의 첨부파일 목록. 파일이 없으면 그리지 않는다. */
export function AttachmentList({ files, load }: AttachmentListProps) {
    const { showToast } = useToast();
    const { run, pending } = useAsyncAction();
    if (files.length === 0) {
        return null;
    }

    function download(attachFileId: number, fileName: string) {
        if (!load) {
            return;
        }
        run(async () => {
            downloadBlob(await load(attachFileId), fileName);
        }).catch((err: unknown) =>
            showToast({
                variant: "error",
                message: messageOf(err, "파일을 내려받지 못했어요"),
            }),
        );
    }

    return (
        <div className="flex min-w-0 flex-col gap-2">
            <span className="text-caption font-medium text-text-button-secondary">
                첨부파일 {files.length}개
            </span>
            <ul className="flex flex-col gap-2">
                {files.map((file, index) => (
                    <li key={file.attachFileId ?? `picked-${index}`}>
                        <FileRow
                            name={file.fileName}
                            size={file.fileSize}
                            disabled={pending}
                            onDownload={() => {
                                if (file.attachFileId !== undefined) {
                                    download(file.attachFileId, file.fileName);
                                }
                            }}
                        />
                    </li>
                ))}
            </ul>
        </div>
    );
}
