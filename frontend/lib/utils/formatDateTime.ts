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

/** ISO 날짜·시각 문자열을 "yyyy-MM-dd HH:mm:ss" 형태로 바꾼다. 로그인 이력에 쓴다. */
export function formatFullDateTimeSeconds(isoDateTime: string): string {
    return `${formatFullDateTime(isoDateTime)}:${pad2(new Date(isoDateTime).getSeconds())}`;
}

/* 아래 함수의 date는 서버가 주는 "yyyy-MM-dd" 달력 날짜다. 기기 시간대의 영향을 받지 않게 UTC로만 다룬다. */

const WEEKDAYS = ["일", "월", "화", "수", "목", "금", "토"];

/** 0(일)~6(토). */
export function dayOfWeek(date: string): number {
    return new Date(`${date}T00:00:00Z`).getUTCDay();
}

export function weekdayLabel(date: string): string {
    return WEEKDAYS[dayOfWeek(date)];
}

/** "2026년 12월 19일 토요일" */
export function formatKoreanDate(date: string): string {
    const [year, month, day] = date.split("-").map(Number);
    return `${year}년 ${month}월 ${day}일 ${weekdayLabel(date)}요일`;
}

export function addDays(date: string, days: number): string {
    const time = new Date(`${date}T00:00:00Z`).getTime() + days * 86_400_000;
    return new Date(time).toISOString().slice(0, 10);
}

/** "yyyy-MM" 달에 delta개월을 더한다. */
export function addMonths(month: string, delta: number): string {
    const [year, value] = month.split("-").map(Number);
    return new Date(Date.UTC(year, value - 1 + delta, 1))
        .toISOString()
        .slice(0, 7);
}

export function lastDayOfMonth(month: string): string {
    return addDays(`${addMonths(month, 1)}-01`, -1);
}

/** "yyyy-MM-dd" 형식의 실제로 있는 날짜인지 확인한다. */
export function isDate(value: string): boolean {
    const time = Date.parse(`${value}T00:00:00Z`);
    return !Number.isNaN(time) && new Date(time).toISOString().startsWith(value)
        ? value.length === 10
        : false;
}

/** from부터 to까지의 날 수(양 끝 포함). */
export function dayCount(from: string, to: string): number {
    return (Date.parse(to) - Date.parse(from)) / 86_400_000 + 1;
}
