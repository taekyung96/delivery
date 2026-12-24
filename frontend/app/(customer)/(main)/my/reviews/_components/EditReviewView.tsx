"use client";

import { useRouter } from "next/navigation";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { useLoad } from "@/hooks/useLoad";
import { fetchMyInfo } from "@/lib/api/my";
import { changeReview, fetchMyReview } from "@/lib/api/review";
import { ReviewForm } from "./ReviewForm";

const LIST_PATH = "/my/reviews";

/** 쓴 리뷰를 고친다. */
export function EditReviewView({ reviewId }: { reviewId: number }) {
    const router = useRouter();
    const { data, loadCount, error, notFound, reload } = useLoad(
        `my-review:${reviewId}`,
        () => Promise.all([fetchMyReview(reviewId), fetchMyInfo()]),
        "리뷰를 불러오지 못했어요",
    );

    if (error) {
        return (
            <LoadError
                onRetry={reload}
                notFound={
                    notFound && {
                        title: "리뷰를 찾을 수 없어요",
                        description: "이미 지운 리뷰일 수 있어요",
                        href: LIST_PATH,
                        linkLabel: "내 리뷰로",
                    }
                }
            />
        );
    }
    if (!data) {
        return <PageLoading message="불러오는 중이에요" />;
    }
    const [review, me] = data;
    return (
        <ReviewForm
            key={loadCount}
            title="리뷰 수정"
            backHref={LIST_PATH}
            submitLabel="저장"
            order={review}
            userName={me.userName}
            initial={review}
            onSubmit={async (input) => {
                await changeReview(reviewId, input);
                router.replace(LIST_PATH);
            }}
        />
    );
}
