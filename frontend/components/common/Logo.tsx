import { SERVICE_NAME } from "@/lib/constants/service";

export type LogoSize = "sidebar" | "medium" | "title" | "large";

/** 크기별 심볼·글자 크기. sidebar는 펼친 왼쪽 메뉴·서랍, medium은 사장님·운영자 로그인 카드, title은 손님 PC(로그인 카드·헤더), large는 손님 모바일 로그인. */
const SIZE_CLASS: Record<LogoSize, { mark: string; text: string }> = {
    sidebar: { mark: "size-7", text: "text-heading" },
    medium: { mark: "size-8", text: "text-heading" },
    title: { mark: "size-8", text: "text-title-3" },
    large: { mark: "size-10", text: "text-display" },
};

interface LogoProps {
    size?: LogoSize;
    /** 글자 없이 심볼만 보인다(접힌 왼쪽 메뉴). 서비스 이름은 화면 낭독기용으로 남긴다. */
    markOnly?: boolean;
}

/**
 * 서비스 로고. 배달 상자와 속도선 심볼 + 서비스 이름 글자.
 * 로고를 쓰는 곳은 모두 이 컴포넌트를 쓴다. 로고가 바뀌면 이 파일만 고친다.
 */
export function Logo({ size = "medium", markOnly = false }: LogoProps) {
    const { mark, text } = SIZE_CLASS[size];

    return (
        <span className="inline-flex items-center gap-2">
            <svg
                viewBox="0 0 40 40"
                aria-hidden="true"
                className={`${mark} shrink-0`}
            >
                <rect width="40" height="40" rx="10" className="fill-primary" />
                {/* 속도선: 달리는 배달을 나타낸다 */}
                <g
                    className="stroke-white"
                    strokeWidth="2.4"
                    strokeLinecap="round"
                    fill="none"
                >
                    <line x1="7" y1="16" x2="12" y2="16" />
                    <line x1="9" y1="20.5" x2="12" y2="20.5" />
                    <line x1="7" y1="25" x2="12" y2="25" />
                </g>
                {/* 배달 상자 */}
                <rect
                    x="15"
                    y="12"
                    width="18"
                    height="17"
                    rx="3.5"
                    className="fill-white"
                />
                <g
                    className="stroke-primary"
                    strokeWidth="2"
                    strokeLinecap="round"
                    fill="none"
                >
                    <line x1="15" y1="17.5" x2="33" y2="17.5" />
                    <line x1="24" y1="12" x2="24" y2="17.5" />
                </g>
            </svg>
            <span
                className={
                    markOnly
                        ? "sr-only"
                        : `${text} font-bold tracking-tight text-text-primary`
                }
            >
                {SERVICE_NAME}
            </span>
        </span>
    );
}
