/** 운영자 자동 로그아웃에서 화면끼리 함께 쓰는 값. 토큰이나 개인정보는 저장하지 않는다. */

/** 자동 로그아웃 뒤에 가는 주소. */
export const IDLE_LOGIN_URL = "/admin/login?reason=idle";

/** 마지막으로 받은 기준 시간(분). localStorage에 두고 탭끼리 함께 쓴다. */
export const IDLE_MINUTES_KEY = "admin-idle:minutes";

/** 로그아웃한 탭이 보던 화면과 기준 시간. sessionStorage에 둔다. */
const NOTICE_KEY = "admin-idle:notice";

export interface IdleNotice {
    path?: string;
    minutes?: number;
}

/** 60 → "1시간", 90 → "1시간 30분", 10 → "10분". */
export function formatIdleDuration(minutes: number): string {
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    return [hours && `${hours}시간`, rest && `${rest}분`]
        .filter(Boolean)
        .join(" ");
}

/** 다시 로그인했을 때 돌아올 화면을 남긴다. 검색 조건은 남기지 않는다. */
export function rememberIdleNotice(): void {
    try {
        const notice: IdleNotice = {
            path: window.location.pathname,
            minutes:
                Number(localStorage.getItem(IDLE_MINUTES_KEY)) || undefined,
        };
        sessionStorage.setItem(NOTICE_KEY, JSON.stringify(notice));
    } catch {
        // 저장소를 쓸 수 없으면 안내 문구만 일반 문구가 된다
    }
}

/** 로그인 화면의 안내에 쓸 저장 문자열. reason=idle일 때만 값이 있다. */
export function readIdleNotice(): string | null {
    if (new URLSearchParams(window.location.search).get("reason") !== "idle") {
        return null;
    }
    try {
        return sessionStorage.getItem(NOTICE_KEY) ?? "{}";
    } catch {
        return "{}";
    }
}

/** 돌아갈 화면이 운영자 화면일 때만 그 경로를 쓴다. */
export function returnPathOf(notice: IdleNotice, fallback: string): string {
    const path = notice.path;
    return path &&
        /^\/admin(\/|$)/.test(path) &&
        !/^\/admin\/(login|password)/.test(path)
        ? path
        : fallback;
}
