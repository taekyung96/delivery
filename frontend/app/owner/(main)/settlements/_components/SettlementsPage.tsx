"use client";

import { Badge } from "@/components/common/Badge";
import { EmptyState } from "@/components/common/EmptyState";
import { ListCard } from "@/components/common/ListCard";
import { PageLoading } from "@/components/common/PageLoading";
import { SectionCard } from "@/components/common/SectionCard";
import {
    TABLE_WRAP_CLASS,
    TD_CLASS,
    TH_CLASS,
} from "@/components/common/tableClass";
import { PageBody } from "@/components/layout/PageBody";
import { ExcelPageHeader } from "@/components/layout/ExcelPageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchSettlements, SETTLEMENTS_FILE_PATH } from "@/lib/api/sales";
import { weekdayLabel } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { SettlementWeek, Settlements } from "@/types/sales";

/** 태블릿에서 표가 넘치지 않게 칸 여백을 줄인다. */
const NARROW_CELL = "max-xl:px-2!";

/** 빠지는 금액 표시: "−116,375원". 0원에는 부호를 붙이지 않는다. */
const deduction = (amount: number) =>
    amount === 0 ? formatPrice(0) : `−${formatPrice(amount)}`;

function StatusBadge({ week }: { week: SettlementWeek }) {
    return (
        <Badge variant={week.status === "SETTLED" ? "success" : "neutral"}>
            {week.statusLabel}
        </Badge>
    );
}

/** 정산 내역: 다음 정산 예정, 계산 방법, 주별 내역. 실제 지급은 없다. */
export function SettlementsPage() {
    const { data, error } = useLoad(
        "settlements",
        fetchSettlements,
        "정산 내역을 불러오지 못했어요",
    );

    return (
        <>
            <ExcelPageHeader
                title="정산 내역"
                filePath={
                    data && data.settlements.length > 0
                        ? SETTLEMENTS_FILE_PATH
                        : null
                }
                fileName="정산 내역.xlsx"
            />
            <PageBody>
                <div className="flex flex-col gap-3 md:gap-4">
                    <p className="rounded-md bg-warning-surface px-4 py-3 text-label text-warning-text">
                        지금은 테스트 결제라{" "}
                        <strong>실제로 입금되지 않아요.</strong> 정산 금액을
                        계산해서 보여 주기만 해요.
                    </p>
                    {error ? (
                        <p
                            role="alert"
                            className="text-body-sm text-danger-text"
                        >
                            {error}
                        </p>
                    ) : !data ? (
                        <PageLoading message="정산 내역을 불러오고 있어요" />
                    ) : (
                        <Content data={data} />
                    )}
                </div>
            </PageBody>
        </>
    );
}

/** 계산 방법 안내 카드. */
function RulesCard({
    rules,
    className,
}: {
    rules: Settlements["rules"];
    className?: string;
}) {
    return (
        <SectionCard title="정산은 이렇게 계산해요" className={className}>
            <dl className="flex flex-col gap-3 text-body-sm">
                {[
                    ["기간", "월요일부터 일요일까지 조리 완료한 주문"],
                    ["정산일", "다음 주 수요일"],
                    [
                        "수수료",
                        `중개 ${rules.brokerageFeePercent}%, 결제 ${rules.paymentFeePercent}% (예시 값)`,
                    ],
                    ["제외", "거절·취소·환불된 주문, 테스트 주문"],
                ].map(([label, value]) => (
                    <div key={label} className="flex gap-3">
                        <dt className="w-18 shrink-0 text-text-secondary">
                            {label}
                        </dt>
                        <dd>{value}</dd>
                    </div>
                ))}
            </dl>
        </SectionCard>
    );
}

