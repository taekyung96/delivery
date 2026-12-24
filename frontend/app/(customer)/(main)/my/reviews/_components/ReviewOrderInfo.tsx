import { PictureFrame } from "@/components/common/PictureFrame";
import { formatFullDate } from "@/lib/utils/formatDateTime";
import type { ReviewOrder } from "@/types/review";

/** 리뷰를 쓴(쓸) 가게와 주문 메뉴. showDate면 주문일도 보여 준다. */
export function ReviewOrderInfo({
    order,
    showDate = false,
}: {
    order: Omit<ReviewOrder, "orderNo">;
    showDate?: boolean;
}) {
    return (
        <div className="flex items-center gap-3">
            <PictureFrame
                src={order.storeImageUrl}
                alt=""
                placeholderLabel=""
                shape="square"
                className="size-12 shrink-0"
            />
            <div className="flex min-w-0 flex-col">
                <strong className="text-body font-bold">
                    {order.storeName}
                </strong>
                <span className="text-caption text-text-tertiary">
                    {order.itemSummary}
                    {showDate && ` · ${formatFullDate(order.orderedAt)} 주문`}
                </span>
            </div>
        </div>
    );
}
