/**
 * 역할별 로그인 화면 경로.
 */
export const LOGIN_PATH = {
    OWNER: "/owner/login",
    ADMIN: "/admin/login",
} as const;

/**
 * 현재 화면 경로에 맞는 로그인 화면 경로. 손님 로그인 화면은 간편 로그인 작업 때 추가한다.
 */
export function loginPathFor(pathname: string): string {
    if (pathname.startsWith("/admin")) {
        return LOGIN_PATH.ADMIN;
    }
    if (pathname.startsWith("/owner")) {
        return LOGIN_PATH.OWNER;
    }
    return "/";
}
