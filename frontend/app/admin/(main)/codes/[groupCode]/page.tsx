import { Suspense } from "react";
import { CodeGroupScreen } from "../_components/CodeGroupScreen";

// 로그인 확인 전에는 AdminLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다
export const instant = false;

/** 모바일의 코드 항목 화면. "/admin/codes/{groupCode}" 경로. */
export default function Page({
    params,
}: {
    params: Promise<{ groupCode: string }>;
}) {
    return (
        // groupCode는 요청 시점에만 알 수 있어 이 부분만 Suspense로 감싼다
        <Suspense fallback={null}>
            <Route params={params} />
        </Suspense>
    );
}

async function Route({ params }: { params: Promise<{ groupCode: string }> }) {
    const { groupCode } = await params;
    return <CodeGroupScreen key={groupCode} groupCode={groupCode} />;
}
