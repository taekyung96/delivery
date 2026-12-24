/* 공지의 게시 기간과 '오늘 하루'는 기기 시간대와 상관없이 서울 시각으로 다룬다. 서울은 서머타임이 없어 +09:00 고정이다. */

import { addDays } from "@/lib/utils/formatDateTime";
import type { DatePeriod } from "@/types/period";

const SEOUL_OFFSET_MS = 9 * 60 * 60 * 1000;
const DAY_MS = 24 * 60 * 60 * 1000;

/** ISO 시각을 날짜·시간 칸의 값(서울 시각 "yyyy-MM-ddTHH:mm")으로 바꾼다. */
export function toSeoulInput(iso: string): string {
    return new Date(Date.parse(iso) + SEOUL_OFFSET_MS)
        .toISOString()
        .slice(0, 16);
}

/** 날짜·시간 칸의 값을 서울 시각으로 읽어 서버에 보낼 ISO 문자열로 바꾼다. */
export function fromSeoulInput(value: string): string {
    return `${value}:00+09:00`;
}

/** 서울 시각 "yyyy-MM-dd HH:mm". */
export function formatSeoulDateTime(iso: string): string {
    return toSeoulInput(iso).replace("T", " ");
}

/** 서울 날짜 "yyyy-MM-dd". */
export function formatSeoulDate(iso: string): string {
    return toSeoulInput(iso).slice(0, 10);
}

/** 서울의 오늘 날짜 "yyyy-MM-dd". */
export function seoulToday(): string {
    return formatSeoulDate(new Date().toISOString());
}

/** 서울의 오늘을 포함한 최근 days일. */
export function recentPeriod(days: number): DatePeriod {
    const to = seoulToday();
    return { from: addDays(to, 1 - days), to };
}

/** 지금 다음에 오는 서울 자정(ms). */
export function nextSeoulMidnight(now: number): number {
    return (
        (Math.floor((now + SEOUL_OFFSET_MS) / DAY_MS) + 1) * DAY_MS -
        SEOUL_OFFSET_MS
    );
}
