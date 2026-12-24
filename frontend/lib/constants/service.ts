/**
 * 서비스 화면 표시 이름. 바꿀 일이 생기면 이 한 곳만 고친다.
 */
export const SERVICE_NAME = "Delivery";

/** 약관과 개인정보 처리방침에 보이는 운영자 정보. 외부에 공개하기 전에 실제 값으로 채운다. */
export const OPERATOR = {
    name: "[운영자 이름]",
    email: "[문의 이메일]",
    legalEffectiveDate: "[시행일]",
} as const;
