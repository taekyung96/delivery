import { QUANTITY_MAX } from "@/lib/utils/cart";

const BUTTON_CLASS =
    "flex size-11 items-center justify-center text-title-3 text-text-button-secondary disabled:text-border-strong";

interface QuantityStepperProps {
    /** 스크린리더가 읽을 대상 이름 */
    name: string;
    value: number;
    onChange: (value: number) => void;
    /** 있으면 수량 1에서 빼기 대신 휴지통을 보여 준다. */
    onRemove?: () => void;
}

/** 수량 조절(1~99). */
export function QuantityStepper({
    name,
    value,
    onChange,
    onRemove,
}: QuantityStepperProps) {
    const removable = value === 1 && onRemove;
    return (
        <div className="flex shrink-0 items-center rounded-md border border-border-default">
            <button
                type="button"
                aria-label={`${name} ${removable ? "삭제" : "수량 줄이기"}`}
                disabled={value === 1 && !onRemove}
                onClick={removable ? onRemove : () => onChange(value - 1)}
                className={BUTTON_CLASS}
            >
                {removable ? (
                    <svg
                        viewBox="0 0 24 24"
                        aria-hidden="true"
                        className="size-5"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="2"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5" />
                    </svg>
                ) : (
                    "−"
                )}
            </button>
            <span
                aria-live="polite"
                aria-label={`수량 ${value}`}
                className="min-w-6 text-center text-body-sm font-bold tabular-nums"
            >
                {value}
            </span>
            <button
                type="button"
                aria-label={`${name} 수량 늘리기`}
                disabled={value >= QUANTITY_MAX}
                onClick={() => onChange(value + 1)}
                className={BUTTON_CLASS}
            >
                +
            </button>
        </div>
    );
}
