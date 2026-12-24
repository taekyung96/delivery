/**
 * 간편 로그인 제공자 한 개.
 */
export interface SocialProvider {
    /** Spring OAuth2 registrationId. `/oauth2/authorization/{id}`로 이동할 때 쓴다 */
    id: string;
    label: string;
    /** 내 정보에 보여 주는 가입 방법 */
    loginLabel: string;
    /** 버튼 배경·글자 Tailwind 클래스 */
    colorClass: string;
}

// 시안 Login.dc.html 순서·색 그대로. 제공자를 추가하면 백엔드 yml·OAuthUserInfo와 함께 한 줄 추가한다.
export const SOCIAL_PROVIDERS: SocialProvider[] = [
    {
        id: "kakao",
        label: "카카오로 시작하기",
        loginLabel: "카카오로 로그인",
        colorClass: "bg-kakao text-kakao-text",
    },
    {
        id: "naver",
        label: "네이버로 시작하기",
        loginLabel: "네이버로 로그인",
        colorClass: "bg-naver text-white",
    },
    {
        id: "google",
        label: "Google로 시작하기",
        loginLabel: "Google로 로그인",
        colorClass: "border border-border-strong bg-white text-text-primary",
    },
];
