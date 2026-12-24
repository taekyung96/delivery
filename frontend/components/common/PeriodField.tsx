"use client";

import { useState } from "react";
import { CalendarIcon } from "@/components/common/Calendar";
import { PeriodDialog } from "@/components/common/PeriodDialog";
import { FIELD_CLASS } from "@/components/common/TextField";
import { seoulToday } from "@/lib/utils/seoulTime";
import type { DatePeriod } from "@/types/period";

/** 목록의 기간 칸. 누르면 달력 창이 열린다. value가 null이면 전체 기간이다. */
export function PeriodField({
    label,
    value,
    onChange,
    disabled = false,
}: {
    /** 태블릿·PC에서 칸 위에 보이는 이름. 예) "접수일" */
    label: string;
    value: DatePeriod | null;
    onChange: (period: DatePeriod | null) => void;
    disabled?: boolean;
}) {
    const [open, setOpen] = useState(false);
    const text = value ? `${value.from} ~ ${value.to}` : "전체 기간";
    return (
        <div className="flex shrink-0 flex-col gap-1">
            <span
                aria-hidden="true"
                className="hidden text-caption font-medium text-text-secondary md:block"
            >
                {label}
            </span>
            <button
                type="button"
                aria-label={`${label} ${text}`}
                aria-haspopup="dialog"
                disabled={disabled}
                onClick={() => setOpen(true)}
                className={`${FIELD_CLASS} flex w-full items-center border-border-default text-left whitespace-nowrap tabular-nums md:w-76 compact:w-70 disabled:bg-bg-subtle disabled:text-text-placeholder`}
            >
                {value ? (
                    <>
                        <span className="flex-1">{value.from}</span>
                        <span className="px-3 text-text-tertiary">~</span>
                        <span className="flex-1">{value.to}</span>
                    </>
                ) : (
                    <span className="flex-1">{text}</span>
                )}
                <CalendarIcon />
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
        </div>
    );
}
