/** 서버의 전화번호 형식(TextUtils.PHONE_PATTERN)과 같은 규칙. */
export function isPhone(value: string): boolean {
    return /^0\d{1,2}-?\d{3,4}-?\d{4}$/.test(value);
}
