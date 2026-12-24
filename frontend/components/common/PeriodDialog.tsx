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
import type { DatePeriod } from "@/types/period";

/** 조회 기간 선택(시안 S5-3). 달력에서 시작일과 종료일을 차례로 누르고 "조회하기"를 눌러야 적용된다. */
export function PeriodDialog({
    title,
    maxDays,
    maxLabel,
    listPresets = false,
    initial,
    today,
    onClose,
    onApply,
}: {
    title: string;
    maxDays: number;
    /** 안내 문구에 쓰는 최대 기간. 예) "1년" */
    maxLabel: string;
    /** 빠른 버튼에 "오늘"과 "전체"를 더한다. */
    listPresets?: boolean;
    /** null이면 전체 기간 */
    initial: DatePeriod | null;
    today: string;
    onClose: () => void;
    onApply: (period: DatePeriod | null) => void;
}) {
    // 둘 다 빈 문자열이면 전체 기간이다
    const [from, setFrom] = useState(initial?.from ?? "");
    const [to, setTo] = useState(initial?.to ?? "");
    const [month, setMonth] = useState(() =>
        toCalendarDate(initial?.from ?? today),
    );
    const lastDate = toCalendarDate(today);
    const days = to ? dayCount(from, to) : null;
    const tooLong = days !== null && days > maxDays;
    const lastMonth = addMonths(today.slice(0, 7), -1);
    const presets = [
        ...(listPresets ? [{ label: "오늘", from: today, to: today }] : []),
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
        ...(listPresets ? [{ label: "전체", from: "", to: "" }] : []),
    ];
    /** 기간을 다 골랐거나 시작일보다 앞을 누르면 시작일부터 다시 고른다. */
    function pick(date: string) {
        if (!from || to || date < from) {
            setFrom(date);
            setTo("");
        } else {
            setTo(date);
        }
    }

    return (
        <Dialog open title={title} onClose={onClose}>
            <div className="flex gap-2">
                {presets.map((preset) => (
                    <Button
                        key={preset.label}
                        variant="secondary"
                        size="medium"
                        className="flex-1 px-1!"
                        onClick={() => {
                            setFrom(preset.from);
                            setTo(preset.to);
                            setMonth(toCalendarDate(preset.from || today));
                        }}
                    >
                        {preset.label}
                    </Button>
                ))}
            </div>
            <dl className="flex items-center gap-3 rounded-md bg-bg-subtle px-4 py-3">
                <PeriodDate label="시작일" date={from || "전체"} />
                <PeriodDate label="종료일" date={to || (from ? "—" : "전체")} />
                <dd className="text-label text-text-secondary">
                    {days !== null && `${days}일`}
                </dd>
            </dl>
            <Calendar
                mode="range"
                today={lastDate}
                selected={
                    from
                        ? {
                              from: toCalendarDate(from),
                              to: to ? toCalendarDate(to) : undefined,
                          }
                        : undefined
                }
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
                    ? `한 번에 ${maxLabel}까지 볼 수 있어요. 날짜를 다시 골라 주세요`
                    : to || !from
                      ? `시작일과 종료일을 차례로 누르세요. ${maxLabel}까지 볼 수 있어요.`
                      : "종료일을 누르세요. 하루만 보려면 같은 날을 다시 누르세요."}
            </p>
            <div className="grid grid-cols-2 gap-2 md:flex md:justify-end">
                <Button variant="secondary" size="medium" onClick={onClose}>
                    취소
                </Button>
                <Button
                    size="medium"
                    disabled={(from !== "" && !to) || tooLong}
                    onClick={() => onApply(from ? { from, to } : null)}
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
                {date}
            </dd>
        </div>
    );
}
