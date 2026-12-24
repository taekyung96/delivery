import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { StoreReviewsView } from "./_components/StoreReviewsView";

type Params = Promise<{ storeId: string }>;

/** 가게 리뷰. 로그인 없이 본다. "/stores/{storeId}/reviews" 경로. */
export default function StoreReviewsPage({ params }: { params: Params }) {
    return (
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Params }) {
    const { storeId } = await params;
    const id = Number(storeId);
    // 숫자가 아닌 주소는 없는 가게(0)로 조회한다
    return (
        <StoreReviewsView
            key={storeId}
            storeId={Number.isSafeInteger(id) ? id : 0}
        />
    );
}
