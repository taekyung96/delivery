import type { ReactNode } from "react";

export type NoticeBoxVariant = "warn" | "info";

interface NoticeBoxProps {
    /** warn: 잠금·정지 경고(role="alert"), info: 비밀번호 변경 사유 같은 일반 안내(role="status"). */
    variant: NoticeBoxVariant;
    title: string;
    description: string;
    /** 왼쪽 아이콘과 오른쪽 동작 버튼 (선택). */
    icon?: ReactNode;
    action?: ReactNode;
    /** 768px 미만에서 동작 버튼을 글 아래에 꽉 차게 둔다. */
    stackAction?: boolean;
    /** 기본값(warn=alert, info=status) 대신 쓸 role. */
    role?: "alert" | "status";
}

/** 변형별 배경·글자색. warn은 warning 토큰, info는 primary-surface 톤(파란 안내 상자)을 쓴다. */
const VARIANT_CLASS: Record<
    NoticeBoxVariant,
    { box: string; title: string; description: string }
> = {
    warn: {
        box: "bg-warning-surface",
        title: "text-warning-strong-text",
        description: "text-warning-text",
    },
    info: {
        box: "bg-primary-surface",
        title: "text-text-primary",
        description: "text-text-secondary",
    },
};

/**
 * 로그인 잠금·계정 정지 경고, 비밀번호 변경 사유 안내, 주문 보드의 연결·알림음 안내에 쓰는 상자.
 */
export function NoticeBox({
    variant,
    title,
    description,
    icon,
    action,
    stackAction = false,
    role = variant === "warn" ? "alert" : "status",
}: NoticeBoxProps) {
    const classes = VARIANT_CLASS[variant];
    return (
        <div
            role={role}
            className={`flex gap-3 rounded-md px-4 py-3 ${stackAction ? "flex-col md:flex-row md:items-center" : "items-center"} ${classes.box}`}
        >
            {icon}
            <span className="flex min-w-0 flex-1 flex-col gap-1">
                <strong className={`text-label ${classes.title}`}>
                    {title}
                </strong>
                <span className={`text-caption ${classes.description}`}>
                    {description}
                </span>
            </span>
            {action}
        </div>
    );
}
