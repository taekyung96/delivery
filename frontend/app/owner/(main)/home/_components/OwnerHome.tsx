"use client";

import Link from "next/link";
import { useState } from "react";
import { ChangeText } from "@/components/common/ChangeText";
import { EmptyState } from "@/components/common/EmptyState";
import { OwnerOnboarding } from "@/components/common/OwnerOnboarding";
import { PageLoading } from "@/components/common/PageLoading";
import { StatCard } from "@/components/common/StatCard";
import { useOwnerOrders } from "@/components/layout/OwnerOrdersProvider";
import { useOwnerStore } from "@/components/layout/OwnerStoreProvider";
import { PasswordExpiryBanner } from "@/components/layout/PasswordExpiryBanner";
import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchSalesHome, fetchSalesReport } from "@/lib/api/sales";
import {
    formatKoreanDate,
    lastDayOfMonth,
    weekdayLabel,
} from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import { DaySummary } from "./DaySummary";
import { SalesCalendar } from "./SalesCalendar";

/** 사장님 홈: 지금 처리할 주문, 오늘·이번 달 요약, 매출 달력과 고른 날의 매출. */
export function OwnerHome() {
    const { store, loading, error } = useOwnerStore();

    if (loading || error || !store) {
        return (
            <>
                <PageHeader title="홈" />
                {loading ? (
                    <PageLoading message="가게 정보를 불러오고 있어요" />
                ) : (
                    <PageBody>
                        {error ? (
                            <p
                                role="alert"
                                className="text-body-sm text-danger-text"
                            >
                                {error}
                            </p>
                        ) : (
                            <OwnerOnboarding
                                hasStore={false}
                                hasMenu={false}
                                open={false}
                            />
                        )}
                    </PageBody>
                )}
            </>
        );
    }
    return <HomeDashboard />;
}

/** 끝난 주문 목록이 바뀔 때마다 1씩 늘어난다. 처음 불러온 것은 세지 않는다. */
function useFinishedVersion(): number {
    const { board } = useOwnerOrders();
    const signature =
        board?.doneOrders.map((order) => order.orderId).join() ?? null;
    const [seen, setSeen] = useState({ signature, version: 0 });
    if (signature !== null && signature !== seen.signature) {
        setSeen({
            signature,
            version: seen.version + (seen.signature === null ? 0 : 1),
        });
    }
    return seen.version;
}

function HomeDashboard() {
    const version = useFinishedVersion();
    const home = useLoad(
        `home|${version}`,
        fetchSalesHome,
        "매출을 불러오지 못했어요",
    );
    const data = home.data;

    return (
        <>
            <PageHeader
                title="홈"
                actions={
                    data && (
                        <span className="text-label text-text-secondary">
                            {formatKoreanDate(data.today)}
                        </span>
                    )
                }
            />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    <PasswordExpiryBanner />
                    <CurrentOrders />
                    {home.error && (
                        <p
                            role="alert"
                            className="text-body-sm text-danger-text"
                        >
                            {home.error}
                        </p>
                    )}
                    {!data ? (
                        !home.error && (
                            <PageLoading message="매출을 불러오고 있어요" />
                        )
                    ) : (
                        <>
                            <div className="grid grid-cols-2 gap-2 md:gap-3 xl:grid-cols-4">
                                <StatCard
                                    label="오늘 매출"
                                    value={formatPrice(data.todaySales.amount)}
                                >
                                    <ChangeText
                                        prefix="지난주 이맘때보다"
                                        rate={data.todaySales.changeRate}
                                    />
                                </StatCard>
                                <StatCard
                                    label="오늘 주문"
                                    value={`${data.todaySales.count.toLocaleString("ko-KR")}건`}
                                >
                                    {data.todaySales.average === null
                                        ? "아직 완료한 주문이 없어요"
                                        : `주문당 평균 ${formatPrice(data.todaySales.average)}`}
                                </StatCard>
                                <StatCard
                                    label="이번 달 매출"
                                    value={formatPrice(data.month.amount)}
                                >
                                    <ChangeText
                                        prefix="지난달 이맘때보다"
                                        rate={data.month.changeRate}
                                    />
                                </StatCard>
                                <StatCard
                                    label="다음 정산 예정"
                                    value={formatPrice(
                                        data.nextSettlement.amount,
                                    )}
                                >
                                    {data.nextSettlement.payDate}{" "}
                                    {weekdayLabel(data.nextSettlement.payDate)}
                                    요일
                                </StatCard>
                            </div>
                            <MonthlySales
                                today={data.today}
                                version={version}
                            />
                        </>
                    )}
                </div>
            </PageBody>
        </>
    );
}

