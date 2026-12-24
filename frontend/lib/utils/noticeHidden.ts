/*
 * 사장님 홈 공지 모달을 숨긴 기록. 회원별 키로 둔다.
 * '오늘 하루 보지 않기'는 localStorage(서울 자정까지), '닫기'는 sessionStorage(다음 로그인까지)에 남긴다.
 * 저장소를 쓸 수 없으면(예외) 기록 없이 그냥 띄운다.
 */
import { nextSeoulMidnight } from "@/lib/utils/seoulTime";

const TODAY_PREFIX = "notice-hidden-today:";
const CLOSED_PREFIX = "notice-closed:";

/** 저장된 JSON. 없거나 못 읽으면 null. */
function read(storage: () => Storage, key: string): unknown {
    try {
        return JSON.parse(storage().getItem(key) ?? "null");
    } catch {
        return null;
    }
}

function write(storage: () => Storage, key: string, value: unknown): void {
    try {
        storage().setItem(key, JSON.stringify(value));
    } catch {
        // 저장하지 못하면 다음에 다시 뜬다
    }
}

/** 공지 ID → 숨김이 끝나는 시각(ms). 지난 것은 버린다. */
function hiddenToday(userId: number, now: number): Record<string, number> {
    const saved = read(() => localStorage, TODAY_PREFIX + userId);
    if (typeof saved !== "object" || saved === null) {
        return {};
    }
    return Object.fromEntries(
        Object.entries(saved as Record<string, number>).filter(
            ([, until]) => until > now,
        ),
    );
}

function closed(userId: number): number[] {
    const saved = read(() => sessionStorage, CLOSED_PREFIX + userId);
    return Array.isArray(saved) ? (saved as number[]) : [];
}

/** 숨기지 않은 공지만 남긴다. */
export function visibleNotices<T extends { noticeId: number }>(
    userId: number,
    notices: T[],
    now: number = Date.now(),
): T[] {
    const today = hiddenToday(userId, now);
    const closedIds = closed(userId);
    return notices.filter(
        ({ noticeId }) => !(noticeId in today) && !closedIds.includes(noticeId),
    );
}

/** 서울 자정까지 숨긴다. */
export function hideNoticesToday(
    userId: number,
    noticeIds: number[],
    now: number = Date.now(),
): void {
    const until = nextSeoulMidnight(now);
    write(() => localStorage, TODAY_PREFIX + userId, {
        ...hiddenToday(userId, now),
        ...Object.fromEntries(noticeIds.map((id) => [id, until])),
    });
}

/** 다음 로그인까지 숨긴다. */
export function closeNotices(userId: number, noticeIds: number[]): void {
    write(() => sessionStorage, CLOSED_PREFIX + userId, [
        ...new Set([...closed(userId), ...noticeIds]),
    ]);
}

/** 로그인에 성공하면 '닫기' 기록을 지운다. */
export function forgetClosedNotices(): void {
    try {
        for (let i = sessionStorage.length - 1; i >= 0; i--) {
            const key = sessionStorage.key(i);
            if (key?.startsWith(CLOSED_PREFIX)) {
                sessionStorage.removeItem(key);
            }
        }
    } catch {
        // 저장소를 못 쓰면 지울 기록도 없다
    }
}
