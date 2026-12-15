/**
 * 사장님 화면 자리 표시. "/owner" 경로.
 */
export default function OwnerHomePage() {
    return (
        <main className="flex flex-1 flex-col items-center justify-center gap-2 px-4">
            <h1 className="text-title-2 text-text-primary">사장님 화면</h1>
            <p className="text-body-sm text-text-secondary">
                주문 수락·거절, 가게·메뉴 관리 화면이 들어올 자리예요.
            </p>
        </main>
    );
}
