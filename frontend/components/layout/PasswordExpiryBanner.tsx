"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { NoticeBox } from "@/components/common/NoticeBox";
import { useAuth } from "@/hooks/useAuth";
import { PASSWORD_PATH } from "@/lib/constants/authRoutes";
import { formatSeoulDate } from "@/lib/utils/seoulTime";

/** 만료 며칠 전부터 알리는지. */
const NOTICE_DAYS = 7;

/** 사장님 홈의 비밀번호 90일 안내. 7일 전부터 남은 날을, 지난 뒤에는 지났다고 알린다. */
export function PasswordExpiryBanner() {
    const { user } = useAuth();
    const [now] = useState(() => Date.now());
    if (!user?.passwordExpiresAt) {
        return null;
    }

    const expiresDate = formatSeoulDate(user.passwordExpiresAt);
    const today = formatSeoulDate(new Date(now).toISOString());
    const days = (Date.parse(expiresDate) - Date.parse(today)) / 86_400_000;
    const over = Date.parse(user.passwordExpiresAt) < now;
    if (!over && days > NOTICE_DAYS) {
        return null;
    }
    const when = days > 0 ? `${days}일 뒤 ${expiresDate}에` : "오늘";

    return (
        <NoticeBox
            variant="info"
            stackAction
            title={
                over
                    ? "비밀번호를 바꾼 지 90일이 지났어요"
                    : "비밀번호를 바꿔 주세요"
            }
            description={
                over
                    ? "지금 하던 일은 계속할 수 있어요. 다음에 로그인할 때는 먼저 비밀번호를 바꿔야 해요."
                    : `${when} 바꾼 지 90일이 돼요. 그 뒤에 새로 로그인하면 먼저 비밀번호를 바꿔야 해요.`
            }
            action={
                <Button
                    variant="outline"
                    size="medium"
                    className="shrink-0"
                    // 비밀번호 화면의 입력값이 남지 않도록 하드 이동한다
                    onClick={() => window.location.assign(PASSWORD_PATH.OWNER)}
                >
                    비밀번호 바꾸기
                </Button>
            }
        />
    );
}
