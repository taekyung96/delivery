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

/** 두 자리로 맞춰 자른다(월·일·시·분 공용). */
function pad2(value: number): string {
    return value.toString().padStart(2, "0");
}

/**
 * ISO 날짜·시각 문자열을 "yyyy-MM-dd" 형태로 바꾼다. 운영자 사장님 상세의 등록일 등에 쓴다.
 */
export function formatFullDate(isoDateTime: string): string {
    const date = new Date(isoDateTime);
    return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;
}

/**
 * ISO 날짜·시각 문자열을 "yyyy-MM-dd HH:mm" 형태로 바꾼다. 운영자 사장님 상세의 비밀번호 설정일·
 * 마지막 로그인 등 연도까지 보여줄 때 쓴다.
 */
export function formatFullDateTime(isoDateTime: string): string {
    return `${formatFullDate(isoDateTime)} ${formatHourMinute(isoDateTime)}`;
}

/**
 * ISO 날짜·시각 문자열을 "MM-dd" 형태(연도 생략)로 바꾼다. 운영자 사장님 목록의 등록일 등에 쓴다.
 */
export function formatShortDate(isoDateTime: string): string {
    const date = new Date(isoDateTime);
    return `${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`;
}

/**
 * ISO 날짜·시각 문자열을 "MM-dd HH:mm" 형태(연도 생략)로 바꾼다. 운영자 사장님 목록의 마지막 로그인,
 * 상세의 최근 로그인 기록 등에 쓴다.
 */
export function formatShortDateTime(isoDateTime: string): string {
    return `${formatShortDate(isoDateTime)} ${formatHourMinute(isoDateTime)}`;
}

/** 시각(ms)을 "오후 7:42" 형태로 바꾼다. 조리 완료 예상 시각에 쓴다. */
export function formatKoreanTime(time: number): string {
    return new Date(time).toLocaleTimeString("ko-KR", {
        hour: "numeric",
        minute: "2-digit",
    });
}

/** 기준 시각까지 지난 분. 기기 시계가 서버보다 느려 음수가 되면 0으로 본다. */
export function minutesBetween(isoDateTime: string, now: number): number {
    return Math.max(
        0,
        Math.floor((now - new Date(isoDateTime).getTime()) / 60000),
    );
}
