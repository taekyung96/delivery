// 로그인 확인 전에는 RoleGuardLayout이 이 페이지를 그리지 않아 instant 검증에서 뺀다.
// 상위 레이아웃의 설정은 하위 페이지에 적용되지 않으므로 (main) 아래 페이지마다 넣는다.
export const instant = false;

/**
 * 운영자 화면 자리 표시. "/admin" 경로.
 */
export default function AdminHomePage() {
    return (
        <main className="flex flex-1 flex-col items-center justify-center gap-2 px-4">
            <h1 className="text-title-2 text-text-primary">운영자 화면</h1>
            <p className="text-body-sm text-text-secondary">
                전체 주문·결제 조회, 환불 재처리 화면이 들어올 자리예요.
            </p>
        </main>
    );
}
