"use client";

import { useState } from "react";

interface PictureFrameProps {
    /** 사진 주소. 없으면(null·undefined) 회색 칸을 보여준다. */
    src?: string | null;
    alt: string;
    /** 사진이 없거나 불러오기에 실패했을 때 칸 안에 보여줄 안내 문구 */
    placeholderLabel: string;
    className?: string;
}

/**
 * 비율이 고정된 사진 칸. 사진이 없거나 불러오기에 실패하면 회색 자리 표시로 바뀐다.
 * 가게 대표 사진뿐 아니라 메뉴 사진에도 재사용한다.
 */
export function PictureFrame({
    src,
    alt,
    placeholderLabel,
    className = "",
}: PictureFrameProps) {
    const [failed, setFailed] = useState(false);
    const showPlaceholder = !src || failed;

    return (
        <div
            data-picture-slot={showPlaceholder ? "" : undefined}
            className={`aspect-video w-full overflow-hidden rounded-md bg-bg-muted ${className}`}
        >
            {showPlaceholder ? (
                <div className="flex size-full items-center justify-center text-caption text-text-tertiary">
                    {placeholderLabel}
                </div>
            ) : (
                // eslint-disable-next-line @next/next/no-img-element -- 백엔드 상대경로라 Next Image 최적화 대상이 아니다
                <img
                    src={src}
                    alt={alt}
                    className="size-full object-cover"
                    onError={() => setFailed(true)}
                />
            )}
        </div>
    );
}
