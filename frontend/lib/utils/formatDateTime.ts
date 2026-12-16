/**
 * ISO 날짜·시각 문자열을 "HH:mm" 형태(24시간, 사용자 기기 시간대)로 바꾼다.
 * 로그인 잠금 해제 시각(lockedUntil), 비밀번호 설정 링크 만료 시각(expiresAt)에 쓴다.
 */
export function formatHourMinute(isoDateTime: string): string {
    const date = new Date(isoDateTime);
    const hours = date.getHours().toString().padStart(2, "0");
    const minutes = date.getMinutes().toString().padStart(2, "0");
    return `${hours}:${minutes}`;
}
