"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { BarChart } from "@/components/common/BarChart";
import { ChangeText } from "@/components/common/ChangeText";
import { EmptyState } from "@/components/common/EmptyState";
import { FilterChips } from "@/components/common/FilterChips";
import { ListCard } from "@/components/common/ListCard";
import { MenuRanking } from "@/components/common/MenuRanking";
import { PageLoading } from "@/components/common/PageLoading";
import { PeriodDialog } from "@/components/common/PeriodDialog";
import { SectionCard } from "@/components/common/SectionCard";
import { StatCard } from "@/components/common/StatCard";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { ExcelPageHeader } from "@/components/layout/ExcelPageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchSalesReport, salesFilePath } from "@/lib/api/sales";
import {
    addDays,
    dayCount,
    isDate,
    weekdayLabel,
} from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { SalesReport } from "@/types/sales";

/** 칩 값. 숫자는 오늘까지의 날 수, 0은 직접 선택. */
const PERIODS = [
    { value: 1, label: "오늘" },
    { value: 7, label: "최근 7일" },
    { value: 30, label: "최근 30일" },
    { value: 0, label: "직접 선택" },
];
const DEFAULT_DAYS = 7;
const MAX_DAYS = 31;

const count = (value: number) => `${value.toLocaleString("ko-KR")}건`;
const average = (value: number | null) =>
    value === null ? "—" : formatPrice(value);

/** 오늘·최근 7일·30일과 같은 기간이면 그 날 수, 아니면 0(직접 선택). */
function periodOf(report: SalesReport): number {
    if (report.to !== report.today) {
        return 0;
    }
    const days = dayCount(report.from, report.to);
    return PERIODS.some((period) => period.value === days) ? days : 0;
}

/**
 * 매출 현황: 고른 기간의 요약, 날짜별(하루면 시간대별) 그래프와 표, 많이 팔린 메뉴.
 * 기간은 주소의 from·to에 남긴다. 없거나 틀리면 최근 7일이다.
 */
export function SalesPage() {
    const router = useRouter();
    const params = useSearchParams();
    const from = params.get("from") ?? "";
    const to = params.get("to") ?? "";
    const valid =
        isDate(from) &&
        isDate(to) &&
        from <= to &&
        dayCount(from, to) <= MAX_DAYS;
    const key = valid ? `${from}|${to}` : "recent";
    const { data, error } = useLoad(
        key,
        () =>
            (valid ? fetchSalesReport(from, to) : fetchSalesReport()).then(
                (report) => ({ key, report }),
            ),
        "매출을 불러오지 못했어요",
    );
    // 다른 기간의 이전 응답은 보여 주지 않는다
    const report = data?.key === key ? data.report : null;
    const today = data?.report.today;
    const [dialogOpen, setDialogOpen] = useState(false);

    function show(start: string, end: string) {
        router.push(`/owner/sales?from=${start}&to=${end}`, { scroll: false });
    }

    function selectPeriod(days: number) {
        if (days === 0) {
            setDialogOpen(true);
        } else if (days === DEFAULT_DAYS) {
            router.push("/owner/sales", { scroll: false });
        } else if (today) {
            show(addDays(today, 1 - days), today);
        }
    }

    const range = valid ? { from, to } : report;

    return (
        <>
            <ExcelPageHeader
                title="매출 현황"
                filePath={
                    report && report.summary.count > 0
                        ? salesFilePath(report.from, report.to)
                        : null
                }
                fileName="매출 현황.xlsx"
            />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
                        <FilterChips
                            label="기간"
                            options={PERIODS}
                            value={
                                report
                                    ? periodOf(report)
                                    : valid
                                      ? -1
                                      : DEFAULT_DAYS
                            }
                            onChange={selectPeriod}
                        />
                        {range && (
                            <span className="text-label whitespace-nowrap text-text-secondary">
                                {range.from === range.to
                                    ? `${range.from} (${weekdayLabel(range.from)})`
                                    : `${range.from} ~ ${range.to}`}
                            </span>
                        )}
                    </div>
                    {error ? (
                        <p
                            role="alert"
                            className="text-body-sm text-danger-text"
                        >
                            {error}
                        </p>
                    ) : !report ? (
                        <PageLoading message="매출을 불러오고 있어요" />
                    ) : (
                        <Report report={report} />
                    )}
                </div>
            </PageBody>
            {dialogOpen && today && (
                <PeriodDialog
                    title="기간 직접 선택"
                    maxDays={MAX_DAYS}
                    maxLabel="31일"
                    initial={{
                        from: range?.from ?? today,
                        to: range && range.to <= today ? range.to : today,
                    }}
                    today={today}
                    onClose={() => setDialogOpen(false)}
                    onApply={(period) => {
                        setDialogOpen(false);
                        if (period) {
                            show(period.from, period.to);
                        }
                    }}
                />
            )}
        </>
    );
}

