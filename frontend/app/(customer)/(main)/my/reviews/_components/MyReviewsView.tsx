"use client";

import Link from "next/link";
import { useState } from "react";
import { buttonClass } from "@/components/common/Button";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { EmptyState } from "@/components/common/EmptyState";
import { ListSkeleton } from "@/components/common/ListSkeleton";
import { LoadError } from "@/components/common/LoadError";
import { Pagination } from "@/components/common/Pagination";
import { StarIcon, Stars } from "@/components/common/Stars";
import { TabNav } from "@/components/common/TabNav";
import { TEXT_BUTTON_CLASS } from "@/components/common/textButtonClass";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useLoad } from "@/hooks/useLoad";
import {
    deleteReview,
    fetchMyReviews,
    fetchWritableOrders,
} from "@/lib/api/review";
import { formatFullDate } from "@/lib/utils/formatDateTime";
import type { MyReview } from "@/types/review";
import { ReviewOrderInfo } from "./ReviewOrderInfo";

const CARD_CLASS =
    "flex flex-col gap-3 rounded-xl border border-border-default px-5 pt-5";

/** 쓸 수 있는 리뷰와 쓴 리뷰. 탭마다 주소가 있다. */
export function MyReviewsView({ tab }: { tab: "writable" | "written" }) {
    const [page, setPage] = useState(0);
    const { data, error, reload } = useLoad(
        `my-reviews:${page}`,
        () => Promise.all([fetchWritableOrders(), fetchMyReviews(page)]),
        "리뷰를 불러오지 못했어요",
    );
    const [deleting, setDeleting] = useState<MyReview | null>(null);
    const [writable, written] = data ?? [];

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title="내 리뷰" backHref="/my" />
            <TabNav
                label="리뷰"
                tabs={[
                    {
                        label: `쓸 수 있는 리뷰 ${writable?.length ?? ""}`,
                        href: "/my/reviews/writable",
                        active: tab === "writable",
                    },
                    {
                        label: `쓴 리뷰 ${written?.totalCount ?? ""}`,
                        href: "/my/reviews",
                        active: tab === "written",
                    },
                ]}
            />
            {error ? (
                <LoadError onRetry={reload} />
            ) : !writable || !written ? (
                <div className="px-6 pt-4">
                    <ListSkeleton label="리뷰를 불러오는 중이에요" />
                </div>
            ) : tab === "writable" ? (
                writable.length === 0 ? (
                    <EmptyState
                        plain
                        icon={<StarIcon filled={false} className="size-6" />}
                        title="쓸 수 있는 리뷰가 없어요"
                        description="조리가 끝난 주문은 7일 안에 리뷰를 쓸 수 있어요"
                    />
                ) : (
                    <ul className="flex flex-col gap-3 px-6 pt-4 pb-6">
                        {writable.map((order) => (
                            <li
                                key={order.orderNo}
                                className={`${CARD_CLASS} pb-5`}
                            >
                                <ReviewOrderInfo order={order} showDate />
                                <Link
                                    href={`/my/reviews/new/${order.orderNo}`}
                                    className={buttonClass(
                                        "secondary",
                                        "medium",
                                    )}
                                >
                                    리뷰 쓰기
                                </Link>
                            </li>
                        ))}
                    </ul>
                )
            ) : written.totalCount === 0 ? (
                <EmptyState
                    plain
                    icon={<StarIcon filled={false} className="size-6" />}
                    title="아직 쓴 리뷰가 없어요"
                    description="주문한 음식이 어땠는지 알려 주세요"
                />
            ) : (
                <div className="flex flex-col gap-3 px-6 pt-4 pb-6">
                    <ul className="flex flex-col gap-3">
                        {written.items.map((review) => (
                            <li
                                key={review.reviewId}
                                className={`${CARD_CLASS} pb-2`}
                            >
                                <ReviewOrderInfo order={review} />
                                <div className="flex items-center gap-2">
                                    <Stars rating={review.rating} />
                                    <span className="text-caption text-text-tertiary">
                                        {formatFullDate(review.writtenAt)}
                                    </span>
                                </div>
                                <p className="text-body-sm break-words whitespace-pre-line text-text-button-secondary">
                                    {review.content}
                                </p>
                                <div className="-mx-2 -mt-1 flex">
                                    <Link
                                        href={`/my/reviews/${review.reviewId}`}
                                        aria-label={`${review.storeName} 리뷰 수정`}
                                        className={TEXT_BUTTON_CLASS}
                                    >
                                        수정
                                    </Link>
                                    <button
                                        type="button"
                                        aria-label={`${review.storeName} 리뷰 삭제`}
                                        className={TEXT_BUTTON_CLASS}
                                        onClick={() => setDeleting(review)}
                                    >
                                        삭제
                                    </button>
                                </div>
                            </li>
                        ))}
                    </ul>
                    <Pagination
                        page={page}
                        totalPages={written.totalPages}
                        onChange={setPage}
                    />
                </div>
            )}
            <ConfirmDialog
                open={deleting !== null}
                onClose={() => setDeleting(null)}
                title="리뷰를 지울까요?"
                confirmLabel="삭제"
                errorMessage="리뷰를 지우지 못했어요"
                onConfirm={async () => {
                    if (deleting) {
                        await deleteReview(deleting.reviewId);
                    }
                    setDeleting(null);
                    // 마지막 쪽의 하나 남은 리뷰를 지우면 앞쪽으로 간다
                    if (page > 0 && written?.items.length === 1) {
                        setPage(page - 1);
                    } else {
                        reload();
                    }
                }}
            >
                <p className="text-body-sm break-keep text-text-secondary">
                    지우면 되돌릴 수 없고, 이 주문에는 리뷰를 다시 쓸 수 없어요.
                </p>
            </ConfirmDialog>
        </main>
    );
}
