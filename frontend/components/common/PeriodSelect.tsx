import { SelectField } from "@/components/common/SelectField";

/** 기간 값별 문구. 0은 전체 기간이다. */
const PERIOD_LABEL = {
    1: "오늘",
    7: "최근 7일",
    30: "최근 30일",
    90: "최근 90일",
    0: "전체 기간",
};

export type PeriodDays = keyof typeof PERIOD_LABEL;

/** 목록의 기간 선택. */
export function PeriodSelect({
    options,
    value,
    onChange,
    disabled = false,
}: {
    options: PeriodDays[];
    value: PeriodDays;
    onChange: (days: PeriodDays) => void;
    disabled?: boolean;
}) {
    return (
        <SelectField
            aria-label="기간"
            value={value}
            disabled={disabled}
            onChange={(event) =>
                onChange(Number(event.target.value) as PeriodDays)
            }
            className="shrink-0"
        >
            {options.map((days) => (
                <option key={days} value={days}>
                    {PERIOD_LABEL[days]}
                </option>
            ))}
        </SelectField>
    );
}