function Content({
    data: { next, rules, settlements },
}: {
    data: Settlements;
}) {
    // 매출이 한 번도 없으면 안내와 계산 방법만 보여 준다
    if (settlements.length === 0) {
        return (
            <>
                <EmptyState
                    title="아직 정산할 매출이 없어요"
                    description="조리 완료한 주문이 생기면 다음 주 수요일 정산 금액을 보여 드려요."
                />
                <RulesCard rules={rules} />
            </>
        );
    }
    // 모바일 목록은 위 카드에 이미 보인 "다음 정산" 주를 빼고 보여 준다
    const others = settlements.filter((week) => week.from !== next.from);
    return (
        <>
            <div className="grid gap-3 md:gap-4 lg:grid-cols-2">
                <SectionCard title="다음 정산 예정">
                    <div>
                        <strong className="text-title-1 break-all tabular-nums">
                            {formatPrice(next.settlementAmount)}
                        </strong>
                        <p className="text-caption text-text-tertiary">
                            {next.payDate} {weekdayLabel(next.payDate)}요일 ·{" "}
                            {next.from} ~ {next.to} 매출
                        </p>
                    </div>
                    <dl className="flex flex-col gap-3 border-y border-border-default py-3 text-body-sm">
                        {[
                            [
                                `매출 (주문 ${next.orderCount.toLocaleString("ko-KR")}건)`,
                                formatPrice(next.salesAmount),
                            ],
                            [
                                `중개 수수료 ${rules.brokerageFeePercent}%`,
                                deduction(next.brokerageFee),
                            ],
                            [
                                `결제 수수료 ${rules.paymentFeePercent}%`,
                                deduction(next.paymentFee),
                            ],
                        ].map(([label, value]) => (
                            <div
                                key={label}
                                className="flex justify-between gap-2"
                            >
                                <dt className="text-text-secondary">{label}</dt>
                                <dd className="tabular-nums">{value}</dd>
                            </div>
                        ))}
                    </dl>
                    <p className="flex justify-between gap-2 text-subheading font-bold">
                        <span>정산 예정 금액</span>
                        <span className="tabular-nums">
                            {formatPrice(next.settlementAmount)}
                        </span>
                    </p>
                </SectionCard>
                <RulesCard rules={rules} className="max-md:hidden" />
            </div>
            <div className={TABLE_WRAP_CLASS}>
                <table className="w-full">
                    <thead className="bg-bg-subtle">
                        <tr>
                            <th className={`${TH_CLASS} ${NARROW_CELL}`}>
                                매출 기간
                            </th>
                            <th
                                className={`${TH_CLASS} ${NARROW_CELL} text-right!`}
                            >
                                매출
                            </th>
                            <th
                                className={`${TH_CLASS} ${NARROW_CELL} text-right!`}
                            >
                                수수료
                            </th>
                            <th
                                className={`${TH_CLASS} ${NARROW_CELL} text-right!`}
                            >
                                정산 금액
                            </th>
                            <th className={`${TH_CLASS} ${NARROW_CELL}`}>
                                정산일
                            </th>
                            <th className={`${TH_CLASS} ${NARROW_CELL}`}>
                                상태
                            </th>
                        </tr>
                    </thead>
                    <tbody className="tabular-nums">
                        {settlements.map((week) => (
                            <tr key={week.from}>
                                <td className={`${TD_CLASS} ${NARROW_CELL}`}>
                                    {/* 좁은 태블릿에서 표가 넘치지 않게 기간을 두 줄로 쓴다 */}
                                    <span className="block xl:inline">
                                        {week.from} ~{" "}
                                    </span>
                                    {week.to}
                                </td>
                                <td
                                    className={`${TD_CLASS} ${NARROW_CELL} text-right`}
                                >
                                    {formatPrice(week.salesAmount)}
                                </td>
                                <td
                                    className={`${TD_CLASS} ${NARROW_CELL} text-right`}
                                >
                                    {deduction(week.feeAmount)}
                                </td>
                                <td
                                    className={`${TD_CLASS} ${NARROW_CELL} text-right font-bold`}
                                >
                                    {formatPrice(week.settlementAmount)}
                                </td>
                                <td className={`${TD_CLASS} ${NARROW_CELL}`}>
                                    {week.payDate}
                                </td>
                                <td className={`${TD_CLASS} ${NARROW_CELL}`}>
                                    <StatusBadge week={week} />
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
            {others.length > 0 && (
                <section className="flex flex-col gap-2 md:hidden">
                    <h2 className="text-subheading font-bold">지난 정산</h2>
                    <ul className="flex flex-col gap-2">
                        {others.map((week) => (
                            <li key={week.from}>
                                <ListCard>
                                    <span className="flex justify-between gap-2 text-body-sm font-bold">
                                        <span>
                                            {week.from} ~ {week.to}
                                        </span>
                                        <span className="tabular-nums">
                                            {formatPrice(week.settlementAmount)}
                                        </span>
                                    </span>
                                    <span className="flex items-center justify-between gap-2 text-caption text-text-secondary">
                                        정산일 {week.payDate}
                                        <StatusBadge week={week} />
                                    </span>
                                </ListCard>
                            </li>
                        ))}
                    </ul>
                </section>
            )}
        </>
    );
}
