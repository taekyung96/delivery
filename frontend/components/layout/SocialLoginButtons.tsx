import { SOCIAL_PROVIDERS } from "@/lib/constants/socialLogin";

/**
 * 간편 로그인 버튼 목록. 로그인 처리는 하지 않고 Spring의 OAuth2 인가 엔드포인트로
 * 전체 페이지 이동만 한다(next/link가 아닌 일반 a 태그).
 */
export function SocialLoginButtons() {
    return (
        <div className="flex flex-col gap-3 px-6">
            {SOCIAL_PROVIDERS.map((provider) => (
                <a
                    key={provider.id}
                    href={`/oauth2/authorization/${provider.id}`}
                    className={`flex h-14 items-center justify-center rounded-lg text-subheading font-bold ${provider.colorClass}`}
                >
                    {provider.label}
                </a>
            ))}
        </div>
    );
}
