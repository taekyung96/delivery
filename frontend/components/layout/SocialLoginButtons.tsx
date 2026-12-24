import type { ReactNode } from "react";
import { SOCIAL_PROVIDERS } from "@/lib/constants/socialLogin";

/**
 * 제공자 공식 심볼. 각 사 로그인 버튼 가이드의 모양·색을 그대로 쓴다(상표라 바꾸지 않는다).
 */
const PROVIDER_ICON: Record<string, ReactNode> = {
    kakao: (
        <svg
            viewBox="0 0 18 18"
            aria-hidden="true"
            className="size-5"
        >
            <path
                fill="#000000"
                d="M9 1.5C4.58 1.5 1 4.28 1 7.71c0 2.2 1.47 4.13 3.69 5.23l-.94 3.44c-.08.3.26.54.52.37l4.1-2.71c.2.02.41.03.63.03 4.42 0 8-2.78 8-6.36S13.42 1.5 9 1.5z"
            />
        </svg>
    ),
    naver: (
        <svg
            viewBox="0 0 20 20"
            aria-hidden="true"
            className="size-4"
        >
            <path
                fill="#FFFFFF"
                d="M13.56 10.7 6.17 0H0v20h6.44V9.3L13.83 20H20V0h-6.44z"
            />
        </svg>
    ),
    google: (
        <svg
            viewBox="0 0 18 18"
            aria-hidden="true"
            className="size-5"
        >
            <path
                fill="#4285F4"
                d="M17.64 9.2c0-.64-.06-1.25-.16-1.84H9v3.48h4.84a4.14 4.14 0 0 1-1.8 2.72v2.26h2.92c1.7-1.57 2.68-3.88 2.68-6.62z"
            />
            <path
                fill="#34A853"
                d="M9 18c2.43 0 4.47-.8 5.96-2.18l-2.92-2.26c-.8.54-1.84.86-3.04.86-2.34 0-4.32-1.58-5.03-3.7H.96v2.33A9 9 0 0 0 9 18z"
            />
            <path
                fill="#FBBC05"
                d="M3.97 10.72A5.4 5.4 0 0 1 3.68 9c0-.6.1-1.18.29-1.72V4.95H.96A9 9 0 0 0 0 9c0 1.45.35 2.83.96 4.05l3.01-2.33z"
            />
            <path
                fill="#EA4335"
                d="M9 3.58c1.32 0 2.5.45 3.44 1.35l2.58-2.58A9 9 0 0 0 .96 4.95l3.01 2.33C4.68 5.16 6.66 3.58 9 3.58z"
            />
        </svg>
    ),
};

/**
 * 간편 로그인 버튼 목록. 로그인 처리는 하지 않고 Spring의 OAuth2 인가 엔드포인트로
 * 전체 페이지 이동만 한다(next/link가 아닌 일반 a 태그).
 */
export function SocialLoginButtons({
    className = "px-6",
}: {
    className?: string;
} = {}) {
    return (
        <div className={`flex flex-col gap-2 ${className}`}>
            {SOCIAL_PROVIDERS.map((provider) => (
                <a
                    key={provider.id}
                    href={`/oauth2/authorization/${provider.id}`}
                    className={`relative flex h-12 items-center justify-center rounded-md text-body font-medium ${provider.colorClass}`}
                >
                    {/* 아이콘 크기가 달라도(네이버 16px) 같은 20px 칸 가운데에 두어 세 버튼의 아이콘 중심을 맞춘다 */}
                    <span className="absolute left-4 flex size-5 items-center justify-center">
                        {PROVIDER_ICON[provider.id]}
                    </span>
                    {provider.label}
                </a>
            ))}
        </div>
    );
}
