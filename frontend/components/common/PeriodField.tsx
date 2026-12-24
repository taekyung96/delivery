"use client";

import { useState } from "react";
import { CalendarIcon } from "@/components/common/Calendar";
import { PeriodDialog } from "@/components/common/PeriodDialog";
import { FIELD_CLASS } from "@/components/common/TextField";
import { seoulToday } from "@/lib/utils/seoulTime";
import type { DatePeriod } from "@/types/period";

/** 목록의 기간 칸. 누르면 달력 창이 열린다. value가 null이면 전체 기간이다. */
export function PeriodField({
    value,
    onChange,
    disabled = false,
}: {
    value: DatePeriod | null;
    onChange: (period: DatePeriod | null) => void;
    disabled?: boolean;
}) {
    const [open, setOpen] = useState(false);
    const text = value ? `${value.from} ~ ${value.to}` : "전체 기간";
    return (
        <>
            <button
                type="button"
                aria-label={`기간 ${text}`}
                aria-haspopup="dialog"
                disabled={disabled}
                onClick={() => setOpen(true)}
                className={`${FIELD_CLASS} flex shrink-0 items-center gap-2 border-border-default text-body-sm! font-medium whitespace-nowrap tabular-nums disabled:bg-bg-subtle disabled:text-text-placeholder`}
            >
                <CalendarIcon />
                {text}
            </button>
            {open && (
                <PeriodDialog
                    title="기간 선택"
                    maxDays={366}
                    maxLabel="1년"
                    listPresets
                    initial={value}
                    today={seoulToday()}
                    onClose={() => setOpen(false)}
                    onApply={(period) => {
                        setOpen(false);
                        onChange(period);
                    }}
                />
            )}
        </>
    );
}
