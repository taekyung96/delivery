/**
 * 로그인 실패 사유 코드를 화면 문구로 바꾼다 (backend tb_user_login_history.failure_reason 코드 그대로 받는다).
 * 라벨 분기는 이 한 곳에만 둔다.
 */
export function loginFailureLabel(failureReason: string | null): string {
    switch (failureReason) {
        case "BAD_CREDENTIALS":
        case "LOCK_STARTED":
            return "비밀번호 틀림";
        case "LOCKED":
            return "잠김 중 시도";
        case "PASSWORD_CHANGE_MISMATCH":
            return "현재 비밀번호 틀림(변경)";
        default:
            return failureReason ?? "";
    }
}
