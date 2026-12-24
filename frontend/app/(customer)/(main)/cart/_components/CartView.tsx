"use client";

import Link from "next/link";
import { AmountSummary } from "@/components/common/AmountSummary";
import { CartEmpty } from "@/components/common/CartEmpty";
import { CartLines } from "@/components/common/CartLines";
import { CartOrderButton } from "@/components/common/CartOrderButton";
import { InfoCard } from "@/components/common/InfoCard";
import { LoadError } from "@/components/common/LoadError";
import { MinOrderNotice } from "@/components/common/MinOrderNotice";
import { PageLoading } from "@/components/common/PageLoading";
import { PictureFrame } from "@/components/common/PictureFrame";
import { BottomBar } from "@/components/layout/BottomBar";
import { CustomerPageHeader } from "@/components/layout/CustomerPageHeader";
import { useCart } from "@/hooks/useCart";
import { useCartQuote } from "@/hooks/useCartQuote";

/** 장바구니 줄, 서버가 계산한 금액, 주문하기. */
export function CartView() {
    const { cart, ready } = useCart();
    const { quote, lastQuote, lines, error, reload } = useCartQuote(cart);
    const backHref = cart ? `/stores/${cart.storeId}` : "/";

    return (
        <main className="mx-auto flex w-full max-w-140 flex-1 flex-col">
            <CustomerPageHeader title="장바구니" backHref={backHref} />
            {!ready ? (
                <PageLoading message="불러오는 중이에요" />
            ) : !cart ? (
                <CartEmpty />
            ) : error && !lastQuote ? (
                <LoadError onRetry={reload} />
            ) : !lastQuote ? (
                <PageLoading message="금액을 확인하는 중이에요" />
            ) : (
                <>
                    <div className="flex items-center gap-2 px-6 pt-2">
                        <PictureFrame
                            src={lastQuote.store.imageUrl}
                            alt=""
                            placeholderLabel=""
                            shape="square"
                            className="size-8 rounded-sm!"
                        />
                        <span className="text-body font-bold">
                            {lastQuote.store.storeName}
                        </span>
                    </div>
                    <div className="flex flex-col px-6">
                        <CartLines cart={cart} lines={lines} />
                        <Link
                            href={backHref}
                            className="flex min-h-13 items-center justify-center gap-2 text-body-sm font-bold text-text-button-secondary"
                        >
                            <span aria-hidden="true">＋</span>메뉴 더 담기
                        </Link>
                    </div>
                    <div className="flex flex-col gap-3 px-6 pt-3 pb-6">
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
                                <InfoCard>
                                    <AmountSummary
                                        amounts={quote}
                                        totalLabel="결제 예정 금액"
                                    />
                                </InfoCard>
                                <MinOrderNotice quote={quote} />
                            </>
                        )}
                    </div>
                    <BottomBar className="border-transparent">
                        <CartOrderButton quote={quote} />
                    </BottomBar>
                </>
            )}
        </main>
    );
}
