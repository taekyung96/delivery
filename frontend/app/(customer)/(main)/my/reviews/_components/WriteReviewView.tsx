"use client";

import { useRouter } from "next/navigation";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { useToast } from "@/components/common/Toast";
import { useLoad } from "@/hooks/useLoad";
import { fetchMyInfo } from "@/lib/api/my";
import { fetchWritableOrders, writeReview } from "@/lib/api/review";
import { ReviewForm } from "./ReviewForm";

/** 주문 1건의 리뷰를 쓴다. */
export function WriteReviewView({ orderNo }: { orderNo: string }) {
    const router = useRouter();
    const { showToast } = useToast();
    const { data, error, loading, reload } = useLoad(
        `review-order:${orderNo}`,
        () => Promise.all([fetchWritableOrders(), fetchMyInfo()]),
        "주문을 불러오지 못했어요",
    );
    const order = data?.[0].find((item) => item.orderNo === orderNo);

    if (error) {
        return <LoadError onRetry={reload} />;
    }
    if (!data || (loading && !order)) {
        return <PageLoading message="불러오는 중이에요" />;
    }
    if (!order) {
        return (
            <LoadError
                onRetry={reload}
                notFound={{
                    title: "리뷰를 쓸 수 없는 주문이에요",
                    description: "이미 썼거나 쓸 수 있는 기간이 지났어요",
                    href: "/my/reviews",
                    linkLabel: "내 리뷰로",
                }}
            />
        );
    }
    return (
        <ReviewForm
            title="리뷰 쓰기"
            backHref="/my/reviews/writable"
            submitLabel="등록"
            order={order}
            userName={data[1].userName}
            onSubmit={async (input) => {
                await writeReview(orderNo, input);
                showToast({ variant: "success", message: "리뷰를 등록했어요" });
                router.replace("/my/reviews");
            }}
        />
    );
}
