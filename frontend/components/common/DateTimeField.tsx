"use client";

import { useCallback, useId, useRef, useState } from "react";
import { Button } from "@/components/common/Button";
import {
    Calendar,
    fromCalendarDate,
    toCalendarDate,
} from "@/components/common/Calendar";
import { Dialog } from "@/components/common/Dialog";
import { SelectField } from "@/components/common/SelectField";
import { FIELD_CLASS } from "@/components/common/TextField";
import { usePopover } from "@/hooks/usePopover";
import { formatSeoulDate } from "@/lib/utils/seoulTime";

const HOURS = Array.from({ length: 24 }, (_, hour) => ({
    value: String(hour).padStart(2, "0"),
    label: `${hour < 12 ? "오전" : "오후"} ${hour % 12 || 12}시`,
}));
const MINUTES = ["00", "10", "20", "30", "40", "50"];

/** 화면 밖으로 나간 창이 보이도록 스크롤한다. */
function reveal(element: HTMLElement | null) {
    element?.scrollIntoView({ block: "nearest" });
}

interface DateTimeFieldProps {
    label: string;
    /** "yyyy-MM-ddTHH:mm"(서울 시각). 고르기 전이면 빈 문자열. */
    value: string;
    onChange: (value: string) => void;
    /** 시간을 고르기 전의 값 "HH:mm". */
    defaultTime: string;
    /** 이 날짜("yyyy-MM-dd")보다 앞은 고를 수 없다. */
    minDate?: string;
    error?: string;
    /** 창을 칸의 어느 쪽 끝에 맞출지. */
    align?: "left" | "right";
}

/**
 * 날짜와 시간을 고르는 칸(시안 S5). 768px 이상은 칸 아래에, 미만은 바텀시트로 달력을 연다.
 * "확인"을 눌러야 값이 바뀐다.
 */
export function DateTimeField({
    label,
    value,
    onChange,
    defaultTime,
    minDate,
    error,
    align = "left",
}: DateTimeFieldProps) {
    const id = useId();
    const rootRef = useRef<HTMLDivElement>(null);
    const triggerRef = useRef<HTMLButtonElement>(null);
    const [view, setView] = useState<"popover" | "sheet" | null>(null);
    const popover = view === "popover";
    const close = useCallback(() => setView(null), []);
    const popoverHandlers = usePopover({
        open: popover,
        onClose: close,
        rootRef,
        triggerRef,
    });
    const title = `${label} 날짜와 시간`;

    function open() {
        setView(
            window.matchMedia("(min-width: 768px)").matches
                ? "popover"
                : "sheet",
        );
    }

    function closeAndFocus() {
        close();
        triggerRef.current?.focus();
    }

    const panel = view && (
        <DateTimePanel
            value={value}
            defaultTime={defaultTime}
            minDate={minDate}
            onCancel={closeAndFocus}
            onConfirm={(next) => {
                onChange(next);
                closeAndFocus();
            }}
        />
    );

    return (
        <div className="flex flex-col gap-2">
            <span
                id={`${id}-label`}
                className="text-label font-medium text-text-secondary"
            >
                {label}
            </span>
            <div ref={rootRef} className="relative" {...popoverHandlers}>
                <button
                    ref={triggerRef}
                    type="button"
                    aria-haspopup="dialog"
                    aria-expanded={view !== null}
                    aria-labelledby={`${id}-label ${id}-value`}
                    aria-describedby={error ? `${id}-error` : undefined}
                    onClick={() => (view ? close() : open())}
                    className={`${FIELD_CLASS} flex w-full items-center justify-between gap-2 text-left whitespace-nowrap tabular-nums lg:px-3 lg:text-label ${
                        error
                            ? "border-danger"
                            : view
                              ? "border-primary"
                              : "border-border-default"
                    }`}
                >
                    <span
                        id={`${id}-value`}
                        className={value ? "" : "text-text-placeholder"}
                    >
                        {value ? value.replace("T", " ") : "날짜와 시간 고르기"}
                    </span>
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
                </button>
                {popover && (
                    <div
                        role="dialog"
                        aria-label={title}
                        ref={reveal}
                        className={`absolute top-full z-30 mt-2 flex w-86 flex-col gap-3 rounded-xl border border-border-default bg-white p-4 shadow-lg ${align === "right" ? "right-0" : "left-0"}`}
                    >
                        {panel}
                    </div>
                )}
            </div>
            {error && (
                <p
                    id={`${id}-error`}
                    role="alert"
                    className="text-caption text-danger-text"
                >
                    {error}
                </p>
            )}
            <Dialog open={view === "sheet"} title={title} onClose={close}>
                {view === "sheet" && panel}
            </Dialog>
        </div>
    );
}

/** 달력, 시·분, 취소·확인. 고르는 중인 값은 확인 전까지 여기에만 둔다. */
function DateTimePanel({
    value,
    defaultTime,
    minDate,
    onCancel,
    onConfirm,
}: Pick<DateTimeFieldProps, "value" | "defaultTime" | "minDate"> & {
    onCancel: () => void;
    onConfirm: (value: string) => void;
}) {
    const [today] = useState(() =>
        toCalendarDate(formatSeoulDate(new Date().toISOString())),
    );
    const [date, setDate] = useState(value.slice(0, 10));
    const [savedHour, savedMinute] = (value.slice(11) || defaultTime).split(
        ":",
    );
    const [hour, setHour] = useState(savedHour);
    const [minute, setMinute] = useState(savedMinute);
    const selected = date ? toCalendarDate(date) : undefined;
    const min = minDate ? toCalendarDate(minDate) : undefined;
    // 10분 단위가 아닌 시간으로 저장된 값도 그대로 고를 수 있게 한다
    const minutes = MINUTES.includes(savedMinute)
        ? MINUTES
        : [...MINUTES, savedMinute].sort();

    return (
        <>
            <Calendar
                mode="single"
                required
                autoFocus
                today={today}
                selected={selected}
                onSelect={(next: Date) => setDate(fromCalendarDate(next))}
                defaultMonth={selected ?? min}
                disabled={min && { before: min }}
            />
            <div className="grid grid-cols-2 gap-2 border-t border-border-default pt-3">
                <SelectField
                    label="시"
                    value={hour}
                    onChange={(event) => setHour(event.target.value)}
                >
                    {HOURS.map((option) => (
                        <option key={option.value} value={option.value}>
                            {option.label}
                        </option>
                    ))}
                </SelectField>
                <SelectField
                    label="분"
                    value={minute}
                    onChange={(event) => setMinute(event.target.value)}
                >
                    {minutes.map((option) => (
                        <option key={option} value={option}>
                            {option}분
                        </option>
                    ))}
                </SelectField>
            </div>
            <div className="grid grid-cols-2 gap-2 md:flex md:justify-end">
                <Button variant="secondary" size="medium" onClick={onCancel}>
                    취소
                </Button>
                <Button
                    size="medium"
                    disabled={!date}
                    onClick={() => onConfirm(`${date}T${hour}:${minute}`)}
                >
                    확인
                </Button>
            </div>
        </>
    );
}
