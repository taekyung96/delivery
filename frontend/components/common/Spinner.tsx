interface SpinnerProps {
    size?: "sm" | "md";
    /** 화면 로딩 문구 없이 단독으로 쓸 때 스크린리더에 읽힐 설명. 버튼 안에서 쓸 때는 비워 둔다(장식용). */
    label?: string;
    className?: string;
}

/** sm 16px(버튼 안·문구 옆), md 20px(단독 사용). */
const SIZE_CLASS: Record<"sm" | "md", string> = {
    sm: "size-4 border-2",
    md: "size-5 border-2",
};

/**
 * 공용 로딩 스피너 (ADR 0021). 버튼 안에서는 장식용(aria-hidden)으로 쓰고, 화면 로딩 문구를
 * 완전히 대신할 때는 label을 넘겨 role="status" + 숨은 설명으로 스크린리더에 알린다.
 * prefers-reduced-motion이면 돌지 않는다(motion-safe:animate-spin).
 */
export function Spinner({ size = "md", label, className = "" }: SpinnerProps) {
    const circle = (
        <span
            aria-hidden="true"
            className={`inline-block shrink-0 rounded-full border-current border-t-transparent motion-safe:animate-spin ${SIZE_CLASS[size]} ${className}`}
        />
    );
    if (!label) {
        return circle;
    }
    return (
        <span role="status" className="inline-flex items-center gap-2">
            {circle}
            <span className="sr-only">{label}</span>
        </span>
    );
}
