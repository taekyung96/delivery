/**
 * 사용자 역할. backend UserRole과 짝을 이룬다.
 */
export type UserRole = "CUSTOMER" | "OWNER" | "ADMIN";

/**
 * 로그인한 사용자 정보. backend AuthUserResponseVo와 짝을 이룬다.
 */
export interface AuthUser {
    userId: number;
    userName: string;
    userRole: UserRole;
}

/**
 * 이메일 로그인 요청. backend AuthLoginRequestVo와 짝을 이룬다.
 */
export interface LoginRequest {
    email: string;
    password: string;
}
