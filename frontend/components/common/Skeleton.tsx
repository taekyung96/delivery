import type { ReactNode } from "react";

export type SkeletonShape = "rect" | "circle";

interface SkeletonProps {
    /** rect(사각형, 기본) | circle(원). */
    shape?: SkeletonShape;
    className?: string;
}

/**
 * 목록·카드 영역을 불러오는 동안 실제 배치와 같은 자리에 놓는 회색 자리표시자(S2).
 * 흐르는 빛 효과가 있고 `prefers-reduced-motion`이면 멈춘다(globals.css `.skeleton-shimmer`).
 * 장식용이라 `aria-hidden`이다 — 스크린리더 안내는 감싸는 컨테이너의 `SkeletonGroup`이 맡는다.
 */
export function Skeleton({ shape = "rect", className = "" }: SkeletonProps) {
    return (
        <span
            aria-hidden="true"
            className={`skeleton-shimmer block shrink-0 bg-bg-muted ${
                shape === "circle" ? "rounded-full" : "rounded-md"
            } ${className}`}
        />
    );
}

interface SkeletonGroupProps {
    /** 스크린리더가 읽을 안내 문구 (예: "가게 목록을 불러오는 중이에요"). */
    label: string;
    children: ReactNode;
    className?: string;
}

/**
 * 여러 `Skeleton`을 묶는 컨테이너. `role="status"`·`aria-busy`로 로딩 중임을 알리고,
 * 숨은 문구(`sr-only`)로 스크린리더에도 안내한다.
 */
export function SkeletonGroup({
    label,
    children,
    className = "",
}: SkeletonGroupProps) {
    return (
        <div
            role="status"
            aria-busy="true"
            aria-label={label}
            className={className}
        >
            {children}
        </div>
    );
}