function Report({ report }: { report: SalesReport }) {
    const { summary, previous, change, today } = report;
    const days = dayCount(report.from, report.to);
    const oneDay = days === 1;
    const prefix = !oneDay
        ? `이전 ${days}일보다`
        : report.from === today
          ? "어제 이맘때보다"
          : "전날보다";
    const before = !oneDay
        ? `이전 ${days}일`
        : report.from === today
          ? "어제"
          : "전날";

    return (
        <>
            <div className="grid grid-cols-2 gap-2 md:gap-3 xl:grid-cols-4">
                <StatCard label="매출" value={formatPrice(summary.amount)}>
                    <ChangeText prefix={prefix} rate={change.amount} />
                </StatCard>
                <StatCard label="주문" value={count(summary.count)}>
                    <ChangeText prefix={prefix} rate={change.count} />
                </StatCard>
                <StatCard label="주문당 평균" value={average(summary.average)}>
                    {summary.average !== null && (
                        <ChangeText prefix={prefix} rate={change.average} />
                    )}
                </StatCard>
                <StatCard label="거절" value={count(summary.rejectedCount)}>
                    {before} {count(previous.rejectedCount)}
                </StatCard>
            </div>
            <p className="text-caption text-text-tertiary">
                조리 완료한 주문의 합계예요(배달팁 포함). 거절·취소된 주문과
                테스트 주문은 빼고, 수수료는 빼기 전 금액이에요.
            </p>
            {summary.count === 0 ? (
                <EmptyState
                    title="이 기간에는 매출이 없어요"
                    description="다른 기간을 골라 보세요. 주문을 조리 완료하면 매출에 더해져요."
                />
            ) : (
                <>
                    <div className="grid gap-3 md:gap-4 xl:grid-cols-11">
                        <SectionCard
                            title={oneDay ? "시간대별 매출" : "날짜별 매출"}
                            className="min-w-0 xl:col-span-7"
                        >
                            {oneDay ? (
                                <HourChart report={report} />
                            ) : (
                                <DayChart report={report} />
                            )}
                        </SectionCard>
                        <SectionCard
                            title="많이 팔린 메뉴"
                            className="min-w-0 xl:col-span-4"
                        >
                            <MenuRanking menus={report.menus} />
                            <p className="text-caption text-text-tertiary">
                                배달팁을 뺀 메뉴 금액이에요.
                            </p>
                        </SectionCard>
                    </div>
                    {oneDay ? (
                        <HourTable report={report} />
                    ) : (
                        <DayList report={report} />
                    )}
                </>
            )}
        </>
    );
}

function DayChart({ report }: { report: SalesReport }) {
    const length = report.days.length;
    const best = report.days.reduce((a, b) => (b.amount > a.amount ? b : a));
    return (
        <BarChart
            ariaLabel={`날짜별 매출 막대그래프 ${report.from} ~ ${report.to}. 합계 ${formatPrice(report.summary.amount)}, 가장 많은 날 ${best.date} ${formatPrice(best.amount)}`}
            // 날짜가 많으면 마지막 날부터 5일 간격으로만 적는다
            showLabel={(index) =>
                length <= 10 || (length - 1 - index) % 5 === 0
            }
            items={report.days.map((day) => ({
                key: day.date,
                // 날짜가 많으면 요일 줄과 "오늘" 표시 없이 날짜만 적는다
                label:
                    length <= 10 && day.date === report.today
                        ? "오늘"
                        : `${Number(day.date.slice(5, 7))}.${Number(day.date.slice(8))}`,
                subLabel: length <= 10 ? weekdayLabel(day.date) : undefined,
                value: day.amount,
                title: `${day.date} ${formatPrice(day.amount)}`,
            }))}
        />
    );
}

