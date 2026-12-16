/**
 * 간편 로그인 제공자 한 개.
 */
export interface SocialProvider {
    /** Spring OAuth2 registrationId. `/oauth2/authorization/{id}`로 이동할 때 쓴다 */
    id: string;
    label: string;
    /** 버튼 배경·글자 Tailwind 클래스 */
    colorClass: string;
}

// 이번 PR(①)은 카카오만 연다. 네이버·구글은 PR ②·③에서 한 줄씩 추가한다.
export const SOCIAL_PROVIDERS: SocialProvider[] = [
    {
        id: "kakao",
        label: "카카오로 시작하기",
        colorClass: "bg-kakao text-kakao-text",
    },
];
