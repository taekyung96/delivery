/** 간편 로그인 뒤 돌아갈 화면 경로. 로그인은 "/"로 돌아오므로 거기서 이어서 옮긴다. */
const STORAGE_KEY = "login-return";

export function saveLoginReturn(path: string): void {
    try {
        sessionStorage.setItem(STORAGE_KEY, path);
    } catch {}
}

/** 지금 보고 있는 화면으로 돌아오게 한다. */
export function saveCurrentPath(): void {
    saveLoginReturn(window.location.pathname + window.location.search);
}

export function clearLoginReturn(): void {
    try {
        sessionStorage.removeItem(STORAGE_KEY);
    } catch {}
}

/** 저장한 경로. 우리 사이트 안의 경로가 아니면 null. */
export function readLoginReturn(): string | null {
    try {
        const path = sessionStorage.getItem(STORAGE_KEY);
        return path && /^\/(?![/\\])/.test(path) ? path : null;
    } catch {
        return null;
    }
}
