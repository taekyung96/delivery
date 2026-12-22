import { Suspense } from "react";
import { StoreAdminDetailView } from "./_components/StoreAdminDetailView";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 가게 상세. "/admin/stores/{storeId}" 경로. */
export default function Page({
    params,
}: {
    params: Promise<{ storeId: string }>;
}) {
    return (
        // storeId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ storeId: string }> }) {
    const { storeId } = await params;
    return <StoreAdminDetailView key={storeId} storeId={Number(storeId)} />;
}
