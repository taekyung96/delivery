export type NoticeBoxVariant = "warn" | "info";

interface NoticeBoxProps {
    /** warn: 잠금·정지 경고(role="alert"), info: 비밀번호 변경 사유 같은 일반 안내(role="status"). */
    variant: NoticeBoxVariant;
    title: string;
    description: string;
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
 * 로그인 잠금·계정 정지 경고, 비밀번호 변경 사유 안내에 쓰는 상자.
 */
export function NoticeBox({ variant, title, description }: NoticeBoxProps) {
    const classes = VARIANT_CLASS[variant];
    return (
        <div
            role={variant === "warn" ? "alert" : "status"}
            className={`flex flex-col gap-1 rounded-md px-4 py-3 ${classes.box}`}
        >
            <strong className={`text-label ${classes.title}`}>{title}</strong>
            <span className={`text-caption ${classes.description}`}>
                {description}
            </span>
        </div>
    );
}
