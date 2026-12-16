/**
 * 역할별 로그인 화면 경로.
 */
export const LOGIN_PATH = {
    CUSTOMER: "/login",
    OWNER: "/owner/login",
    ADMIN: "/admin/login",
} as const;

/**
 * 현재 화면 경로에 맞는 로그인 화면 경로. 사장님·운영자 경로가 아니면 손님 간편 로그인 화면으로 보낸다.
 */
export function loginPathFor(pathname: string): string {
    if (pathname.startsWith("/admin")) {
        return LOGIN_PATH.ADMIN;
    }
    if (pathname.startsWith("/owner")) {
        return LOGIN_PATH.OWNER;
    }
    return LOGIN_PATH.CUSTOMER;
}
