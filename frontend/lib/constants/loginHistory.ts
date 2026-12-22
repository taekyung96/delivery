import type { LoginType, UserRole } from "@/types/adminQuery";

export const USER_ROLE_LABEL: Record<UserRole, string> = {
    CUSTOMER: "손님",
    OWNER: "사장님",
    ADMIN: "운영자",
};

/** 이메일이 없는 간편 로그인의 이메일 칸 문구. */
export const SOCIAL_LOGIN_LABEL: Record<Exclude<LoginType, "EMAIL">, string> = {
    KAKAO: "카카오 로그인",
    NAVER: "네이버 로그인",
    GOOGLE: "Google 로그인",
};
