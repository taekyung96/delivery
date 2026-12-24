import { formatPrice } from "@/lib/utils/formatPrice";
import type { OrderItemOption } from "@/types/order";

/** 주문 메뉴 이름 아래 옵션 줄. 추가 금액이 0원이면 금액을 적지 않는다. */
export function OrderItemOptions({ options }: { options: OrderItemOption[] }) {
    if (options.length === 0) {
        return null;
    }
    return (
        <ul className="flex flex-col text-label font-medium text-text-button-secondary">
            {options.map((option, index) => (
                <li key={index}>
                    <span aria-hidden="true">└ </span>
                    {option.optionGroupName}: {option.optionName}
                    {option.extraAmount > 0 &&
                        ` +${formatPrice(option.extraAmount)}`}
                </li>
            ))}
        </ul>
    );
}
