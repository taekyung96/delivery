import { OwnerPageBody } from "@/components/layout/OwnerPageBody";
import { OwnerPageHeader } from "@/components/layout/OwnerPageHeader";

// 로그인 확인 전에는 OwnerLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 가게 관리 화면 자리 표시. "/owner/store" 경로.
 */
export default function OwnerStorePage() {
    return (
        <>
            <OwnerPageHeader title="가게 관리" />
            <OwnerPageBody>
                <p className="text-body-sm text-text-secondary">
                    준비 중이에요.
                </p>
            </OwnerPageBody>
        </>
    );
}
