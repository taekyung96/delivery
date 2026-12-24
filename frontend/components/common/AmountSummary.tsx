import { InfoRow } from "@/components/common/InfoCard";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderQuote } from "@/types/order";

/** 서버가 계산한 주문 금액·배달팁·합계 줄. */
export function AmountSummary({
    amounts,
    totalLabel,
}: {
    amounts: Pick<OrderQuote, "menuAmount" | "deliveryFee" | "totalAmount">;
    totalLabel: string;
}) {
    return (
        <>
            <InfoRow
                label="주문 금액"
                value={formatPrice(amounts.menuAmount)}
            />
            <InfoRow label="배달팁" value={formatPrice(amounts.deliveryFee)} />
            <InfoRow
                total
                label={totalLabel}
                value={formatPrice(amounts.totalAmount)}
            />
        </>
    );
}
