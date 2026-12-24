"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import {
    Calendar,
    fromCalendarDate,
    toCalendarDate,
} from "@/components/common/Calendar";
import { Dialog } from "@/components/common/Dialog";
import {
    addDays,
    addMonths,
    dayCount,
    lastDayOfMonth,
} from "@/lib/utils/formatDateTime";

const MAX_DAYS = 31;

/** 조회 기간 직접 선택(시안 S5-3). 달력에서 시작일과 종료일을 차례로 누르고 "조회하기"를 눌러야 적용된다. */
export function PeriodDialog({
    initialFrom,
    initialTo,
    today,
    onClose,
    onApply,
}: {
    initialFrom: string;
    initialTo: string;
    today: string;
    onClose: () => void;
    onApply: (from: string, to: string) => void;
}) {
    const [from, setFrom] = useState(initialFrom);
    const [to, setTo] = useState(initialTo);
    const [month, setMonth] = useState(() => toCalendarDate(initialFrom));
    const lastDate = toCalendarDate(today);
    const days = to ? dayCount(from, to) : null;
    const tooLong = days !== null && days > MAX_DAYS;
    const lastMonth = addMonths(today.slice(0, 7), -1);
    const presets = [
        {
            label: "이번 달",
            from: addDays(today, 1 - Number(today.slice(8))),
            to: today,
        },
        {
            label: "지난달",
            from: `${lastMonth}-01`,
            to: lastDayOfMonth(lastMonth),
        },
    ];
    /** 기간을 다 골랐거나 시작일보다 앞을 누르면 시작일부터 다시 고른다. */
    function pick(date: string) {
        if (to || date < from) {
            setFrom(date);
            setTo("");
        } else {
            setTo(date);
        }
    }

    return (
        <Dialog open title="기간 직접 선택" onClose={onClose}>
            <div className="grid grid-cols-2 gap-2">
                {presets.map((preset) => (
                    <Button
                        key={preset.label}
                        variant="secondary"
                        size="medium"
                        onClick={() => {
                            setFrom(preset.from);
                            setTo(preset.to);
                            setMonth(toCalendarDate(preset.from));
                        }}
                    >
                        {preset.label}
                    </Button>
                ))}
            </div>
            <dl className="flex items-center gap-3 rounded-md bg-bg-subtle px-4 py-3">
                <PeriodDate label="시작일" date={from} />
                <PeriodDate label="종료일" date={to} />
                <dd className="text-label text-text-secondary">
                    {days !== null && `${days}일`}
                </dd>
            </dl>
            <Calendar
                mode="range"
                today={lastDate}
                selected={{
                    from: toCalendarDate(from),
                    to: to ? toCalendarDate(to) : undefined,
                }}
                onSelect={(_, date) => pick(fromCalendarDate(date))}
                month={month}
                onMonthChange={setMonth}
                endMonth={lastDate}
                disabled={{ after: lastDate }}
            />
            <p
                aria-live="polite"
                className={`text-label ${tooLong ? "text-danger-text" : "text-text-tertiary"}`}
            >
                {tooLong
                    ? "한 번에 31일까지 볼 수 있어요. 날짜를 다시 골라 주세요"
                    : to
                      ? "시작일과 종료일을 차례로 누르세요. 31일까지 볼 수 있어요."
                      : "종료일을 누르세요. 하루만 보려면 같은 날을 다시 누르세요."}
            </p>
            <div className="grid grid-cols-2 gap-2 md:flex md:justify-end">
                <Button variant="secondary" size="medium" onClick={onClose}>
                    취소
                </Button>
                <Button
                    size="medium"
                    disabled={!to || tooLong}
                    onClick={() => onApply(from, to)}
                >
                    조회하기
                </Button>
            </div>
        </Dialog>
    );
}

function PeriodDate({ label, date }: { label: string; date: string }) {
    return (
        <div className="flex-1">
            <dt className="text-caption text-text-tertiary">{label}</dt>
            <dd className="text-body font-bold text-text-primary tabular-nums">
                {date || "–"}
            </dd>
        </div>
    );
}