/** 새 주문·조리 중 건수와 주문 접수 바로가기. 주문 보드의 실시간 값을 쓴다. */
function CurrentOrders() {
    const { board } = useOwnerOrders();
    // 처리할 주문이 없으면 강조하지 않는다
    const waiting =
        !!board && board.newOrders.length + board.cookingOrders.length > 0;
    return (
        <section
            aria-label="지금 처리할 주문"
            className={`flex items-center justify-between gap-3 rounded-xl px-4 py-3 md:px-5 ${waiting ? "border-2 border-primary bg-primary-surface" : "border border-border-default bg-white"}`}
        >
            <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-body-sm md:gap-x-8">
                <strong className="hidden text-body md:block">
                    지금 처리할 주문
                </strong>
                <span className="flex items-center gap-2">
                    신규
                    <strong
                        className={`text-title-3 ${waiting ? "text-primary" : ""}`}
                    >
                        {board?.newOrders.length ?? "–"}
                    </strong>
                </span>
                <span className="flex items-center gap-2">
                    조리 중
                    <strong className="text-title-3">
                        {board?.cookingOrders.length ?? "–"}
                    </strong>
                </span>
            </div>
            <Link
                href="/owner"
                aria-label="주문 접수로 이동"
                className="flex h-12 shrink-0 items-center rounded-md bg-primary px-5 text-body-sm font-bold text-text-on-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            >
                <span className="hidden md:inline">주문 접수로&nbsp;</span>
                이동
            </Link>
        </section>
    );
}

/** 달력과 고른 날의 매출. 처음에는 오늘을 고른다. */
function MonthlySales({ today, version }: { today: string; version: number }) {
    const thisMonth = today.slice(0, 7);
    const [picked, setPicked] = useState<string | null>(null);
    const selected = picked ?? today;
    const month = selected.slice(0, 7);

    const monthly = useLoad(
        `month|${month}|${version}`,
        () => fetchSalesReport(`${month}-01`, lastDayOfMonth(month)),
        "달력을 불러오지 못했어요",
    );
    const daily = useLoad(
        `day|${selected}|${version}`,
        () => fetchSalesReport(selected, selected),
        "이날 매출을 불러오지 못했어요",
    );
    // 다른 달·날짜의 이전 응답은 보여 주지 않는다
    const monthData =
        monthly.data?.from === `${month}-01` ? monthly.data : null;
    const dayData = daily.data?.from === selected ? daily.data : null;

    return (
        <div className="grid gap-3 md:gap-4 xl:grid-cols-11">
            <div className="min-w-0 xl:col-span-7">
                <SalesCalendar
                    month={month}
                    today={today}
                    selected={selected}
                    data={monthData}
                    error={monthly.error}
                    onSelect={setPicked}
                    onMonthChange={(next) =>
                        setPicked(next === thisMonth ? today : `${next}-01`)
                    }
                />
            </div>
            <div className="flex min-w-0 flex-col xl:col-span-4">
                {dayData && dayData.summary.count > 0 ? (
                    <DaySummary data={dayData} />
                ) : dayData ? (
                    <EmptyState
                        title="이날은 매출이 없어요"
                        description="주문을 조리 완료하면 여기에 매출이 보여요."
                        className="flex-1"
                    />
                ) : daily.error ? (
                    <p role="alert" className="text-body-sm text-danger-text">
                        {daily.error}
                    </p>
                ) : (
                    <PageLoading message="이날 매출을 불러오고 있어요" />
                )}
            </div>
        </div>
    );
}
