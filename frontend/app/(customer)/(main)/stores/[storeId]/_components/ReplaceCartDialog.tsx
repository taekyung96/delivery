"use client";

import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { useLoad } from "@/hooks/useLoad";
import { fetchStore } from "@/lib/api/customerStore";

/** 다른 가게 메뉴를 담을 때 장바구니를 비울지 묻는다. */
export function ReplaceCartDialog({
    storeId,
    count,
    onClose,
    onConfirm,
}: {
    /** 지금 장바구니의 가게 */
    storeId: number;
    count: number;
    onClose: () => void;
    onConfirm: () => void;
}) {
    const { data } = useLoad(
        `cart-store:${storeId}`,
        () => fetchStore(storeId),
        "",
    );
    return (
        <ConfirmDialog
            open
            onClose={onClose}
            title="장바구니를 비우고 담을까요?"
            confirmLabel="비우고 담기"
            variant="primary"
            onConfirm={async () => onConfirm()}
            errorMessage="담지 못했어요"
        >
            <p className="text-body-sm text-text-secondary">
                한 번에 한 가게만 주문할 수 있어요. 담아 둔{" "}
                <strong className="text-text-primary">
                    {data?.storeName ?? "다른 가게"}
                </strong>{" "}
                메뉴 {count}개는 지워져요.
            </p>
        </ConfirmDialog>
    );
}
