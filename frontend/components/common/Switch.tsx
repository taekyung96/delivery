"use client";

interface SwitchProps {
    checked: boolean;
    onChange: (checked: boolean) => void;
    /** 스크린리더용 이름 (aria-label). 화면에 보이는 라벨이 따로 있을 때도 넣는다. */
    label: string;
    disabled?: boolean;
    /** 스위치를 설명하는 문구의 id (aria-describedby). */
    describedBy?: string;
}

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
            className={`inline-flex h-8 w-14 shrink-0 items-center rounded-full px-1 transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary disabled:opacity-50 ${
                checked
                    ? "justify-end bg-primary"
                    : "justify-start bg-border-strong"
            }`}
        >
            <span className="size-6 rounded-full bg-white" />
        </button>
    );
}
