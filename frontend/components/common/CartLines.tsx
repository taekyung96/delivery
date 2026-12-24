import { Button } from "@/components/common/Button";
import { OrderItemOptions } from "@/components/common/OrderItemOptions";
import { QuantityStepper } from "@/components/common/QuantityStepper";
import type { QuotedLine } from "@/hooks/useCartQuote";
import { lineKey, setLineQuantity } from "@/lib/utils/cart";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { Cart } from "@/types/order";

/** 장바구니 줄 목록. 이름·금액은 서버 응답(lines)에서 가져온다. */
export function CartLines({
    cart,
    lines,
}: {
    cart: Cart;
    lines: Map<string, QuotedLine> | undefined;
}) {
    return (
        <ul className="flex flex-col">
            {cart.items.map((item) => {
                const key = lineKey(item);
                const line = lines?.get(key);
                const name = line?.menuName ?? (line ? "삭제된 메뉴" : "");
                return (
                    <li
                        key={key}
                        className="flex items-center gap-3 border-b border-bg-muted py-4"
                    >
                        <div className="flex min-w-0 flex-1 flex-col gap-1">
                            <span className="text-body font-bold">{name}</span>
                            {line && (
                                <OrderItemOptions options={line.options} />
                            )}
                            {line?.unavailableReason ? (
                                <span className="text-caption text-danger-text">
                                    {line.unavailableReason}
                                </span>
                            ) : (
                                // 수량을 바꾸고 응답을 기다리는 동안은 금액 자리를 비운다
                                <span className="min-h-6 text-body-sm font-bold tabular-nums">
                                    {line?.quantity === item.quantity &&
                                        formatPrice(line.lineAmount)}
                                </span>
                            )}
                        </div>
                        {line?.unavailableReason ? (
                            <Button
                                variant="secondary"
                                size="medium"
                                aria-label={`${name} 삭제`}
                                onClick={() => setLineQuantity(key, 0)}
                            >
                                삭제
                            </Button>
                        ) : (
                            <QuantityStepper
                                name={name}
                                value={item.quantity}
                                onChange={(quantity) =>
                                    setLineQuantity(key, quantity)
                                }
                                onRemove={() => setLineQuantity(key, 0)}
                            />
                        )}
                    </li>
                );
            })}
        </ul>
    );
}
