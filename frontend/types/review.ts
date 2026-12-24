/** 리뷰를 쓸 수 있는 주문. backend ReviewOrderResponseVo와 짝을 이룬다. */
export interface ReviewOrder {
    orderNo: string;
    storeId: number;
    storeName: string;
    storeImageUrl: string | null;
    itemSummary: string;
    orderedAt: string;
}

/** 리뷰 입력값. backend ReviewChangeRequestVo와 짝을 이룬다. */
export interface ReviewInput {
    rating: number;
    content: string;
}

/** 내가 쓴 리뷰. backend ReviewMyResponseVo와 짝을 이룬다. */
export interface MyReview extends Omit<ReviewOrder, "orderNo">, ReviewInput {
    reviewId: number;
    writtenAt: string;
}

export interface MyReviewPage {
    items: MyReview[];
    page: number;
    totalPages: number;
    totalCount: number;
}

/** 가게 화면의 리뷰. backend ReviewStoreResponseVo와 짝을 이룬다. */
export interface StoreReview extends ReviewInput {
    reviewId: number;
    userName: string;
    itemSummary: string;
    writtenAt: string;
}

export interface StoreReviewPage {
    items: StoreReview[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: {
        /** 리뷰가 없으면 null */
        averageRating: number | null;
        /** 별점(1~5)별 리뷰 수 */
        ratingCounts: Record<string, number>;
    };
}
