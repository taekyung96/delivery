import { Badge } from "@/components/common/Badge";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { MenuOption } from "@/types/menu";

/** 옵션 선택지 1줄. radio는 하나만, checkbox는 여러 개 고른다. */
export function OptionChoice({
    type,
    group,
    option,
    checked,
    disabled,
    onChange,
}: {
    type: "radio" | "checkbox";
    group: number;
    option: MenuOption;
    checked: boolean;
    disabled: boolean;
    onChange: (checked: boolean) => void;
}) {
    return (
        <label className="flex min-h-11 items-center gap-3">
            <input
                type={type}
                name={`option-group-${group}`}
                checked={checked}
                disabled={disabled}
                onChange={(event) => onChange(event.target.checked)}
                className="peer sr-only"
            />
            <span
                aria-hidden="true"
                className={`flex size-6 shrink-0 items-center justify-center border-2 text-white peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary ${type === "radio" ? "rounded-full" : "rounded-sm"} ${checked ? "border-primary bg-primary" : "border-border-strong bg-white"}`}
            >
                {checked && (
                    <svg
                        viewBox="0 0 24 24"
                        className="size-4"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth="3"
                        strokeLinecap="round"
                        strokeLinejoin="round"
                    >
                        <path d="M5 12.5l4.5 4.5L19 7.5" />
                    </svg>
                )}
            </span>
            <span
                className={`flex-1 text-body-sm font-medium ${option.soldOut ? "text-text-tertiary" : ""}`}
            >
                {option.optionName}
            </span>
            {option.soldOut ? (
                <Badge variant="neutral" size="small">
                    품절
                </Badge>
            ) : (
                option.extraAmount > 0 && (
                    <span className="text-label text-text-secondary">
                        +{formatPrice(option.extraAmount)}
                    </span>
                )
            )}
        </label>
    );
}
