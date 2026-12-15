/**
 * 손님 화면 자리 표시. "/" 경로.
 */
export default function CustomerHomePage() {
    return (
        <main className="flex flex-1 flex-col items-center justify-center gap-2 px-4">
            <h1 className="text-title-2 text-text-primary">손님 화면</h1>
            <p className="text-body-sm text-text-secondary">
                가게·메뉴 조회, 장바구니, 주문, 결제 화면이 들어올 자리예요.
            </p>
        </main>
    );
}
