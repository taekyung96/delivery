"use client";

import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { useAsyncAction } from "@/hooks/useAsyncAction";
import { useIdleLogout } from "@/hooks/useIdleLogout";
import { logout } from "@/lib/api/auth";
import { LOGIN_PATH } from "@/lib/constants/authRoutes";
import { formatIdleDuration } from "@/lib/utils/idleLogout";
import { leaveWithoutAsking } from "@/lib/utils/leavePage";

/** 운영자 자동 로그아웃과 1분 전 경고 창. */
export function IdleLogout() {
    const { secondsLeft, minutes, extend, extending, error } = useIdleLogout();
    const { run, pending } = useAsyncAction();

    if (secondsLeft === null) {
        return null;
    }

    async function handleLogout() {
        await run(async () => {
            try {
                await logout();
            } catch {
                // 무시: 실패해도 로그인 화면으로는 보낸다
            }
            leaveWithoutAsking(LOGIN_PATH.ADMIN);
        });
    }

    return (
        // 버튼을 눌러야만 연장되므로 배경·Esc로 닫히지 않는다
        <Dialog open onClose={() => {}} closeDisabled title="곧 로그아웃돼요">
            <p className="text-body-sm text-text-secondary">
                {formatIdleDuration(minutes)} 가까이 사용하지 않았어요. 계속
                쓰려면 아래 버튼을 눌러 주세요.
            </p>
            <div
                role="timer"
                className="flex flex-col items-center rounded-lg bg-bg-muted p-4"
            >
                <strong className="text-title-1 tabular-nums">
                    {secondsLeft}초
                </strong>
                <span className="text-body-sm text-text-secondary">
                    뒤에 자동으로 로그아웃돼요
                </span>
            </div>
            {/* 매초 읽지 않도록 창이 뜰 때와 10초 남았을 때만 문구가 바뀐다 */}
            <p aria-live="assertive" className="sr-only">
                {secondsLeft > 10
                    ? "1분 안에 자동으로 로그아웃돼요"
                    : "10초 뒤에 자동으로 로그아웃돼요"}
            </p>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            <div className="flex flex-col-reverse gap-2 md:flex-row">
                <Button
                    variant="secondary"
                    size="medium"
                    className="md:flex-1"
                    onClick={handleLogout}
                    loading={pending}
                >
                    로그아웃
                </Button>
                <Button
                    data-autofocus
                    size="medium"
                    className="md:flex-1"
                    onClick={extend}
                    loading={extending}
                >
                    계속 사용하기
                </Button>
            </div>
        </Dialog>
    );
}
