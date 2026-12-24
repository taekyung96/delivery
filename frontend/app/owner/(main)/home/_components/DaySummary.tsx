import Link from "next/link";
import { MenuRanking } from "@/components/common/MenuRanking";
import { SectionCard } from "@/components/common/SectionCard";
import { formatKoreanDate } from "@/lib/utils/formatDateTime";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { SalesReport } from "@/types/sales";

/** 고른 날의 매출·주문·평균·거절, 많이 팔린 메뉴, 매출 현황으로 가는 링크. */
export function DaySummary({ data }: { data: SalesReport }) {
    const { summary, from } = data;
    return (
        <SectionCard title={formatKoreanDate(from)} className="flex-1">
            <strong className="text-title-1 break-all tabular-nums">
                {formatPrice(summary.amount)}
            </strong>
            <dl className="flex flex-col gap-1 text-body-sm">
                {[
                    ["주문", `${summary.count.toLocaleString("ko-KR")}건`],
                    [
                        "주문당 평균",
                        summary.average === null
                            ? "—"
                            : formatPrice(summary.average),
                    ],
                    [
                        "거절",
                        `${summary.rejectedCount.toLocaleString("ko-KR")}건`,
                    ],
                ].map(([label, value]) => (
                    <div key={label} className="flex justify-between">
                        <dt className="text-text-secondary">{label}</dt>
                        <dd className="font-bold">{value}</dd>
                    </div>
                ))}
            </dl>
            <h3 className="border-t border-border-default pt-3 text-label font-bold">
                많이 팔린 메뉴
            </h3>
            <MenuRanking menus={data.menus} />
            <Link
                href={`/owner/sales?from=${from}&to=${from}`}
                className="mt-auto flex h-12 shrink-0 items-center justify-center rounded-md border border-border-strong text-body-sm font-bold focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
            >
                이날 매출 자세히 보기
            </Link>
        </SectionCard>
    );
}
