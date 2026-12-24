import { OrderItemOptions } from "@/components/common/OrderItemOptions";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderItem } from "@/types/order";

/** 주문한 메뉴 줄 목록: 이름·수량·옵션·금액. */
export function OrderLines({ items }: { items: OrderItem[] }) {
    return (
        <ul className="flex flex-col gap-3">
            {items.map((item, index) => (
                <li
                    key={index}
                    className="flex justify-between gap-4 text-body-sm"
                >
                    <div className="min-w-0">
                        <span>
                            {item.menuName} {item.quantity}개
                        </span>
                        <OrderItemOptions options={item.options} />
                    </div>
                    <span className="shrink-0 tabular-nums">
                        {formatPrice(item.lineAmount)}
                    </span>
                </li>
            ))}
        </ul>
    );
}
