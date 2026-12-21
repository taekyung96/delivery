/**
 * 역할별 로그인 화면 경로.
 */
export const LOGIN_PATH = {
    CUSTOMER: "/login",
    OWNER: "/owner/login",
    ADMIN: "/admin/login",
} as const;

/**
 * 역할별 비밀번호 변경 화면 경로 (O7). 손님은 비밀번호가 없어 포함하지 않는다.
 */
export const PASSWORD_PATH = {
    OWNER: "/owner/password",
    ADMIN: "/admin/password",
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

/**
 * 현재 화면 경로에 맞는 비밀번호 변경 화면 경로. 비밀번호를 먼저 바꿔야 하는데(PASSWORD_CHANGE_REQUIRED)
 * 사장님·운영자 경로가 아니면(손님은 비밀번호가 없어 이 상황이 생기지 않는다) 로그인 화면으로 보낸다.
 */
export function passwordPathFor(pathname: string): string {
    if (pathname.startsWith("/admin")) {
        return PASSWORD_PATH.ADMIN;
    }
    if (pathname.startsWith("/owner")) {
        return PASSWORD_PATH.OWNER;
    }
    return loginPathFor(pathname);
}
