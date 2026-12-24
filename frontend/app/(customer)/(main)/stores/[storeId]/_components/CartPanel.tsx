import { AmountSummary } from "@/components/common/AmountSummary";
import { CartEmpty } from "@/components/common/CartEmpty";
import { CartLines } from "@/components/common/CartLines";
import { CartOrderButton } from "@/components/common/CartOrderButton";
import { MinOrderNotice } from "@/components/common/MinOrderNotice";
import type { useCartQuote } from "@/hooks/useCartQuote";
import type { Cart } from "@/types/order";

/** PC 가게 상세 오른쪽의 장바구니. 여기서 여는 창이 메뉴 분류 줄(z-10)에 가리지 않게 z-20으로 둔다. */
export function CartPanel({
    cart,
    quoteState,
}: {
    cart: Cart | null;
    quoteState: ReturnType<typeof useCartQuote>;
}) {
    const { quote, lastQuote, lines, error, reload } = quoteState;
    return (
        <aside
            aria-label="장바구니"
            className="sticky top-6 z-20 hidden w-85 shrink-0 flex-col gap-4 self-start rounded-2xl border border-border-default p-6 lg:flex"
        >
            <div>
                <h2 className="text-heading font-bold">장바구니</h2>
                {cart && (
                    <p className="text-label text-text-tertiary">
                        {lastQuote?.store.storeName}
                    </p>
                )}
            </div>
            {!cart ? (
                <CartEmpty />
            ) : (
                <>
                    <CartLines cart={cart} lines={lines} />
                    {error && (
                        <p
                            role="alert"
                            className="text-caption text-danger-text"
                        >
                            {error}{" "}
                            <button
                                type="button"
                                onClick={reload}
                                className="font-bold underline"
                            >
                                다시 시도
                            </button>
                        </p>
                    )}
                    {quote && (
                        <>
                            <AmountSummary
                                amounts={quote}
                                totalLabel="결제 예정 금액"
                            />
                            <MinOrderNotice quote={quote} />
                        </>
                    )}
                    <CartOrderButton quote={quote} />
                </>
            )}
        </aside>
    );
}