function HourChart({ report }: { report: SalesReport }) {
    const best = report.hours.reduce((a, b) => (b.amount > a.amount ? b : a));
    return (
        <BarChart
            ariaLabel={`${report.from} 시간대별 매출 막대그래프. 합계 ${formatPrice(report.summary.amount)}, 가장 많은 시간 ${best.hour}시 ${formatPrice(best.amount)}`}
            showLabel={(index, width) => index % (width < 500 ? 6 : 3) === 0}
            items={report.hours.map((hour) => ({
                key: String(hour.hour),
                label: `${hour.hour}시`,
                value: hour.amount,
                title: `${hour.hour}시 ${formatPrice(hour.amount)}`,
            }))}
        />
    );
}

/** 주문이 있는 시간만 보여 준다. */
function HourTable({ report }: { report: SalesReport }) {
    return (
        <div className={TABLE_WRAP_CLASS}>
            <table className="w-full">
                <thead className="bg-bg-subtle">
                    <tr>
                        <th className={TH_CLASS}>시간</th>
                        <th className={`${TH_CLASS} text-right!`}>주문</th>
                        <th className={`${TH_CLASS} text-right!`}>매출</th>
                    </tr>
                </thead>
                <tbody className="tabular-nums">
                    {report.hours
                        .filter((hour) => hour.count > 0)
                        .map((hour) => (
                            <tr key={hour.hour}>
                                <td className={TD_CLASS}>{hour.hour}시</td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {count(hour.count)}
                                </td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {formatPrice(hour.amount)}
                                </td>
                            </tr>
                        ))}
                </tbody>
            </table>
        </div>
    );
}

/** 날짜별 표(태블릿·PC)와 카드 목록(모바일). 최근 날짜부터. */
function DayList({ report }: { report: SalesReport }) {
    const rows = [...report.days].reverse();
    return (
        <>
            <div className={TABLE_WRAP_CLASS}>
                <table className="w-full">
                    <thead className="bg-bg-subtle">
                        <tr>
                            <th className={TH_CLASS}>날짜</th>
                            <th className={`${TH_CLASS} text-right!`}>주문</th>
                            <th className={`${TH_CLASS} text-right!`}>매출</th>
                            <th className={`${TH_CLASS} text-right!`}>
                                주문당 평균
                            </th>
                            <th className={`${TH_CLASS} text-right!`}>거절</th>
                        </tr>
                    </thead>
                    <tbody className="tabular-nums">
                        {rows.map((day) => (
                            <tr key={day.date}>
                                <td className={TD_CLASS}>
                                    {day.date} ({weekdayLabel(day.date)})
                                </td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {count(day.count)}
                                </td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {formatPrice(day.amount)}
                                </td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {average(day.average)}
                                </td>
                                <td className={`${TD_CLASS} text-right`}>
                                    {count(day.rejectedCount)}
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
            <ul className="flex flex-col gap-2 md:hidden">
                {rows.map((day) => (
                    <li key={day.date}>
                        <ListCard>
                            <span className="flex justify-between gap-2 text-body-sm font-bold">
                                <span>
                                    {day.date} ({weekdayLabel(day.date)})
                                </span>
                                <span className="tabular-nums">
                                    {formatPrice(day.amount)}
                                </span>
                            </span>
                            <span className="text-caption text-text-secondary">
                                주문 {count(day.count)} · 거절{" "}
                                {count(day.rejectedCount)}
                            </span>
                        </ListCard>
                    </li>
                ))}
            </ul>
        </>
    );
}
