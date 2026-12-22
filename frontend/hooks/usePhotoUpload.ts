"use client";

import { useState } from "react";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { messageOf } from "@/lib/api/client";

/** 서버의 FILE_TOO_LARGE 기준과 같다. 업로드 전에 같은 문구로 먼저 막는다. */
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

/**
 * 사진 고르기·올리기를 맡는 공용 훅. 대상(가게·메뉴)이 이미 저장돼 있으면 고르는 즉시 올리고,
 * 아직 없으면 `file`로 들고 있다가 저장할 때 `saveWithPhoto`에 넘긴다.
 * @param upload 고르는 즉시 올릴 요청. 대상이 아직 저장되지 않았으면 null
 * @param onUploaded 즉시 올리기가 끝났을 때 최신 값을 받는 콜백
 */
export function usePhotoUpload<T>(
    upload: ((file: File) => Promise<T>) | null,
    onUploaded: (result: T) => void,
) {
    const { run, pending } = useAsyncAction();
    const [error, setError] = useState<string | null>(null);
    const [picked, setPicked] = useState<{ file: File; url: string } | null>(
        null,
    );

    /** 들고 있던 사진을 버린다. 저장이 끝난 뒤에 부른다. */
    function clear() {
        if (picked) {
            URL.revokeObjectURL(picked.url);
        }
        setPicked(null);
    }

    function pick(file: File) {
        if (file.size > MAX_IMAGE_BYTES) {
            setError("5MB 이하 사진만 올릴 수 있어요");
            return;
        }
        setError(null);
        if (!upload) {
            clear();
            setPicked({ file, url: URL.createObjectURL(file) });
            return;
        }
        run(() => upload(file))
            .then((result) => {
                if (result) {
                    onUploaded(result);
                }
            })
            .catch((err: unknown) =>
                setError(messageOf(err, "사진을 올리지 못했어요")),
            );
    }

    return {
        pick,
        clear,
        pending,
        error,
        /** 저장을 기다리는 사진. 없으면 null. */
        file: picked?.file ?? null,
        /** 저장을 기다리는 사진의 미리보기 주소. 없으면 null. */
        previewUrl: picked?.url ?? null,
    };
}

/**
 * 대상을 저장한 뒤 미리 고른 사진을 올린다. 사진만 실패하면 저장 결과를 유지하고 photoFailed로 알린다.
 */
export async function saveWithPhoto<T>(
    save: () => Promise<T>,
    photo: File | null,
    upload: (saved: T, photo: File) => Promise<T>,
): Promise<{ saved: T; photoFailed: boolean }> {
    const saved = await save();
    if (!photo) {
        return { saved, photoFailed: false };
    }
    try {
        return { saved: await upload(saved, photo), photoFailed: false };
    } catch {
        return { saved, photoFailed: true };
    }
}

/** 저장은 됐지만 사진만 올리지 못했을 때의 안내 문구. */
export const PHOTO_FAILED_MESSAGE =
    "저장했지만 사진은 올리지 못했어요. 사진을 다시 골라 주세요";
