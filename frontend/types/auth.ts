/**
 * 사용자 역할. backend UserRole과 짝을 이룬다.
 */
export type UserRole = "CUSTOMER" | "OWNER" | "ADMIN";

/**
 * 로그인 직후 비밀번호 변경이 필요한 사유. backend PasswordChangeReason과 짝을 이룬다 (S2·S3).
 * EXPIRED: 바꾼 지 90일 경과, INITIAL: 운영자가 만들어 준 초기 비밀번호로 첫 로그인.
 */
export type PasswordChangeReason = "EXPIRED" | "INITIAL";

/**
 * 로그인한 사용자 정보. backend AuthUserResponseVo와 짝을 이룬다.
 */
export interface AuthUser {
    userId: number;
    userName: string;
    userRole: UserRole;
    /** 지금 막아야 할 때만 값이 있다. */
    passwordChangeReason: PasswordChangeReason | null;
    /** 비밀번호 만료 일시(안내용). 비밀번호가 없으면 null. */
    passwordExpiresAt: string | null;
}

/**
 * 이메일 로그인 요청. backend AuthLoginRequestVo와 짝을 이룬다.
 */
export interface LoginRequest {
    email: string;
    password: string;
}

/**
 * 로그인한 회원의 비밀번호 변경 요청. backend AuthPasswordChangeRequestVo와 짝을 이룬다.
 */
export interface PasswordChangeRequest {
    currentPassword: string;
    newPassword: string;
}

/**
 * 비밀번호 설정 링크 확인 응답. backend AuthPasswordSetupInfoResponseVo와 짝을 이룬다.
 */
export interface PasswordSetupInfo {
    userName: string;
    expiresAt: string;
}

/**
 * 비밀번호 설정 요청. backend AuthPasswordSetupRequestVo와 짝을 이룬다.
 */
export interface PasswordSetupRequest {
    token: string;
    newPassword: string;
}

/**
 * 비밀번호 설정 완료 응답. backend AuthPasswordSetupResponseVo와 짝을 이룬다. 로그인시키지 않아 토큰이 없다.
 */
export interface PasswordSetupResult {
    userName: string;
}

/** 비밀번호 통과 뒤 남은 2차 인증 단계. backend OtpStep과 짝을 이룬다. */
export type OtpStep = "CODE" | "SETUP";

/**
 * 로그인 응답. backend AuthLoginResponseVo와 짝을 이룬다. 2차 인증이 필요하면 user가 null이다.
 */
export interface LoginResponse {
    user: AuthUser | null;
    otpStep: OtpStep | null;
}

/** 인증 앱 연결에 쓰는 비밀값. 저장하거나 외부로 보내지 않는다. */
export interface OtpSetup {
    otpauthUri: string;
    secretKey: string;
}

/** 인증 앱 연결 완료. 복구 코드는 이때 한 번만 받는다. */
export interface OtpConfirmResult {
    recoveryCodes: string[];
    user: AuthUser | null;
}
