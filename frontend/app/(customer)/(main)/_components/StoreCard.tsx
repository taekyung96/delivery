import Link from "next/link";
import { Badge } from "@/components/common/Badge";
import { PictureFrame } from "@/components/common/PictureFrame";
import { StoreRating } from "@/components/common/StoreRating";
import { categoryLabel } from "@/lib/utils/categoryLabel";
import { formatPrice } from "@/lib/utils/formatPrice";
import type { CodeItem } from "@/types/code";
import type { CustomerStore } from "@/types/store";

/** 가게 1곳. 모바일은 가로 줄, 태블릿·PC는 큰 사진 카드다. */
export function StoreCard({
    store,
    codes,
}: {
    store: CustomerStore;
    codes: CodeItem[];
}) {
    return (
        <Link
            href={`/stores/${store.storeId}`}
            transitionTypes={["nav-forward"]}
            className="flex items-center gap-3 py-3 md:flex-col md:items-stretch md:py-0"
        >
            <PictureFrame
                src={store.imageUrl}
                alt=""
                placeholderLabel="가게 사진"
                shape="square"
                className="size-18 shrink-0 md:aspect-video md:size-auto md:w-full md:rounded-xl"
            />
            <div className="flex min-w-0 flex-col gap-1">
                <div className="flex items-center gap-2">
                    <span
                        className={`text-body font-bold md:text-heading ${store.open ? "" : "text-text-tertiary"}`}
                    >
                        {store.storeName}
                    </span>
                    {!store.open && (
                        <Badge variant="neutral" size="small">
                            준비 중
                        </Badge>
                    )}
                </div>
                <StoreRating store={store} />
                <span className="text-caption text-text-secondary md:text-label">
                    최소주문 {formatPrice(store.minOrderAmount)} · 배달팁{" "}
                    {formatPrice(store.deliveryFee)}
                </span>
                <span className="text-caption text-text-tertiary md:text-label">
                    {categoryLabel(codes, store.categoryCodes)}
                </span>
            </div>
        </Link>
    );
}
