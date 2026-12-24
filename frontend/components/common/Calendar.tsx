"use client";

import {
    DayButton,
    DayPicker,
    type ChevronProps,
    type DayButtonProps,
    type DayPickerProps,
} from "react-day-picker";
import { ko } from "react-day-picker/locale";
import { formatFullDate } from "@/lib/utils/formatDateTime";

const NAV_CLASS =
    "flex size-11 items-center justify-center rounded-md text-text-secondary hover:bg-bg-muted focus-visible:outline-2 focus-visible:outline-primary aria-disabled:text-border-strong aria-disabled:hover:bg-transparent";

const CLASS_NAMES: DayPickerProps["classNames"] = {
    month: "flex flex-wrap items-center",
    month_caption: "flex-1 text-center text-body font-bold text-text-primary",
    button_previous: NAV_CLASS,
    button_next: NAV_CLASS,
    month_grid: "mt-1 w-full table-fixed border-collapse",
    weekday: "h-7 p-0 text-caption font-normal text-text-tertiary",
    day: "p-0",
};

export function CalendarIcon() {
    return (
        <svg
            viewBox="0 0 24 24"
            aria-hidden="true"
            className="size-5 shrink-0 text-text-secondary"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
        >
            <path d="M4 6h16v14H4zM4 10h16M8 3v4M16 3v4" />
        </svg>
    );
}

/** "yyyy-MM-dd"를 달력이 쓰는 Date(기기 시간대의 그날 0시)로 바꾼다. */
export function toCalendarDate(date: string): Date {
    return new Date(`${date}T00:00:00`);
}

/** 달력의 Date를 "yyyy-MM-dd"로 바꾼다. */
export function fromCalendarDate(date: Date): string {
    return formatFullDate(date.toISOString());
}

/**
 * 공용 달력(시안 S5). 파란 동그라미는 고른 날, 파란 숫자와 점은 오늘, 연한 파랑 띠는 고른 기간이다.
 */
export function Calendar(props: DayPickerProps) {
    return (
        <DayPicker
            {...props}
            locale={ko}
            navLayout="around"
            classNames={CLASS_NAMES}
            components={{ DayButton: CalendarDay, Chevron: CalendarChevron }}
            formatters={{
                formatCaption: (month) =>
                    `${month.getFullYear()}년 ${month.getMonth() + 1}월`,
            }}
        />
    );
}

function CalendarDay({ children, ...props }: DayButtonProps) {
    const { modifiers } = props;
    const middle = Boolean(modifiers.range_middle);
    const picked = Boolean(modifiers.selected) && !middle;
    const start = Boolean(modifiers.range_start);
    const end = Boolean(modifiers.range_end);
    const color = picked
        ? "bg-primary font-bold text-text-on-primary"
        : modifiers.disabled
          ? "font-medium text-border-strong"
          : modifiers.today
            ? "font-bold text-primary group-hover:bg-bg-muted"
            : `font-medium text-text-primary ${middle ? "" : "group-hover:bg-bg-muted"}`;

    return (
        <DayButton
            {...props}
            className="group relative flex h-11 w-full items-center justify-center rounded-md text-body-sm tabular-nums focus-visible:outline-2 focus-visible:outline-primary"
        >
            {(middle || start !== end) && (
                <span
                    className={`absolute inset-y-0.5 bg-primary-subtle ${start ? "left-1/2" : "left-0"} ${end ? "right-1/2" : "right-0"}`}
                />
            )}
            <span
                className={`relative flex size-10 items-center justify-center rounded-full ${color}`}
            >
                {children}
                {modifiers.today && (
                    <span
                        className={`absolute bottom-1 size-1 rounded-full ${picked ? "bg-white" : "bg-primary"}`}
                    />
                )}
            </span>
        </DayButton>
    );
}

function CalendarChevron({ orientation }: ChevronProps) {
    return (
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
            <path
                d={orientation === "left" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"}
            />
        </svg>
    );
}
