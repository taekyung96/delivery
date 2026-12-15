/**
 * 회원 역할. backend MemberRole과 짝을 이룬다.
 */
export type MemberRole = "CUSTOMER" | "OWNER" | "ADMIN";

/**
 * 로그인한 회원 정보. backend AuthMemberResponseVo와 짝을 이룬다.
 */
export interface AuthMember {
    memberId: number;
    nickname: string;
    role: MemberRole;
}

/**
 * 이메일 로그인 요청. backend AuthLoginRequestVo와 짝을 이룬다.
 */
export interface LoginRequest {
    email: string;
    password: string;
}
