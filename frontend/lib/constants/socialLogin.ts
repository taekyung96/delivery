/**
 * 간편 로그인 제공자 한 개.
 */
export interface SocialProvider {
    /** Spring OAuth2 registrationId. `/oauth2/authorization/{id}`로 이동할 때 쓴다 */
    id: string;
    label: string;
    /** 내 정보에 보여 주는 가입 방법 */
    loginLabel: string;
    /** 탈퇴한 뒤 제공자 쪽 연결을 끊는 방법 */
    disconnectGuide: string;
    /** 버튼 배경·글자 Tailwind 클래스 */
    colorClass: string;
}

// 시안 Login.dc.html 순서·색 그대로. 제공자를 추가하면 백엔드 yml·OAuthUserInfo와 함께 한 줄 추가한다.
export const SOCIAL_PROVIDERS: SocialProvider[] = [
    {
        id: "kakao",
        label: "카카오로 시작하기",
        loginLabel: "카카오로 로그인",
        disconnectGuide:
            "카카오에 남은 연결은 카카오 계정의 ‘연결된 서비스 관리’에서 끊을 수 있어요.",
        colorClass: "bg-kakao text-kakao-text",
    },
    {
        id: "naver",
        label: "네이버로 시작하기",
        loginLabel: "네이버로 로그인",
        disconnectGuide:
            "네이버에 남은 연결은 네이버 계정 설정의 연결된 서비스에서 끊을 수 있어요.",
        colorClass: "bg-naver text-white",
    },
    {
        id: "google",
        label: "Google로 시작하기",
        loginLabel: "Google로 로그인",
        disconnectGuide:
            "Google에 남은 연결은 Google 계정 설정의 연결된 앱에서 끊을 수 있어요.",
        colorClass: "border border-border-strong bg-white text-text-primary",
    },
];
