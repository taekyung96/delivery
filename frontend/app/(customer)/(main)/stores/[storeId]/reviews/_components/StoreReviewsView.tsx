"use client";

import { useState } from "react";
import { EmptyState } from "@/components/common/EmptyState";
import { LoadError } from "@/components/common/LoadError";
import { PageLoading } from "@/components/common/PageLoading";
import { Pagination } from "@/components/common/Pagination";
import { RATINGS, StarIcon, Stars } from "@/components/common/Stars";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useLoad } from "@/hooks/useLoad";
import { fetchStore } from "@/lib/api/customerStore";
import { fetchStoreReviews } from "@/lib/api/review";
import { formatFullDate } from "@/lib/utils/formatDateTime";

/** 가게의 평균 별점, 별점별 비율, 리뷰 목록. */
export function StoreReviewsView({ storeId }: { storeId: number }) {
    const [page, setPage] = useState(0);
    const { data, error, notFound, reload } = useLoad(
        `store-reviews:${storeId}:${page}`,
        () =>
            Promise.all([
                fetchStore(storeId),
                fetchStoreReviews(storeId, page),
            ]),
        "리뷰를 불러오지 못했어요",
    );

    if (error) {
        return (
            <LoadError
                onRetry={reload}
                notFound={
                    notFound && {
                        title: "가게를 찾을 수 없어요",
                        description: "주소가 잘못됐거나 없어진 가게예요",
                        href: "/",
                        linkLabel: "다른 가게 둘러보기",
                    }
                }
            />
        );
    }
    if (!data) {
        return <PageLoading message="리뷰를 불러오는 중이에요" />;
    }
    const [store, reviews] = data;
    const { averageRating, ratingCounts } = reviews.counts;

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader
                title={`${store.storeName} 리뷰`}
                backHref={`/stores/${storeId}`}
            />
            {averageRating === null ? (
                <EmptyState
                    plain
                    icon={<StarIcon filled={false} className="size-6" />}
                    title="아직 리뷰가 없어요"
                    description="주문하고 첫 리뷰를 남겨 보세요"
                />
            ) : (
                <div className="flex flex-col px-6 pt-2 pb-6">
                    <div className="flex items-center gap-6 border-b border-border-default pb-5">
                        <div className="flex flex-col items-center gap-1">
                            <strong className="text-display font-bold">
                                {averageRating.toFixed(1)}
                            </strong>
                            <Stars rating={averageRating} />
                            <span className="text-caption text-text-tertiary">
                                리뷰 {reviews.totalCount.toLocaleString()}개
                            </span>
                        </div>
                        <ul className="flex flex-1 flex-col gap-1">
                            {RATINGS.toReversed().map((rating) => (
                                <li
                                    key={rating}
                                    className="flex items-center gap-2 text-caption text-text-secondary"
                                >
                                    <span className="w-6 shrink-0">
                                        {rating}점
                                    </span>
                                    <span
                                        aria-hidden="true"
                                        className="h-1.5 flex-1 overflow-hidden rounded-full bg-bg-muted"
                                    >
                                        <span
                                            className="block h-full bg-rating"
                                            style={{
                                                width: `${(ratingCounts[rating] / reviews.totalCount) * 100}%`,
                                            }}
                                        />
                                    </span>
                                    <span className="sr-only">
                                        {ratingCounts[rating]}개
                                    </span>
                                </li>
                            ))}
                        </ul>
                    </div>
                    <ul className="flex flex-col">
                        {reviews.items.map((review) => (
                            <li
                                key={review.reviewId}
                                className="flex flex-col gap-2 border-b border-bg-muted py-4"
                            >
                                <div className="flex items-center gap-2">
                                    <strong className="min-w-0 flex-1 text-body-sm font-bold break-words">
                                        {review.userName}
                                    </strong>
                                    <span className="text-caption text-text-tertiary">
                                        {formatFullDate(review.writtenAt)}
                                    </span>
                                </div>
                                <Stars rating={review.rating} />
                                <p className="text-body-sm break-words whitespace-pre-line text-text-button-secondary">
                                    {review.content}
                                </p>
                                <span className="text-caption text-text-tertiary">
                                    {review.itemSummary}
                                </span>
                            </li>
                        ))}
                    </ul>
                    <Pagination
                        page={page}
                        totalPages={reviews.totalPages}
                        onChange={(next) => {
                            setPage(next);
                            window.scrollTo(0, 0);
                        }}
                    />
                </div>
            )}
        </main>
    );
}
