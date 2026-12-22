"use client";

import { useState } from "react";

export type PictureFrameShape = "video" | "square";

interface PictureFrameProps {
    /** 사진 주소. 없으면(null·undefined) 회색 칸을 보여준다. */
    src?: string | null;
    alt: string;
    /** 사진이 없거나 불러오기에 실패했을 때 칸 안에 보여줄 안내 문구 */
    placeholderLabel: string;
    /** video(기본, 16:9 + w-full로 꽉 채움) | square(정사각, 크기는 className의 size-*로 정한다) */
    shape?: PictureFrameShape;
    className?: string;
}

/** shape별 기본 비율·너비. square는 너비를 강제하지 않아 className의 size-*가 그대로 적용된다. */
const SHAPE_CLASS: Record<PictureFrameShape, string> = {
    video: "aspect-video w-full",
    square: "aspect-square",
};

/**
 * 비율이 고정된 사진 칸. 사진이 없거나 불러오기에 실패하면 회색 자리 표시로 바뀐다.
 * 가게 대표 사진(video, 기본값)뿐 아니라 메뉴 목록 썸네일·수정 패널 사진(square)에도 재사용한다.
 */
export function PictureFrame({
    src,
    alt,
    placeholderLabel,
    shape = "video",
    className = "",
}: PictureFrameProps) {
    const [failedSrc, setFailedSrc] = useState<string | null>(null);
    const showPlaceholder = !src || src === failedSrc;

    return (
        <div
            data-picture-slot={showPlaceholder ? "" : undefined}
            className={`${SHAPE_CLASS[shape]} overflow-hidden rounded-md bg-bg-muted ${className}`}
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
                    onError={() => setFailedSrc(src)}
                />
            )}
        </div>
    );
}
