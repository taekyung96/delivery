import {
    addDays,
    addMonths,
    dayOfWeek,
    formatKoreanDate,
    lastDayOfMonth,
} from "@/lib/utils/formatDateTime";
import { formatCompactAmount, formatPrice } from "@/lib/utils/formatPrice";
import type { SalesDay, SalesReport } from "@/types/sales";

const WEEKDAYS = ["일", "월", "화", "수", "목", "금", "토"];

/** 매출 단계(0~3)별 칸 바탕. */
const LEVEL_CLASS = [
    "bg-white",
    "bg-primary-surface",
    "bg-primary-subtle",
    "bg-primary-muted",
];

/** 이 금액부터는 넓은 칸에서도 줄여 쓴다. */
const FULL_AMOUNT_LIMIT = 10_000_000;

interface SalesCalendarProps {
    /** "yyyy-MM" */
    month: string;
    today: string;
    selected: string;
    /** 보고 있는 달의 매출. 불러오기 전이면 null. */
    data: SalesReport | null;
    error: string | null;
    onSelect: (date: string) => void;
    onMonthChange: (month: string) => void;
}

/** 날짜별 매출 달력. 미래 날짜는 누를 수 없고 다음 달은 이번 달까지만 간다. */
export function SalesCalendar({
    month,
    today,
    selected,
    data,
    error,
    onSelect,
    onMonthChange,
}: SalesCalendarProps) {
    const first = `${month}-01`;
    const [year, monthNumber] = month.split("-").map(Number);
    const length = Number(lastDayOfMonth(month).slice(8));
    const thisMonth = today.slice(0, 7);
    const dates = Array.from({ length }, (_, i) => addDays(first, i));

    return (
        <section
            aria-label="매출 달력"
            className="flex flex-col gap-3 rounded-xl border border-border-default p-3 md:p-5"
        >
            <div className="flex items-center justify-between gap-2">
                <div className="flex items-center">
                    <MonthButton
                        label="지난달"
                        path="M15 5l-7 7 7 7"
                        onClick={() => onMonthChange(addMonths(month, -1))}
                    />
                    <h2
                        aria-live="polite"
                        className="text-subheading font-bold whitespace-nowrap"
                    >
                        {year}년 {monthNumber}월
                    </h2>
                    <MonthButton
                        label="다음 달"
                        path="M9 5l7 7-7 7"
                        disabled={month >= thisMonth}
                        onClick={() => onMonthChange(addMonths(month, 1))}
                    />
                </div>
                <p className="flex min-w-0 flex-col items-end text-label text-text-secondary md:flex-row md:gap-1">
                    <span>
                        {month === thisMonth ? "이번 달" : `${monthNumber}월`}{" "}
                        매출
                    </span>
                    <strong className="whitespace-nowrap text-text-primary">
                        {data ? formatPrice(data.summary.amount) : "—"}
                    </strong>
                </p>
            </div>
            {error && (
                <p role="alert" className="text-body-sm text-danger-text">
                    {error}
                </p>
            )}
            <div className="grid grid-cols-7 gap-1">
                {WEEKDAYS.map((day) => (
                    <span
                        key={day}
                        aria-hidden="true"
                        className="text-center text-caption text-text-tertiary"
                    >
                        {day}
                    </span>
                ))}
                {Array.from({ length: dayOfWeek(first) }, (_, i) => (
                    <span key={i} />
                ))}
                {dates.map((date, index) => (
                    <DayCell
                        key={date}
                        date={date}
                        day={data?.days[index]}
                        today={today}
                        selected={date === selected}
                        onSelect={onSelect}
                    />
                ))}
            </div>
            <p className="text-caption text-text-tertiary">
                색이 진할수록 매출이 많은 날이에요. 날짜를 누르면 그날 매출을 볼
                수 있어요.
                <span className="md:hidden"> 점은 정산일이에요.</span>
            </p>
        </section>
    );
}

function MonthButton({
    label,
    path,
    disabled,
    onClick,
}: {
    label: string;
    path: string;
    disabled?: boolean;
    onClick: () => void;
}) {
    return (
        <button
            type="button"
            aria-label={label}
            disabled={disabled}
            onClick={onClick}
            className="flex size-12 items-center justify-center rounded-md text-text-secondary hover:bg-bg-muted focus-visible:outline-2 focus-visible:outline-primary disabled:text-border-strong disabled:hover:bg-transparent"
        >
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
                <path d={path} />
            </svg>
        </button>
    );
}

function DayCell({
    date,
    day,
    today,
    selected,
    onSelect,
}: {
    date: string;
    day: SalesDay | undefined;
    today: string;
    selected: boolean;
    onSelect: (date: string) => void;
}) {
    const future = date > today;
    const isToday = date === today;
    const settlementDay = day?.settlementDay ?? false;
    const amount = future || !day ? null : day.amount;
    const name = [
        formatKoreanDate(date),
        amount === null ? null : `매출 ${formatPrice(amount)}`,
        settlementDay ? "정산일" : null,
    ]
        .filter(Boolean)
        .join(", ");
    const short =
        amount === null ? "" : amount === 0 ? "—" : formatCompactAmount(amount);
    const full =
        amount !== null && amount > 0 && amount < FULL_AMOUNT_LIMIT
            ? amount.toLocaleString("ko-KR")
            : short;

    return (
        <button
            type="button"
            disabled={future}
            aria-label={name}
            aria-pressed={selected}
            aria-current={isToday ? "date" : undefined}
            onClick={() => onSelect(date)}
            className={`flex h-14 min-w-0 flex-col justify-between rounded-sm p-1 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary md:h-19 md:p-1.5 ${
                selected
                    ? "border-2 border-primary"
                    : "border border-border-default"
            } ${LEVEL_CLASS[day?.level ?? 0]}`}
        >
            <span className="flex items-center justify-center gap-1 md:justify-between">
                <span
                    className={`flex h-6 min-w-6 items-center justify-center rounded-full px-1 text-label ${
                        isToday
                            ? "bg-primary font-bold text-text-on-primary"
                            : future
                              ? "text-text-placeholder"
                              : selected
                                ? "font-bold"
                                : "font-medium"
                    }`}
                >
                    {Number(date.slice(8))}
                </span>
                {settlementDay && (
                    <>
                        <span className="size-1.5 shrink-0 rounded-full bg-text-tertiary md:hidden" />
                        <span className="hidden text-micro whitespace-nowrap text-text-secondary md:inline">
                            정산일
                        </span>
                    </>
                )}
            </span>
            <span
                className={`h-5 text-center text-micro font-bold whitespace-nowrap tabular-nums md:text-right md:text-caption ${amount === 0 ? "text-text-tertiary" : ""}`}
            >
                <span className="md:hidden">{short}</span>
                <span className="hidden md:inline">{full}</span>
            </span>
        </button>
    );
}
