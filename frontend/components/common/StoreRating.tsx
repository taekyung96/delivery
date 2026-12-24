import { StarIcon } from "@/components/common/Stars";
import type { CustomerStore } from "@/types/store";

/** 가게 평균 별점과 리뷰 수. 리뷰가 없으면 그리지 않는다. */
export function StoreRating({
    store,
}: {
    store: Pick<CustomerStore, "averageRating" | "reviewCount">;
}) {
    if (store.averageRating === null) {
        return null;
    }
    return (
        <span className="flex items-center gap-1 text-label">
            <StarIcon filled />
            <span className="sr-only">평균 별점</span>
            <strong className="font-bold text-text-primary">
                {store.averageRating.toFixed(1)}
            </strong>
            <span className="text-text-secondary">
                리뷰 {store.reviewCount.toLocaleString()}개
            </span>
        </span>
    );
}
