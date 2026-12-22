"use client";

export type SwitchTone = "primary" | "danger";

interface SwitchProps {
    checked: boolean;
    onChange: (checked: boolean) => void;
    /** 스크린리더용 이름 (aria-label). 화면에 보이는 라벨이 따로 있을 때도 넣는다. */
    label: string;
    disabled?: boolean;
    /** on일 때 색 — primary(기본, 가게 영업 상태) | danger(품절처럼 켜짐이 부정적인 상태). */
    tone?: SwitchTone;
}

/** tone별 on 색. off는 항상 같은 회색(border-strong)이다. */
const TONE_ON_CLASS: Record<SwitchTone, string> = {
    primary: "bg-primary",
    danger: "bg-danger",
};

/**
 * on/off 전환 스위치. 네이티브 button이라 Space·Enter로도 조작된다.
 * role="switch"·aria-checked로 상태를 알린다.
 */
export function Switch({
    checked,
    onChange,
    label,
    disabled,
    tone = "primary",
}: SwitchProps) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={checked}
            aria-label={label}
            disabled={disabled}
            onClick={() => onChange(!checked)}
            className={`inline-flex h-8 w-14 shrink-0 items-center rounded-full px-1 transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50 ${
                checked
                    ? `justify-end ${TONE_ON_CLASS[tone]}`
                    : "justify-start bg-border-strong"
            }`}
        >
            <span className="size-6 rounded-full bg-white" />
        </button>
    );
}
