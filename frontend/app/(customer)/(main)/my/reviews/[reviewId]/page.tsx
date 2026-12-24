import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../../_components/CustomerOnly";
import { EditReviewView } from "../_components/EditReviewView";

type Params = Promise<{ reviewId: string }>;

/** 리뷰 수정. "/my/reviews/{reviewId}" 경로. */
export default function EditReviewPage({ params }: { params: Params }) {
    return (
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Params }) {
    const { reviewId } = await params;
    return (
        <CustomerOnly>
            <EditReviewView key={reviewId} reviewId={Number(reviewId)} />
        </CustomerOnly>
    );
}
