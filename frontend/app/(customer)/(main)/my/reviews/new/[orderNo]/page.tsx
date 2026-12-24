import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { CustomerOnly } from "../../../../_components/CustomerOnly";
import { WriteReviewView } from "../../_components/WriteReviewView";

type Params = Promise<{ orderNo: string }>;

/** 리뷰 쓰기. "/my/reviews/new/{orderNo}" 경로. */
export default function WriteReviewPage({ params }: { params: Params }) {
    return (
        <Suspense fallback={<PageLoading message="불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Params }) {
    const { orderNo } = await params;
    return (
        <CustomerOnly>
            <WriteReviewView key={orderNo} orderNo={orderNo} />
        </CustomerOnly>
    );
}
