import { Suspense } from "react";
import { NoticeEditPage } from "../_components/NoticeEditPage";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 공지 수정. "/admin/notices/{noticeId}" 경로. */
export default function Page({
    params,
}: {
    params: Promise<{ noticeId: string }>;
}) {
    return (
        // noticeId는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ noticeId: string }> }) {
    const { noticeId } = await params;
    return <NoticeEditPage key={noticeId} noticeId={Number(noticeId)} />;
}
