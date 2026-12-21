import { PageBody } from "@/components/layout/PageBody";
import { PageHeader } from "@/components/layout/PageHeader";
import { OwnerOrdersStatusBar } from "./_components/OwnerOrdersStatusBar";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 주문 접수 화면 자리 표시. "/owner" 경로.
 */
export default function OwnerOrdersPage() {
    return (
        <>
            <PageHeader
                title="주문 접수"
                actions={
                    <p className="text-caption text-text-tertiary">
                        새 주문은 알림음과 함께 맨 위에 나타나요
                    </p>
                }
            />
            <PageBody>
                <p className="text-body-sm text-text-secondary">
                    주문 수락·거절 보드는 주문 기능을 만들 때 이 자리에
                    들어와요.
                </p>
            </PageBody>
            {/* 모바일 위쪽 바 오른쪽 영업 상태 표시 + 빠른 변경(O5) */}
            <OwnerOrdersStatusBar />
        </>
    );
}
