"use client";

import { useState } from "react";
import { Button } from "@/components/common/Button";
import { Dialog } from "@/components/common/Dialog";
import { TextField } from "@/components/common/TextField";
import {
    addDays,
    addMonths,
    dayCount,
    lastDayOfMonth,
} from "@/lib/utils/formatDateTime";

const MAX_DAYS = 31;
const HELP_ID = "period-help";

/** 잘못 고른 기간의 안내 문구. 문제가 없거나 아직 다 고르지 않았으면 null. */
function problemOf(from: string, to: string, today: string): string | null {
    if (!from || !to) {
        return null;
    }
    if (from > to) {
        return "시작일이 종료일보다 늦어요";
    }
    if (to > today) {
        return "오늘까지만 고를 수 있어요";
    }
    return dayCount(from, to) > MAX_DAYS
        ? "한 번에 31일까지 볼 수 있어요. 날짜를 다시 골라 주세요"
        : null;
}

/** 조회 기간 직접 선택. "조회하기"를 눌러야 적용된다. */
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
    const problem = problemOf(from, to, today);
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
    const fieldProps = {
        type: "date",
        max: today,
        "aria-describedby": HELP_ID,
    };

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
                        }}
                    >
                        {preset.label}
                    </Button>
                ))}
            </div>
            <div className="grid grid-cols-2 gap-3 *:min-w-0">
                <TextField
                    {...fieldProps}
                    label="시작일"
                    value={from}
                    onChange={(event) => setFrom(event.target.value)}
                    className="w-full min-w-0"
                />
                <TextField
                    {...fieldProps}
                    label="종료일"
                    value={to}
                    onChange={(event) => setTo(event.target.value)}
                    aria-invalid={problem ? true : undefined}
                    className={`w-full min-w-0 ${problem ? "border-danger!" : ""}`}
                />
            </div>
            <p
                id={HELP_ID}
                aria-live="polite"
                className={`text-label ${problem ? "text-danger-text" : "text-text-tertiary"}`}
            >
                {problem ??
                    "한 번에 31일까지 볼 수 있어요. 하루만 보려면 두 날짜를 같게 고르세요."}
            </p>
            <div className="grid grid-cols-2 gap-2 md:flex md:justify-end">
                <Button variant="secondary" size="medium" onClick={onClose}>
                    취소
                </Button>
                <Button
                    size="medium"
                    disabled={!from || !to || problem !== null}
                    onClick={() => onApply(from, to)}
                >
                    조회하기
                </Button>
            </div>
        </Dialog>
    );
}
