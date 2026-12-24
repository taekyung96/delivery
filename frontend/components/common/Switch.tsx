"use client";

interface SwitchProps {
    checked: boolean;
    onChange: (checked: boolean) => void;
    /** 스크린리더용 이름 (aria-label). 화면에 보이는 라벨이 따로 있을 때도 넣는다. */
    label: string;
    disabled?: boolean;
    /** 스위치를 설명하는 문구의 id (aria-describedby). */
    describedBy?: string;
    /** small: 목록 안의 좁은 줄에서 쓴다. 누르는 영역은 그대로 44px 이상이다. */
    size?: "medium" | "small";
}

const SIZE_CLASS = {
    medium: { track: "h-8 w-14", thumb: "size-6" },
    small: {
        track: "relative h-7 w-11 before:absolute before:-inset-2",
        thumb: "size-5",
    },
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
    describedBy,
    size = "medium",
}: SwitchProps) {
    return (
        <button
            type="button"
            role="switch"
            aria-checked={checked}
            aria-label={label}
            aria-describedby={describedBy}
            disabled={disabled}
            onClick={() => onChange(!checked)}
            className={`inline-flex ${SIZE_CLASS[size].track} shrink-0 items-center rounded-full px-1 transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50 ${
                checked
                    ? "justify-end bg-primary"
                    : "justify-start bg-border-strong"
            }`}
        >
            <span
                className={`${SIZE_CLASS[size].thumb} rounded-full bg-white`}
            />
        </button>
    );
}
