import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type {
    MyReview,
    MyReviewPage,
    ReviewInput,
    ReviewOrder,
    StoreReviewPage,
} from "@/types/review";

const MY_REVIEWS = "/api/my/reviews";

/** 리뷰를 쓸 수 있는 내 주문. */
export function fetchWritableOrders(): Promise<ReviewOrder[]> {
    return apiFetch<ReviewOrder[]>(`${MY_REVIEWS}/writable`);
}

export function fetchMyReviews(page: number): Promise<MyReviewPage> {
    return apiFetch<MyReviewPage>(`${MY_REVIEWS}?${queryString({ page })}`);
}

export function fetchMyReview(reviewId: number): Promise<MyReview> {
    return apiFetch<MyReview>(`${MY_REVIEWS}/${reviewId}`);
}

export function writeReview(
    orderNo: string,
    input: ReviewInput,
): Promise<{ reviewId: number }> {
    return apiFetch(MY_REVIEWS, {
        method: "POST",
        body: JSON.stringify({ orderNo, ...input }),
    });
}

export function changeReview(
    reviewId: number,
    input: ReviewInput,
): Promise<void> {
    return apiFetch<void>(`${MY_REVIEWS}/${reviewId}`, {
        method: "PUT",
        body: JSON.stringify(input),
    });
}

export function deleteReview(reviewId: number): Promise<void> {
    return apiFetch<void>(`${MY_REVIEWS}/${reviewId}`, { method: "DELETE" });
}

/** 가게 리뷰. 로그인 없이 본다. */
export function fetchStoreReviews(
    storeId: number,
    page: number,
): Promise<StoreReviewPage> {
    return apiFetch<StoreReviewPage>(
        `/api/stores/${storeId}/reviews?${queryString({ page })}`,
        undefined,
        { redirectOnUnauthorized: false },
    );
}
