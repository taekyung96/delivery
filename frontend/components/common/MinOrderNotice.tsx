import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderQuote } from "@/types/order";

/** 최소 주문 금액을 채웠는지 안내. 모자라면 막대와 남은 금액을 보여 준다. */
export function MinOrderNotice({ quote }: { quote: OrderQuote }) {
    const min = formatPrice(quote.store.minOrderAmount);
    if (quote.shortageAmount <= 0) {
        return (
            <p className="text-caption font-medium text-primary">
                최소 주문 금액 {min}을 채웠어요
            </p>
        );
    }
    return (
        <div className="flex flex-col gap-2">
            <progress
                aria-label="최소 주문 금액"
                value={quote.menuAmount}
                max={quote.store.minOrderAmount}
                className="h-1 w-full appearance-none overflow-hidden rounded-full bg-border-default [&::-moz-progress-bar]:bg-primary [&::-webkit-progress-bar]:bg-border-default [&::-webkit-progress-value]:bg-primary"
            />
            <p className="text-label text-text-button-secondary">
                <strong className="text-primary">
                    {formatPrice(quote.shortageAmount)}
                </strong>{" "}
                더 담으면 주문할 수 있어요 (최소 주문 {min})
            </p>
        </div>
    );
}
