"use client";

import { useId, useState } from "react";
import { FileRow } from "@/components/common/FileRow";
import { ApiError, messageOf } from "@/lib/api/client";
import { removeNoticeFile, uploadNoticeFile } from "@/lib/api/notice";
import type { AttachFile } from "@/types/attachment";

/** 서버 검사와 같은 기준. 최종 판단은 서버가 한다. */
const MAX_COUNT = 5;
const MAX_BYTES = 10 * 1024 * 1024;
const EXTENSIONS = [
    "pdf",
    "hwp",
    "hwpx",
    "xlsx",
    "docx",
    "pptx",
    "jpg",
    "jpeg",
    "png",
];

/** 골랐지만 아직 올리지 못한 파일. key는 올리기 요청의 멱등 키라 다시 저장해도 두 번 올라가지 않는다. */
interface PickedFile {
    key: string;
    file: File;
}

/** 공지 첨부파일의 고르기·빼기 상태. 서버에는 `commit`(저장)에서 반영한다. */
export function useNoticeFiles(initial: AttachFile[]) {
    const [saved, setSaved] = useState(initial);
    const [removed, setRemoved] = useState<number[]>([]);
    const [picked, setPicked] = useState<PickedFile[]>([]);
    const [errors, setErrors] = useState<string[]>([]);
    const kept = saved.filter((file) => !removed.includes(file.attachFileId));

    function pick(files: File[]) {
        const next: PickedFile[] = [];
        const rejected: string[] = [];
        for (const file of files) {
            const extension = file.name.split(".").pop()?.toLowerCase() ?? "";
            if (!EXTENSIONS.includes(extension)) {
                rejected.push(`${file.name}는 올릴 수 없는 형식이에요`);
            } else if (file.size > MAX_BYTES) {
                rejected.push(`${file.name}는 10MB가 넘어요`);
            } else if (kept.length + picked.length + next.length >= MAX_COUNT) {
                rejected.push(
                    `${file.name}는 넣지 못했어요. 파일은 ${MAX_COUNT}개까지예요`,
                );
            } else {
                next.push({ key: crypto.randomUUID(), file });
            }
        }
        setPicked([...picked, ...next]);
        setErrors(rejected);
    }

    /**
     * 뺀 파일을 지우고 고른 파일을 하나씩 올린다. 실패한 것만 남긴다.
     * @returns 모두 반영했으면 true
     */
    async function commit(noticeId: number): Promise<boolean> {
        const failures: string[] = [];
        const stillRemoved: number[] = [];
        let current = saved;
        for (const attachFileId of removed) {
            try {
                await removeNoticeFile(noticeId, attachFileId);
            } catch (err) {
                // 이미 빠진 파일이면 성공으로 본다
                if (!(err instanceof ApiError && err.code === "NOT_FOUND")) {
                    stillRemoved.push(attachFileId);
                    failures.push(messageOf(err, "파일을 빼지 못했어요"));
                    continue;
                }
            }
            current = current.filter(
                (file) => file.attachFileId !== attachFileId,
            );
        }
        const stillPicked: PickedFile[] = [];
        for (const item of picked) {
            try {
                const attachFileId = await uploadNoticeFile(
                    noticeId,
                    item.file,
                    item.key,
                );
                current = [
                    ...current,
                    {
                        attachFileId,
                        fileName: item.file.name,
                        fileSize: item.file.size,
                    },
                ];
            } catch (err) {
                stillPicked.push(item);
                failures.push(
                    `${item.file.name}: ${messageOf(err, "올리지 못했어요")}`,
                );
            }
        }
        setSaved(current);
        setRemoved(stillRemoved);
        setPicked(stillPicked);
        setErrors(failures);
        return failures.length === 0;
    }

    return {
        /** 저장하면 남게 될 파일. */
        shown: [
            ...kept,
            ...picked.map(({ file }) => ({
                fileName: file.name,
                fileSize: file.size,
            })),
        ],
        kept,
        picked,
        errors,
        dirty: removed.length > 0 || picked.length > 0,
        pick,
        remove: (attachFileId: number) =>
            setRemoved([...removed, attachFileId]),
        unpick: (key: string) =>
            setPicked(picked.filter((item) => item.key !== key)),
        commit,
    };
}

/** 편집 화면의 첨부파일 칸. */
export function NoticeFilesField({
    files,
    disabled,
}: {
    files: ReturnType<typeof useNoticeFiles>;
    disabled: boolean;
}) {
    const inputId = useId();
    return (
        <div className="flex min-w-0 flex-col gap-2">
            <span className="text-label font-medium text-text-secondary">
                첨부파일 (선택)
            </span>
            {files.kept.map((file) => (
                <FileRow
                    key={file.attachFileId}
                    name={file.fileName}
                    size={file.fileSize}
                    disabled={disabled}
                    onRemove={() => files.remove(file.attachFileId)}
                />
            ))}
            {files.picked.map(({ key, file }) => (
                <FileRow
                    key={key}
                    name={file.name}
                    size={file.size}
                    disabled={disabled}
                    onRemove={() => files.unpick(key)}
                />
            ))}
            <div className="relative flex items-center gap-3">
                <input
                    id={inputId}
                    type="file"
                    multiple
                    accept={EXTENSIONS.map((ext) => `.${ext}`).join(",")}
                    className="peer sr-only"
                    disabled={disabled}
                    onChange={(event) => {
                        const chosen = [...(event.target.files ?? [])];
                        // 뺀 파일을 다시 골라도 onChange가 일어나도록 비운다
                        event.target.value = "";
                        files.pick(chosen);
                    }}
                />
                <label
                    htmlFor={inputId}
                    aria-disabled={disabled}
                    className="inline-flex h-11 compact:h-10 shrink-0 cursor-pointer items-center justify-center rounded-md border border-border-strong bg-white px-4 text-label font-bold text-text-primary peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary aria-disabled:pointer-events-none aria-disabled:opacity-50"
                >
                    파일 고르기
                </label>
                <span className="min-w-0 text-caption text-text-tertiary">
                    PDF · 한글 · 엑셀 · 워드 · 파워포인트 · 사진
                    <br />
                    하나에 10MB, {MAX_COUNT}개까지
                </span>
            </div>
            {files.errors.length > 0 && (
                <ul
                    role="alert"
                    className="text-caption break-words text-danger-text"
                >
                    {files.errors.map((error, index) => (
                        <li key={index}>{error}</li>
                    ))}
                </ul>
            )}
        </div>
    );
}
