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
