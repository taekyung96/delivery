/** 발송 실패 이유 코드 → 화면 문구. */
const MAIL_FAILURE_LABEL: Record<string, string> = {
    MAIL_DISABLED: "메일 설정이 없음",
    MailAuthenticationException: "메일 서버 로그인 실패",
    MailSendException: "메일 서버 연결 실패",
    UNKNOWN_RESULT: "결과를 확인할 수 없음",
};

export function mailFailureLabel(reason: string | null): string {
    if (!reason) {
        return "—";
    }
    return MAIL_FAILURE_LABEL[reason] ?? "보내지 못함";
}
