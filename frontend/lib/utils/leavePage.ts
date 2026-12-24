/** 확인 창 없이 화면을 떠나야 하는 경우(자동 로그아웃, 이미 확인받은 로그아웃)를 저장 확인 훅에 알린다. */
let forced = false;

export function isForcedLeave(): boolean {
    return forced;
}

export function leaveWithoutAsking(url: string): void {
    forced = true;
    window.location.replace(url);
}
