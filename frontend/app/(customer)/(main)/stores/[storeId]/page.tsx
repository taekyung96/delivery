import { Suspense } from "react";
import { PageLoading } from "@/components/common/PageLoading";
import { StoreDetailView } from "./_components/StoreDetailView";

/** 가게 상세와 메뉴 담기. "/stores/{storeId}" 경로. */
export default function StoreDetailPage({
    params,
}: {
    params: Promise<{ storeId: string }>;
}) {
    return (
        // storeId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={<PageLoading message="가게를 불러오는 중이에요" />}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ storeId: string }> }) {
    const { storeId } = await params;
    return <StoreDetailView key={storeId} storeId={Number(storeId)} />;
}
